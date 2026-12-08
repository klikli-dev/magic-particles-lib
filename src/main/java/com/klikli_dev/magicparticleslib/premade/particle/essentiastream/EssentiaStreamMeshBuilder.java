// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib.premade.particle.essentiastream;

import com.klikli_dev.magicparticleslib.extrusion.AffineTransform2D;
import com.klikli_dev.magicparticleslib.extrusion.Contour2D;
import com.klikli_dev.magicparticleslib.extrusion.Extrusion;
import com.klikli_dev.magicparticleslib.extrusion.ExtrusionMesh;
import com.klikli_dev.magicparticleslib.extrusion.ExtrusionOptions;
import com.klikli_dev.magicparticleslib.extrusion.JoinStyle;
import com.klikli_dev.magicparticleslib.extrusion.NormalStyle;
import com.klikli_dev.magicparticleslib.extrusion.PathPoint;
import com.klikli_dev.magicparticleslib.extrusion.TextureCoordinateMode;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns the stream's render samples into a tube mesh.
 * <p>
 * Every sample knows when it was laid ({@code birth}, in ticks). Its age in ticks, {@code slot = time - birth}, is used for
 * the head and tail shaping. The ripple, wobble and shimmer use the phase {@code slot + time}. Samples that were laid while
 * the head was slow are close together, so those patterns bunch there, and fast segments stretch them.
 * <p>
 * The texture V of each ring is {@code 0.075 * slot}, so the texture is a function of the time a sample has been laid. It
 * flows continuously along the body, independent of the speed.
 */
final class EssentiaStreamMeshBuilder {
    // Eight sides is round enough for a liquid tube at this size while keeping the vertex count low.
    private static final int TUBE_SEGMENTS = 8;
    // The head ring is never zero. The sweep skips faces whose ring edges have zero length, so a zero-radius head drops the
    // faces of the whole tip and leaves it open. One millimetre keeps the faces, and the tip still reads as a point.
    private static final float TIP_RADIUS = 0.001F;
    // Every ring is at least this wide (10 micrometres). The sweep drops faces between rings whose edges are shorter than about
    // 1e-6 blocks, so a taper that gets smaller than that would leave a hole, one ring in from either end.
    private static final float RING_FLOOR = 1.0E-5F;
    // A travel vector shorter than this (squared) is treated as no travel.
    private static final double TRAVEL_EPSILON = 1.0E-12D;
    // The tip's neighbour counts as agreeing with the travel when it points backward at least this well (cosine of 60 degrees).
    private static final double TIP_AGREEMENT = 0.5D;
    private static final Contour2D TUBE_CONTOUR = Contour2D.circle(1.0D, TUBE_SEGMENTS);
    // Texture V per tick since the sample was laid.
    static final double TEXTURE_REPEATS_PER_TICK = 0.075D;
    // Head: the first ticks are radius zero, then the radius blends up to the full body over a few samples.
    private static final double HEAD_ZERO_TICKS = 1.0D;
    private static final double HEAD_FULL_TICKS = 5.0D;
    // Tail: the samples within this many ticks of the back end taper with a cosine.
    private static final double TAIL_TICKS = 10.0D;
    // Ripple: radius varies by this fraction, one wave every 3 ticks of phase.
    private static final double RIPPLE_DEPTH = 0.2D;
    private static final double RIPPLE_DIVISOR = 3.0D;
    // Shimmer only darkens: brightness dips by this fraction, one wave every 2 ticks of phase.
    private static final double SHIMMER_DEPTH = 0.1D;
    private static final double SHIMMER_DIVISOR = 2.0D;
    // Centre-line wobble, in blocks, with a different period per axis.
    static final double WOBBLE_AMPLITUDE = 0.03D;
    private static final double WOBBLE_DIVISOR_X = 6.0D;
    private static final double WOBBLE_DIVISOR_Y = 7.0D;
    private static final double WOBBLE_DIVISOR_Z = 8.0D;
    private static final int OPAQUE = 255;

    private EssentiaStreamMeshBuilder() {
    }

    /**
     * Extrudes the stream.
     * <p>
     * Positions are relative to origin, so the float vertices stay small; the caller translates the pose by origin - camera.
     * {@code time} is the stream's age in ticks including the partial tick, and {@code back} is the birth time of the back end.
     */
    static ExtrusionMesh build(List<EssentiaStreamParticle.TrailSample> samples, Vec3 origin, double time, double back, int rgbColor, Vec3 travel) {
        ArrayList<PathPoint> points = new ArrayList<>(samples.size() + 1);
        for (int index = 0; index < samples.size(); index++) {
            EssentiaStreamParticle.TrailSample sample = samples.get(index);
            double slot = Math.max(0.0D, time - sample.birth());
            double phase = slot + time;
            Vec3 position = wobble(sample.position().subtract(origin), phase);
            float radius = Math.max(radius(sample, slot, phase, back), RING_FLOOR);
            if (index == 0 || index == samples.size() - 1) {
                // Index 0 is the live head, the last index is the tail. Both taper to zero, so both get the minimum radius.
                radius = Math.max(radius, TIP_RADIUS);
            }
            points.add(PathPoint.of(position)
                    .withColor(shimmer(rgbColor, phase))
                    .withContourTransform(AffineTransform2D.scale(radius, radius))
                    .withTextureV(TEXTURE_REPEATS_PER_TICK * slot));
        }
        if (!samples.isEmpty()) {
            addApex(points, samples.getFirst(), time, rgbColor, travel);
        }

        return Extrusion.engine().extrude(TUBE_CONTOUR, points, OPTIONS);
    }

    // The sweep takes the tip's frame from the direction between the first two points, and the frame then propagates along
    // the body. Normally that direction is the body's and agrees with the travel, so no apex is added and the body keeps its
    // frame. At a sharp turn the neighbour swings round, and the tip would point forward. Then the apex sits a little ahead of
    // the head, on its travel, so the tip frame follows the travel. Without travel (the head is still), there is no apex.
    private static void addApex(ArrayList<PathPoint> points, EssentiaStreamParticle.TrailSample head, double time, int rgbColor, Vec3 travel) {
        if (travel.lengthSqr() < TRAVEL_EPSILON || points.size() < 2) {
            return;
        }
        // The decision uses the wobbled points, because those are what the sweep sees. Index 0 is the head, index 1 its neighbour.
        Vec3 headPosition = points.getFirst().position();
        Vec3 travelUnit = travel.normalize();
        Vec3 bodyDirection = points.get(1).position().subtract(headPosition);
        if (bodyDirection.lengthSqr() > TRAVEL_EPSILON && bodyDirection.normalize().dot(travelUnit) < -TIP_AGREEMENT) {
            // The neighbour points backward along the travel, as a tip should. No apex.
            return;
        }
        double slot = Math.max(0.0D, time - head.birth());
        double phase = slot + time;
        Vec3 ahead = headPosition.add(travelUnit.scale(TIP_RADIUS));
        points.addFirst(PathPoint.of(ahead)
                .withColor(shimmer(rgbColor, phase))
                .withContourTransform(AffineTransform2D.scale(TIP_RADIUS, TIP_RADIUS))
                .withTextureV(TEXTURE_REPEATS_PER_TICK * slot));
    }

    // The texture V comes from each point, so the path-length scale and offset are left at their neutral values.
    // The end rings have a minimum radius (TIP_RADIUS), because the sweep drops faces between zero-radius rings. The caps then
    // close the two 1 mm ends, so the stream is a closed mesh.
    // PATH_EDGE normals are enough because the stream is fullbright.
    // VERTEX_CYLINDER maps U around the tube and V along the stream, head first.
    private static final ExtrusionOptions OPTIONS = Extrusion.options()
            .joinStyle(JoinStyle.ANGLE)
            .normalStyle(NormalStyle.PATH_EDGE)
            .capEnds(true)
            .textureMode(TextureCoordinateMode.VERTEX_CYLINDER)
            .tubeSegments(TUBE_SEGMENTS)
            .build();

    private static Vec3 wobble(Vec3 position, double phase) {
        return new Vec3(
                position.x + WOBBLE_AMPLITUDE * Math.sin(phase / WOBBLE_DIVISOR_X),
                position.y + WOBBLE_AMPLITUDE * Math.sin(phase / WOBBLE_DIVISOR_Y),
                position.z + WOBBLE_AMPLITUDE * Math.sin(phase / WOBBLE_DIVISOR_Z)
        );
    }

    private static float radius(EssentiaStreamParticle.TrailSample sample, double slot, double phase, double back) {
        double ripple = 1.0D + RIPPLE_DEPTH * Math.sin(phase / RIPPLE_DIVISOR);
        double raw = sample.radius() * ripple;
        double taper = tailTaper(sample.birth() - back);
        // Clamped so no combination of terms can produce a negative radius.
        return (float) Math.max(0.0D, headCap(slot, sample.base(), raw) * taper);
    }

    // Head cap: zero for the first ticks, then a piecewise-linear blend from zero up to the raw radius.
    // The blend uses the unpulsed base for its base part, so a thinned stream stays thin at its head.
    private static double headCap(double slot, double base, double raw) {
        if (slot <= HEAD_ZERO_TICKS) {
            return 0.0D;
        }
        if (slot >= HEAD_FULL_TICKS) {
            return raw;
        }
        double at2 = 0.25D * base + 0.5D * raw;
        double at3 = 0.5D * base + 0.5D * raw;
        double at4 = (base + 2.0D * raw) / 3.0D;
        if (slot < 2.0D) {
            return Mth.lerp(slot - HEAD_ZERO_TICKS, 0.0D, at2);
        }
        if (slot < 3.0D) {
            return Mth.lerp(slot - 2.0D, at2, at3);
        }
        if (slot < 4.0D) {
            return Mth.lerp(slot - 3.0D, at3, at4);
        }
        return Mth.lerp(slot - 4.0D, at4, raw);
    }

    // Cosine taper from zero at the back end to one, over TAIL_TICKS of the body.
    private static double tailTaper(double ticksFromBack) {
        double fraction = Math.clamp(ticksFromBack / TAIL_TICKS, 0.0D, 1.0D);
        return 0.5D - 0.5D * Math.cos(Math.PI * fraction);
    }

    private static int shimmer(int rgbColor, double phase) {
        // Only darkens: the brightness is capped at the base colour.
        double brightness = Math.min(1.0D, 1.0D - SHIMMER_DEPTH * Math.sin(phase / SHIMMER_DIVISOR));
        return ARGB.color(OPAQUE,
                channel(ARGB.red(rgbColor) * brightness),
                channel(ARGB.green(rgbColor) * brightness),
                channel(ARGB.blue(rgbColor) * brightness));
    }

    private static int channel(double value) {
        return Math.clamp(Mth.floor(value), 0, OPAQUE);
    }
}
