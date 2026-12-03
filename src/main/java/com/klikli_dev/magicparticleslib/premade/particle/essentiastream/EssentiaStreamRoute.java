// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib.premade.particle.essentiastream;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Expands a stream's waypoints, twirls and corners into the nodes the head flies through.
 * <p>
 * A steered node is one the head steers toward, with its reach. An exact node is part of a twirl's helix or of a corner's
 * arc: the head walks through it at cruise speed along the route, without steering, so the helix and the arc keep their
 * radius and their pitch. A helix starts at a tangent point, so the head joins it along the straight line from the previous
 * point, without a corner. A corner's arc is tangent to both legs.
 */
final class EssentiaStreamRoute {
    // Distance between helix and arc points, in blocks along the route. The head walks through them, so they must be dense.
    static final double TWIRL_POINT_SPACING = 0.02D;
    // Smallest and largest helix radius, and largest number of turns in one twirl.
    static final float MIN_TWIRL_RADIUS = 0.01F;
    static final float MAX_TWIRL_RADIUS = 4.0F;
    static final float MAX_TWIRL_TURNS = 16.0F;
    // Aggregate cap on expanded nodes (waypoints + helices + corners), so dense routes stay bounded.
    static final int MAX_ROUTE_NODES = 32_768;
    // Corners whose legs are this close to straight, or to doubling back, are not rounded.
    private static final double CORNER_EPSILON = 1.0E-3D;
    // Lengths below this are treated as zero when a corner is measured.
    private static final double LENGTH_EPSILON = 1.0E-6D;

    private EssentiaStreamRoute() {
    }

    /**
     * A route node: the point, and whether the head walks through it exactly (on a helix or an arc) rather than steering to it.
     */
    record Node(Vec3 point, boolean exact) {
    }

    /**
     * Builds the route with no corner rounding.
     */
    static List<Node> expand(Vec3 from, List<Vec3> waypoints, List<EssentiaStreamParticleOptions.Twirl> twirls, Vec3 to) {
        return expand(from, waypoints, twirls, to, 0.0D);
    }

    /**
     * Builds the route from {@code from} through the waypoints to {@code to}, inserting each twirl before the waypoint at its
     * index. Twirls with the same index keep their order in the list. Each corner between two legs is rounded by an arc of
     * {@code cornerRadius}, unless a twirl leaves from it (its previous point is a helix end). A corner next to a twirl's start is
     * rounded toward the start, which is on the tangent line from the corner.
     */
    static List<Node> expand(Vec3 from, List<Vec3> waypoints, List<EssentiaStreamParticleOptions.Twirl> twirls, Vec3 to, double cornerRadius) {
        List<Node> nodes = new ArrayList<>(waypoints.size() + 2);
        nodes.add(new Node(from, false));

        List<EssentiaStreamParticleOptions.Twirl> sorted = new ArrayList<>(twirls);
        // A stable sort keeps the call order of twirls that share an index.
        sorted.sort(Comparator.comparingInt(EssentiaStreamParticleOptions.Twirl::index));
        int exactBudget = Math.max(0, MAX_ROUTE_NODES - (waypoints.size() + 2));
        int remainingExactBudget = exactBudget;
        double helixSpacing = helixSpacing(sorted, waypoints.size(), exactBudget);
        int next = 0;
        // The last point of the route that is a waypoint or a helix end, not an arc point.
        Vec3 anchor = from;
        for (int index = 0; index <= waypoints.size(); index++) {
            boolean twirlHere = false;
            while (next < sorted.size() && sorted.get(next).index() == index) {
                int added = addHelix(nodes, sorted.get(next), anchor, helixSpacing, remainingExactBudget);
                if (added > 0) {
                    remainingExactBudget -= added;
                    anchor = nodes.getLast().point();
                    twirlHere = true;
                }
                next++;
            }
            if (index == waypoints.size()) {
                break;
            }

            Vec3 point = waypoints.get(index);
            if (cornerRadius > 0.0D && !twirlHere && remainingExactBudget >= 2) {
                Vec3 after = index + 1 < waypoints.size() ? waypoints.get(index + 1) : to;
                EssentiaStreamParticleOptions.Twirl startingTwirl = firstTwirlAt(sorted, index + 1);
                if (startingTwirl != null) {
                    // The next leg is the tangent line to the helix, so the arc is tangent to it too.
                    after = helixStart(point, startingTwirl);
                }
                Corner corner = Corner.of(anchor, point, after, cornerRadius);
                if (corner != null) {
                    remainingExactBudget -= addCorner(nodes, corner, remainingExactBudget);
                    anchor = point;
                    continue;
                }
            }
            nodes.add(new Node(point, false));
            anchor = point;
        }
        nodes.add(new Node(to, false));
        return List.copyOf(nodes);
    }

    private static double helixSpacing(List<EssentiaStreamParticleOptions.Twirl> sorted, int waypointCount, int exactBudget) {
        double totalCircumference = 0.0D;
        int activeTwirls = 0;
        for (EssentiaStreamParticleOptions.Twirl twirl : sorted) {
            if (twirl.index() <= waypointCount && twirl.turns() != 0.0F) {
                totalCircumference += 2.0D * Math.PI * twirl.radius() * Math.abs(twirl.turns());
                activeTwirls++;
            }
        }
        if (activeTwirls == 0) {
            return TWIRL_POINT_SPACING;
        }
        return Math.max(TWIRL_POINT_SPACING, totalCircumference / Math.max(1, exactBudget - activeTwirls));
    }

    private static EssentiaStreamParticleOptions.Twirl firstTwirlAt(List<EssentiaStreamParticleOptions.Twirl> sorted, int index) {
        for (EssentiaStreamParticleOptions.Twirl twirl : sorted) {
            if (twirl.index() == index && twirl.turns() != 0.0F) {
                return twirl;
            }
        }
        return null;
    }

    // The first point of a helix, on the circle where the tangent from the previous point touches it.
    private static Vec3 helixStart(Vec3 previous, EssentiaStreamParticleOptions.Twirl twirl) {
        double direction = Math.signum(twirl.turns());
        double angle = startAngle(previous, twirl.center(), twirl.radius(), direction);
        return new Vec3(
                twirl.center().x + twirl.radius() * Math.cos(angle),
                twirl.startY(),
                twirl.center().z + twirl.radius() * Math.sin(angle)
        );
    }

    private static int addCorner(List<Node> nodes, Corner corner, int maxExtraNodes) {
        nodes.add(new Node(corner.start(), false));
        int steps = Math.min(Math.max(2, (int) Math.ceil(corner.radius() * corner.sweep() / TWIRL_POINT_SPACING)), maxExtraNodes);
        for (int step = 1; step < steps; step++) {
            double angle = corner.sweep() * step / steps;
            nodes.add(new Node(corner.pointAt(angle), true));
        }
        nodes.add(new Node(corner.end(), true));
        return steps;
    }

    private static int addHelix(List<Node> nodes, EssentiaStreamParticleOptions.Twirl twirl, Vec3 previous, double spacing, int maxNodes) {
        if (twirl.turns() == 0.0F || maxNodes < 3) {
            return 0;
        }
        Vec3 centre = twirl.center();
        double direction = Math.signum(twirl.turns());
        double startAngle = startAngle(previous, centre, twirl.radius(), direction);

        double turns = twirl.turns();
        double circumference = 2.0D * Math.PI * twirl.radius() * Math.abs(turns);
        int steps = Math.min(Math.max(2, (int) Math.ceil(circumference / spacing)), maxNodes - 1);
        for (int step = 0; step <= steps; step++) {
            double fraction = (double) step / steps;
            double angle = startAngle + direction * 2.0D * Math.PI * Math.abs(turns) * fraction;
            double y = twirl.startY() + (twirl.endY() - twirl.startY()) * fraction;
            Vec3 point = new Vec3(
                    centre.x + twirl.radius() * Math.cos(angle),
                    y,
                    centre.z + twirl.radius() * Math.sin(angle)
            );
            nodes.add(new Node(point, true));
        }
        return steps + 1;
    }

    // The helix starts at the point of the circle where a straight line from the previous point touches it, in the direction
    // of the turn. The approach then joins the helix without a corner. If the previous point is inside the circle, there is no
    // tangent, and the helix starts at the angle of the previous point instead.
    private static double startAngle(Vec3 previous, Vec3 centre, double radius, double direction) {
        double dx = previous.x - centre.x;
        double dz = previous.z - centre.z;
        double distance = Math.hypot(dx, dz);
        double angle = Math.atan2(dz, dx);
        if (distance <= radius) {
            return angle;
        }
        double offset = Math.acos(radius / distance);
        double forward = angle + offset;
        double backward = angle - offset;
        return tangentScore(previous, centre, radius, direction, forward) >= tangentScore(previous, centre, radius, direction, backward)
                ? forward
                : backward;
    }

    // How well the straight line from the previous point to the tangent point at this angle lines up with the turn there.
    private static double tangentScore(Vec3 previous, Vec3 centre, double radius, double direction, double angle) {
        double toTangentX = centre.x + radius * Math.cos(angle) - previous.x;
        double toTangentZ = centre.z + radius * Math.sin(angle) - previous.z;
        // The turn at this angle runs along (-sin, cos), reversed for a clockwise turn.
        double turnX = -Math.sin(angle) * direction;
        double turnZ = Math.cos(angle) * direction;
        return toTangentX * turnX + toTangentZ * turnZ;
    }

    /**
     * The length of the route in blocks, following its points.
     */
    static double length(List<Node> route) {
        double total = 0.0D;
        for (int index = 1; index < route.size(); index++) {
            total += route.get(index - 1).point().distanceTo(route.get(index).point());
        }
        return total;
    }

    /**
     * A corner rounded by a circular arc, tangent to both legs.
     *
     * @param start  the tangent point on the leg from the previous point
     * @param end    the tangent point on the leg to the next point
     * @param centre the centre of the arc
     * @param radius the radius of the arc, which is smaller than requested if the legs are too short for it
     * @param normal the axis of the arc, in the plane of the corner
     * @param first  the unit vector from the centre to the start
     * @param sweep  the angle the arc turns through, in radians
     */
    private record Corner(Vec3 start, Vec3 end, Vec3 centre, double radius, Vec3 normal, Vec3 first, double sweep) {

        // Rounds the corner at point between the legs from before and to after. Null if the legs are straight or double back.
        static Corner of(Vec3 before, Vec3 point, Vec3 after, double requestedRadius) {
            Vec3 toBefore = before.subtract(point);
            Vec3 toAfter = after.subtract(point);
            double lengthBefore = toBefore.length();
            double lengthAfter = toAfter.length();
            if (lengthBefore < LENGTH_EPSILON || lengthAfter < LENGTH_EPSILON) {
                return null;
            }
            Vec3 unitBefore = toBefore.scale(1.0D / lengthBefore);
            Vec3 unitAfter = toAfter.scale(1.0D / lengthAfter);
            // The angle between the two legs, measured inside the corner.
            double angle = Math.acos(Math.max(-1.0D, Math.min(1.0D, unitBefore.dot(unitAfter))));
            if (angle < CORNER_EPSILON || angle > Math.PI - CORNER_EPSILON) {
                return null;
            }

            double halfAngle = angle / 2.0D;
            double radius = requestedRadius;
            double tangentLength = radius / Math.tan(halfAngle);
            // Each corner takes at most half of the shorter leg, so neighbouring corners never overlap.
            double limit = 0.5D * Math.min(lengthBefore, lengthAfter);
            if (tangentLength > limit) {
                tangentLength = limit;
                radius = limit * Math.tan(halfAngle);
            }

            Vec3 start = point.add(unitBefore.scale(tangentLength));
            Vec3 end = point.add(unitAfter.scale(tangentLength));
            Vec3 bisector = unitBefore.add(unitAfter).normalize();
            Vec3 centre = point.add(bisector.scale(radius / Math.sin(halfAngle)));
            Vec3 first = start.subtract(centre).normalize();
            Vec3 normal = unitBefore.cross(unitAfter).normalize();
            // The arc must turn from the start toward the end, so the axis is flipped if needed.
            if (normal.cross(first).dot(end.subtract(centre)) < 0.0D) {
                normal = normal.reverse();
            }
            return new Corner(start, end, centre, radius, normal, first, Math.PI - angle);
        }

        // The point on the arc after turning through angle radians from the start.
        Vec3 pointAt(double angle) {
            Vec3 across = this.normal.cross(this.first);
            return this.centre.add(this.first.scale(this.radius * Math.cos(angle)))
                    .add(across.scale(this.radius * Math.sin(angle)));
        }
    }
}
