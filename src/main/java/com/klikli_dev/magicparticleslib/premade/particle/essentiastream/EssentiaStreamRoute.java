// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib.premade.particle.essentiastream;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Expands a stream's waypoints and twirls into the nodes the head flies through.
 * <p>
 * A steered node is one the head steers toward, with its reach. An exact node is part of a twirl's helix: the head walks
 * through it at cruise speed along the route, without steering, so the helix keeps its radius and its pitch. The helix
 * starts at a tangent point, so the head joins it along the straight line from the previous point, without a corner.
 */
final class EssentiaStreamRoute {
    // Distance between helix points, in blocks along the helix. The head walks through them, so they must be dense.
    static final double TWIRL_POINT_SPACING = 0.02D;
    // Smallest helix radius and largest number of turns in one twirl.
    static final float MIN_TWIRL_RADIUS = 0.01F;
    static final float MAX_TWIRL_RADIUS = 4.0F;
    static final float MAX_TWIRL_TURNS = 16.0F;

    private EssentiaStreamRoute() {
    }

    /**
     * A route node: the point, and whether the head walks through it exactly (on a helix) rather than steering to it.
     */
    record Node(Vec3 point, boolean exact) {
    }

    /**
     * Builds the route from {@code from} through the waypoints to {@code to}, inserting each twirl before the waypoint at
     * its index. Twirls with the same index keep their order in the list.
     */
    static List<Node> expand(Vec3 from, List<Vec3> waypoints, List<EssentiaStreamParticleOptions.Twirl> twirls, Vec3 to) {
        List<Node> nodes = new ArrayList<>(waypoints.size() + 2);
        nodes.add(new Node(from, false));

        List<EssentiaStreamParticleOptions.Twirl> sorted = new ArrayList<>(twirls);
        // A stable sort keeps the call order of twirls that share an index.
        sorted.sort(Comparator.comparingInt(EssentiaStreamParticleOptions.Twirl::index));
        int next = 0;
        for (int index = 0; index <= waypoints.size(); index++) {
            while (next < sorted.size() && sorted.get(next).index() == index) {
                addHelix(nodes, sorted.get(next));
                next++;
            }
            if (index < waypoints.size()) {
                nodes.add(new Node(waypoints.get(index), false));
            }
        }
        nodes.add(new Node(to, false));
        return List.copyOf(nodes);
    }

    private static void addHelix(List<Node> nodes, EssentiaStreamParticleOptions.Twirl twirl) {
        if (twirl.turns() == 0.0F) {
            return;
        }
        Vec3 previous = nodes.get(nodes.size() - 1).point();
        Vec3 centre = twirl.center();
        double direction = Math.signum(twirl.turns());
        double startAngle = startAngle(previous, centre, twirl.radius(), direction);

        double turns = twirl.turns();
        double circumference = 2.0D * Math.PI * twirl.radius() * Math.abs(turns);
        int steps = Math.max(2, (int) Math.ceil(circumference / TWIRL_POINT_SPACING));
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
}
