// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib.premade.particle.essentiastream;

import com.klikli_dev.magicparticleslib.registry.ParticleTypeRegistry;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Options for an essentia stream: a worm-shaped body that flies from {@code from} to {@code to}.
 * <p>
 * The source is {@code from}, not the particle spawn position, so the same options can be used with
 * {@code ServerLevel.sendParticles} as well as {@code ClientLevel.addParticle}.
 * <p>
 * Ports ({@link StreamPort}) and twirls ({@link Twirl}) are resolved into these plain fields by {@link Builder}.
 * Every field added after the first release has a default that keeps the earlier behaviour, both in the codecs and in the
 * 11-argument constructor.
 *
 * @param from            start of the stream
 * @param to              destination the stream flies to and drains into
 * @param color           packed RGB color (the upper 8 bits are ignored)
 * @param seed            seed for the launch direction and the radius variation and pulse
 * @param radius          body radius in blocks, before the per-stream variation
 * @param extend          minimum body length in ticks when the stream is created (the body is {@code max(length, extend)});
 *                        a merge into a live stream adds {@code max(extend, 5)} ticks, capped by {@code maxBodyTicks}
 * @param verticalBoost   initial upward speed in blocks per second; 0 disables it
 * @param waypoints       optional intermediate points the stream steers through before {@code to}
 * @param launchDirection optional direction to leave {@code from} in; empty for a seeded launch
 * @param length          body length in ticks of travel: the body is the path the head flew in the last {@code length} ticks
 * @param speed           head speed in blocks per second. The steering and the launch scale with it
 * @param waypointReach   distance in blocks at which a steered waypoint counts as reached. Smaller values turn corners more
 *                        tightly. The reach is never below two ticks of diagonal travel ({@code 2 * (speed / 20) * sqrt(3)}, about 0.2165 blocks at the default speed), so the head cannot skip a waypoint
 * @param legStiffness    how strongly the head is held on the straight line of its current leg, per tick squared. 0 disables
 *                        it. Values around 0.1 to 0.3 keep legs straight, and they are what makes small reaches clean
 * @param maxBodyTicks    cap on the body length in ticks, including merges. 0 means no cap. With a cap, a continuously
 *                        re-emitted stream keeps a body of this many ticks, and its drain after the last emit is this long
 * @param twirls          helical segments inserted into the route, see {@link Twirl}
 * @param cornerRadius    radius in blocks of the arc that rounds each corner between two legs of the route. 0 keeps the corners sharp.
 *                        The arc is clamped to half of the shorter adjacent leg. See {@link Builder#cornerRadius(float)}
 * @param anchorTail      whether the tail stays at the source while the stream is fed, see {@link Builder#anchorTail(boolean)}
 * @param key             identity of the stream, for extending it: an emit with the same key extends the live stream with this
 *                        key instead of starting a new one. Empty means the stream is not keyed. See {@link Builder#key(String)}
 */
public record EssentiaStreamParticleOptions(
        Vec3 from,
        Vec3 to,
        int color,
        int seed,
        float radius,
        int extend,
        float verticalBoost,
        List<Vec3> waypoints,
        Optional<Vec3> launchDirection,
        int length,
        float speed,
        float waypointReach,
        float legStiffness,
        int maxBodyTicks,
        List<Twirl> twirls,
        Optional<String> key,
        float cornerRadius,
        boolean anchorTail
) implements ParticleOptions {
    // Corners stay sharp by default, as before cornerRadius existed.
    public static final float DEFAULT_CORNER_RADIUS = 0.0F;
    public static final float MAX_CORNER_RADIUS = 4.0F;
    public static final float DEFAULT_RADIUS = 0.15F;
    public static final int DEFAULT_EXTEND = 0;
    public static final float DEFAULT_VERTICAL_BOOST = 0.0F;
    // Twenty ticks of travel: about one block at the default speed.
    public static final int DEFAULT_LENGTH = 20;
    public static final int MIN_LENGTH = 1;
    public static final int MAX_LENGTH = 400;
    public static final float DEFAULT_SPEED = 1.25F;
    // Slowest is syrupy but still moves; fastest is a fast streak that the sampling and steering still handle.
    public static final float MIN_SPEED = 0.25F;
    public static final float MAX_SPEED = 20.0F;
    // The reach used before waypointReach existed. Reaches below two ticks of diagonal travel are raised to that, so the head cannot skip one.
    public static final float DEFAULT_WAYPOINT_REACH = 0.4F;
    public static final float MIN_WAYPOINT_REACH = 0.01F;
    public static final float MAX_WAYPOINT_REACH = 4.0F;
    public static final float DEFAULT_LEG_STIFFNESS = 0.0F;
    // Above this the cross-track correction overshoots the line.
    public static final float MAX_LEG_STIFFNESS = 1.0F;
    // 0 means the body is not capped, which is how streams behaved before maxBodyTicks existed.
    public static final int DEFAULT_MAX_BODY_TICKS = 0;
    public static final int TICKS_PER_SECOND = 20;
    // Routes shorter than this go straight to the target, without the port clearance points.
    public static final double SHORT_ROUTE_DISTANCE = 1.75D;
    public static final int MAX_WAYPOINTS = 512;
    public static final int MAX_TWIRLS = 64;
    private static final int VEC3_WIRE_BYTES = Double.BYTES * 3;
    private static final int MIN_TWIRL_WIRE_BYTES = 1 + VEC3_WIRE_BYTES + Float.BYTES * 4;
    private static final int RGB_MASK = 0xFFFFFF;

    /**
     * A helical segment of the route: the head spirals around a vertical axis from {@code startY} to {@code endY}.
     * <p>
     * The helix starts at the height {@code startY}, at the point of its circle that a straight line from the point before it
     * in the route touches, so the stream joins the helix without a corner. It turns {@code turns} times around
     * {@code center}, counter-clockwise when seen from above for positive turns, and clockwise for negative ones. The head
     * walks the helix at cruise speed, so its radius and its pitch are the ones given here, whatever the steering does
     * elsewhere. The helix's own points are never steered to, so {@link Builder#waypointReach(float)} does not change it.
     *
     * @param index   the number of waypoints before the helix. The helix is inserted before the waypoint at this index,
     *                so 0 puts it straight after {@code from}, and the number of waypoints puts it just before {@code to}
     * @param center  a point on the axis. Only its x and z are used for the circle
     * @param radius  radius of the helix in blocks, from 0.01 to 4.0
     * @param turns   number of turns; the sign sets the direction. Zero adds nothing. Up to 16 in magnitude
     * @param startY  height of the first point of the helix
     * @param endY    height of the last point of the helix
     */
    public record Twirl(int index, Vec3 center, float radius, float turns, float startY, float endY) {
        public Twirl {
            index = Math.max(0, index);
            center = center == null ? Vec3.ZERO : center;
            radius = Float.isNaN(radius) ? EssentiaStreamRoute.MIN_TWIRL_RADIUS : Math.clamp(radius, EssentiaStreamRoute.MIN_TWIRL_RADIUS, EssentiaStreamRoute.MAX_TWIRL_RADIUS);
            turns = Float.isNaN(turns) ? 0.0F : Math.clamp(turns, -EssentiaStreamRoute.MAX_TWIRL_TURNS, EssentiaStreamRoute.MAX_TWIRL_TURNS);
            startY = Float.isNaN(startY) ? 0.0F : startY;
            endY = Float.isNaN(endY) ? 0.0F : endY;
        }
    }

    public EssentiaStreamParticleOptions {
        from = from == null ? Vec3.ZERO : from;
        to = to == null ? Vec3.ZERO : to;
        color = color & RGB_MASK;
        radius = Math.max(0.0F, Float.isNaN(radius) ? 0.0F : radius);
        extend = Math.max(0, extend);
        verticalBoost = Float.isNaN(verticalBoost) ? 0.0F : Math.clamp(verticalBoost, -MAX_SPEED, MAX_SPEED);
        waypoints = clampList(waypoints, MAX_WAYPOINTS);
        launchDirection = launchDirection == null ? Optional.empty() : launchDirection;
        length = Math.clamp(length, MIN_LENGTH, MAX_LENGTH);
        speed = Float.isNaN(speed) ? DEFAULT_SPEED : Math.clamp(speed, MIN_SPEED, MAX_SPEED);
        waypointReach = Float.isNaN(waypointReach) ? DEFAULT_WAYPOINT_REACH : Math.clamp(waypointReach, MIN_WAYPOINT_REACH, MAX_WAYPOINT_REACH);
        legStiffness = Float.isNaN(legStiffness) ? DEFAULT_LEG_STIFFNESS : Math.clamp(legStiffness, 0.0F, MAX_LEG_STIFFNESS);
        maxBodyTicks = Math.clamp(maxBodyTicks, 0, MAX_LENGTH);
        twirls = clampList(twirls, MAX_TWIRLS);
        key = key == null ? Optional.empty() : key;
        cornerRadius = Float.isNaN(cornerRadius) ? 0.0F : Math.clamp(cornerRadius, 0.0F, MAX_CORNER_RADIUS);
    }

    /**
     * The 11-argument constructor from before waypoint reach, leg stiffness, the body cap and twirls existed.
     * It uses the defaults for those, so the stream behaves as it did.
     */
    public EssentiaStreamParticleOptions(Vec3 from, Vec3 to, int color, int seed, float radius, int extend, float verticalBoost, List<Vec3> waypoints, Optional<Vec3> launchDirection, int length, float speed) {
        this(from, to, color, seed, radius, extend, verticalBoost, waypoints, launchDirection, length, speed, DEFAULT_WAYPOINT_REACH, DEFAULT_LEG_STIFFNESS, DEFAULT_MAX_BODY_TICKS, List.of(), Optional.empty(), DEFAULT_CORNER_RADIUS, false);
    }

    private static final Codec<Twirl> TWIRL_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("index", 0).forGetter(Twirl::index),
            Vec3.CODEC.fieldOf("center").forGetter(Twirl::center),
            Codec.FLOAT.fieldOf("radius").forGetter(Twirl::radius),
            Codec.FLOAT.fieldOf("turns").forGetter(Twirl::turns),
            Codec.FLOAT.fieldOf("startY").forGetter(Twirl::startY),
            Codec.FLOAT.fieldOf("endY").forGetter(Twirl::endY)
    ).apply(instance, Twirl::new));

    // A record codec takes at most sixteen fields, so the codec is two groups joined into one.
    private record CoreCodecFields(Vec3 from, Vec3 to, int color, int seed, float radius, int extend, float verticalBoost, List<Vec3> waypoints) {
    }

    private record ShapeCodecFields(Optional<Vec3> launchDirection, int length, float speed, float waypointReach, float legStiffness,
                                    int maxBodyTicks, List<Twirl> twirls, Optional<String> key, float cornerRadius, boolean anchorTail) {
    }

    private static final MapCodec<CoreCodecFields> CORE_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vec3.CODEC.fieldOf("from").forGetter(CoreCodecFields::from),
            Vec3.CODEC.fieldOf("to").forGetter(CoreCodecFields::to),
            Codec.INT.fieldOf("color").forGetter(CoreCodecFields::color),
            Codec.INT.fieldOf("seed").forGetter(CoreCodecFields::seed),
            Codec.FLOAT.fieldOf("radius").forGetter(CoreCodecFields::radius),
            Codec.INT.fieldOf("extend").forGetter(CoreCodecFields::extend),
            Codec.FLOAT.fieldOf("verticalBoost").forGetter(CoreCodecFields::verticalBoost),
            Vec3.CODEC.listOf().optionalFieldOf("waypoints", List.of()).forGetter(CoreCodecFields::waypoints)
    ).apply(instance, CoreCodecFields::new));

    private static final MapCodec<ShapeCodecFields> SHAPE_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vec3.CODEC.optionalFieldOf("launchDirection").forGetter(ShapeCodecFields::launchDirection),
            Codec.INT.optionalFieldOf("length", DEFAULT_LENGTH).forGetter(ShapeCodecFields::length),
            Codec.FLOAT.optionalFieldOf("speed", DEFAULT_SPEED).forGetter(ShapeCodecFields::speed),
            Codec.FLOAT.optionalFieldOf("waypointReach", DEFAULT_WAYPOINT_REACH).forGetter(ShapeCodecFields::waypointReach),
            Codec.FLOAT.optionalFieldOf("legStiffness", DEFAULT_LEG_STIFFNESS).forGetter(ShapeCodecFields::legStiffness),
            Codec.INT.optionalFieldOf("maxBodyTicks", DEFAULT_MAX_BODY_TICKS).forGetter(ShapeCodecFields::maxBodyTicks),
            TWIRL_CODEC.listOf().optionalFieldOf("twirls", List.of()).forGetter(ShapeCodecFields::twirls),
            Codec.STRING.optionalFieldOf("key").forGetter(ShapeCodecFields::key),
            Codec.FLOAT.optionalFieldOf("cornerRadius", DEFAULT_CORNER_RADIUS).forGetter(ShapeCodecFields::cornerRadius),
            Codec.BOOL.optionalFieldOf("anchorTail", false).forGetter(ShapeCodecFields::anchorTail)
    ).apply(instance, ShapeCodecFields::new));

    public static final MapCodec<EssentiaStreamParticleOptions> CODEC = Codec.mapPair(CORE_CODEC, SHAPE_CODEC).xmap(
            pair -> new EssentiaStreamParticleOptions(
                    pair.getFirst().from(), pair.getFirst().to(), pair.getFirst().color(), pair.getFirst().seed(), pair.getFirst().radius(),
                    pair.getFirst().extend(), pair.getFirst().verticalBoost(), pair.getFirst().waypoints(),
                    pair.getSecond().launchDirection(), pair.getSecond().length(), pair.getSecond().speed(), pair.getSecond().waypointReach(),
                    pair.getSecond().legStiffness(), pair.getSecond().maxBodyTicks(), pair.getSecond().twirls(), pair.getSecond().key(),
                    pair.getSecond().cornerRadius(), pair.getSecond().anchorTail()),
            options -> Pair.of(
                    new CoreCodecFields(options.from(), options.to(), options.color(), options.seed(), options.radius(), options.extend(),
                            options.verticalBoost(), options.waypoints()),
                    new ShapeCodecFields(options.launchDirection(), options.length(), options.speed(), options.waypointReach(),
                            options.legStiffness(), options.maxBodyTicks(), options.twirls(), options.key(), options.cornerRadius(),
                            options.anchorTail()))
    );

    // The record has more fields than StreamCodec.composite supports, so the network format is written by hand.
    public static final StreamCodec<RegistryFriendlyByteBuf, EssentiaStreamParticleOptions> STREAM_CODEC = StreamCodec.of(
            EssentiaStreamParticleOptions::encode,
            EssentiaStreamParticleOptions::decode
    );

    public static Builder builder(int color) {
        return new Builder(color);
    }

    public static EssentiaStreamParticleOptions of(Vec3 from, Vec3 to, int color) {
        return of(from, to, color, DEFAULT_RADIUS, DEFAULT_EXTEND);
    }

    public static EssentiaStreamParticleOptions of(Vec3 from, Vec3 to, int color, float radius, int extend) {
        return of(from, to, color, radius, extend, DEFAULT_LENGTH);
    }

    public static EssentiaStreamParticleOptions of(Vec3 from, Vec3 to, int color, float radius, int extend, int length) {
        return of(from, to, color, radius, extend, length, DEFAULT_SPEED);
    }

    public static EssentiaStreamParticleOptions of(Vec3 from, Vec3 to, int color, float radius, int extend, int length, float speed) {
        return new EssentiaStreamParticleOptions(from, to, color, RandomSource.create().nextInt(), radius, extend, DEFAULT_VERTICAL_BOOST, List.of(), Optional.empty(), length, speed);
    }

    /**
     * The length of the route from {@link #from()} through the waypoints and twirls to {@link #to()}, in blocks. A twirl
     * counts its whole helix.
     */
    public double routeLength() {
        return EssentiaStreamRoute.length(EssentiaStreamRoute.expand(this.from, this.waypoints, this.twirls, this.to, this.cornerRadius));
    }

    /**
     * An approximate flight time in ticks: the route length divided by the speed per tick. It ignores steering, so it is
     * an estimate, not a bound. Real flights usually take longer because of the steering turns. Diagonal routes can be
     * faster, since the per-axis velocity clamp lets the total speed reach up to about âˆš3 times the speed.
     */
    public int straightFlightTicks() {
        double cruisePerTick = this.speed / TICKS_PER_SECOND;
        return (int) Math.ceil(this.routeLength() / cruisePerTick);
    }

    @Override
    public @NonNull ParticleType<EssentiaStreamParticleOptions> getType() {
        return ParticleTypeRegistry.ESSENTIA_STREAM.get();
    }

    private static void encode(RegistryFriendlyByteBuf buf, EssentiaStreamParticleOptions value) {
        Vec3.STREAM_CODEC.encode(buf, value.from());
        Vec3.STREAM_CODEC.encode(buf, value.to());
        ByteBufCodecs.INT.encode(buf, value.color());
        ByteBufCodecs.VAR_INT.encode(buf, value.seed());
        ByteBufCodecs.FLOAT.encode(buf, value.radius());
        ByteBufCodecs.VAR_INT.encode(buf, value.extend());
        ByteBufCodecs.FLOAT.encode(buf, value.verticalBoost());
        buf.writeVarInt(value.waypoints().size());
        for (Vec3 waypoint : value.waypoints()) {
            Vec3.STREAM_CODEC.encode(buf, waypoint);
        }
        buf.writeBoolean(value.launchDirection().isPresent());
        value.launchDirection().ifPresent(direction -> Vec3.STREAM_CODEC.encode(buf, direction));
        ByteBufCodecs.VAR_INT.encode(buf, value.length());
        ByteBufCodecs.FLOAT.encode(buf, value.speed());
        ByteBufCodecs.FLOAT.encode(buf, value.waypointReach());
        ByteBufCodecs.FLOAT.encode(buf, value.legStiffness());
        ByteBufCodecs.VAR_INT.encode(buf, value.maxBodyTicks());
        buf.writeVarInt(value.twirls().size());
        for (Twirl twirl : value.twirls()) {
            ByteBufCodecs.VAR_INT.encode(buf, twirl.index());
            Vec3.STREAM_CODEC.encode(buf, twirl.center());
            ByteBufCodecs.FLOAT.encode(buf, twirl.radius());
            ByteBufCodecs.FLOAT.encode(buf, twirl.turns());
            ByteBufCodecs.FLOAT.encode(buf, twirl.startY());
            ByteBufCodecs.FLOAT.encode(buf, twirl.endY());
        }
        buf.writeBoolean(value.key().isPresent());
        value.key().ifPresent(buf::writeUtf);
        ByteBufCodecs.FLOAT.encode(buf, value.cornerRadius());
        buf.writeBoolean(value.anchorTail());
    }

    private static EssentiaStreamParticleOptions decode(RegistryFriendlyByteBuf buf) {
        Vec3 from = Vec3.STREAM_CODEC.decode(buf);
        Vec3 to = Vec3.STREAM_CODEC.decode(buf);
        int color = ByteBufCodecs.INT.decode(buf);
        int seed = ByteBufCodecs.VAR_INT.decode(buf);
        float radius = ByteBufCodecs.FLOAT.decode(buf);
        int extend = ByteBufCodecs.VAR_INT.decode(buf);
        float verticalBoost = ByteBufCodecs.FLOAT.decode(buf);
        int waypointCount = readBoundedCount(buf, MAX_WAYPOINTS, VEC3_WIRE_BYTES, "waypoints");
        List<Vec3> waypoints = new ArrayList<>(waypointCount);
        for (int index = 0; index < waypointCount; index++) {
            waypoints.add(Vec3.STREAM_CODEC.decode(buf));
        }
        Optional<Vec3> launchDirection = buf.readBoolean() ? Optional.of(Vec3.STREAM_CODEC.decode(buf)) : Optional.empty();
        int length = ByteBufCodecs.VAR_INT.decode(buf);
        float speed = ByteBufCodecs.FLOAT.decode(buf);
        float waypointReach = ByteBufCodecs.FLOAT.decode(buf);
        float legStiffness = ByteBufCodecs.FLOAT.decode(buf);
        int maxBodyTicks = ByteBufCodecs.VAR_INT.decode(buf);
        int twirlCount = readBoundedCount(buf, MAX_TWIRLS, MIN_TWIRL_WIRE_BYTES, "twirls");
        List<Twirl> twirls = new ArrayList<>(twirlCount);
        for (int index = 0; index < twirlCount; index++) {
            int twirlIndex = ByteBufCodecs.VAR_INT.decode(buf);
            Vec3 center = Vec3.STREAM_CODEC.decode(buf);
            float twirlRadius = ByteBufCodecs.FLOAT.decode(buf);
            float turns = ByteBufCodecs.FLOAT.decode(buf);
            float startY = ByteBufCodecs.FLOAT.decode(buf);
            float endY = ByteBufCodecs.FLOAT.decode(buf);
            twirls.add(new Twirl(twirlIndex, center, twirlRadius, turns, startY, endY));
        }
        Optional<String> key = buf.readBoolean() ? Optional.of(buf.readUtf()) : Optional.empty();
        float cornerRadius = ByteBufCodecs.FLOAT.decode(buf);
        boolean anchorTail = buf.readBoolean();
        return new EssentiaStreamParticleOptions(from, to, color, seed, radius, extend, verticalBoost, waypoints, launchDirection, length, speed, waypointReach, legStiffness, maxBodyTicks, twirls, key, cornerRadius, anchorTail);
    }

    private static <T> List<T> clampList(List<T> list, int maxSize) {
        if (list == null) {
            return List.of();
        }
        return list.size() > maxSize ? List.copyOf(list.subList(0, maxSize)) : List.copyOf(list);
    }

    private static int readBoundedCount(RegistryFriendlyByteBuf buf, int maxCount, int minBytesPerElement, String name) {
        int count = buf.readVarInt();
        if (count < 0 || count > maxCount) {
            throw new DecoderException("Invalid " + name + " count " + count + " (max " + maxCount + ")");
        }
        int maxAffordable = buf.readableBytes() / minBytesPerElement;
        if (count > maxAffordable) {
            throw new DecoderException(name + " count " + count + " exceeds readable buffer bytes (" + buf.readableBytes() + ")");
        }
        return count;
    }

    /**
     * Builds options with optional ports at either end.
     * <p>
     * An exit port sets the source to its anchor, launches the stream toward its clearance point, and makes that point
     * the first waypoint. An entry port sets the destination to its anchor, and makes its clearance point the last
     * waypoint, so the stream dives straight in through the face. Routes shorter than {@link #SHORT_ROUTE_DISTANCE} go
     * straight to the destination without the port clearance points.
     * <p>
     * Explicit waypoints from {@link #via(Vec3)} go between the exit and entry clearance points. They can come from a
     * pathfinder; this builder does not compute them. Twirls from {@link #twirl(Vec3, float, float, float, float)} go at
     * the point in the list where they were added.
     */
    public static final class Builder {
        private final int color;
        private final List<Vec3> via = new ArrayList<>();
        private final List<PendingTwirl> twirls = new ArrayList<>();
        private Vec3 from = Vec3.ZERO;
        private Vec3 to = Vec3.ZERO;
        private StreamPort exit;
        private StreamPort entry;
        private Vec3 launchDirection;
        private Integer seed;
        private float radius = DEFAULT_RADIUS;
        private int extend = DEFAULT_EXTEND;
        private float verticalBoost = DEFAULT_VERTICAL_BOOST;
        private int length = DEFAULT_LENGTH;
        private float speed = DEFAULT_SPEED;
        private float waypointReach = DEFAULT_WAYPOINT_REACH;
        private float legStiffness = DEFAULT_LEG_STIFFNESS;
        private int maxBodyTicks = DEFAULT_MAX_BODY_TICKS;
        private String key;
        private float cornerRadius = DEFAULT_CORNER_RADIUS;
        private boolean anchorTail;

        private Builder(int color) {
            this.color = color;
        }

        public Builder from(Vec3 from) {
            this.from = from;
            this.exit = null;
            return this;
        }

        public Builder exit(StreamPort port) {
            this.exit = port;
            return this;
        }

        public Builder to(Vec3 to) {
            this.to = to;
            this.entry = null;
            return this;
        }

        public Builder entry(StreamPort port) {
            this.entry = port;
            return this;
        }

        public Builder via(Vec3 waypoint) {
            this.via.add(waypoint);
            return this;
        }

        /**
         * Adds a helical segment at this point of the route. See {@link Twirl} for the parameters.
         * <p>
         * For example, a descending spiral over a target that ends at the destination:
         * <pre>{@code
         * builder.twirl(targetCentre, 0.25F, 1.5F, 1.2F, 0.0F).to(targetCentre.add(0.25D, 0.0D, 0.0D));
         * }</pre>
         *
         * @param center the point on the axis of the helix; its y is ignored
         * @param radius radius of the helix in blocks
         * @param turns  number of turns; negative for clockwise
         * @param startY height of the first point of the helix
         * @param endY   height of the last point of the helix
         */
        public Builder twirl(Vec3 center, float radius, float turns, float startY, float endY) {
            // The index is the number of via points so far. build() shifts it past the exit clearance, if there is one.
            this.twirls.add(new PendingTwirl(this.via.size(), new Twirl(0, center, radius, turns, startY, endY)));
            return this;
        }

        public Builder launchDirection(Vec3 direction) {
            this.launchDirection = direction;
            return this;
        }

        public Builder seed(int seed) {
            this.seed = seed;
            return this;
        }

        public Builder radius(float radius) {
            this.radius = radius;
            return this;
        }

        public Builder extend(int extend) {
            this.extend = extend;
            return this;
        }

        public Builder verticalBoost(float verticalBoost) {
            this.verticalBoost = verticalBoost;
            return this;
        }

        public Builder length(int length) {
            this.length = length;
            return this;
        }

        public Builder speed(float speed) {
            this.speed = speed;
            return this;
        }

        /**
         * Sets the distance at which a steered waypoint counts as reached, in blocks. Default {@value #DEFAULT_WAYPOINT_REACH}.
         * A smaller reach lets the head turn closer to the corner, instead of cutting it. The reach is raised to two ticks of
         * diagonal travel ({@code 2 * (speed / 20) * sqrt(3)}, about 0.2165 blocks at the default speed) if it is smaller than that,
         * so the head cannot skip a waypoint. Small reaches work best together with
         * {@link #legStiffness(float)}.
         */
        public Builder waypointReach(float reach) {
            this.waypointReach = reach;
            return this;
        }

        /**
         * Sets how strongly the head is held on the straight line between its current waypoints, per tick squared. Default
         * {@value #DEFAULT_LEG_STIFFNESS}, which is off. Try 0.1 to 0.3 to keep vertical legs vertical and to make corners
         * sharp, especially with a small {@link #waypointReach(float)}.
         */
        public Builder legStiffness(float stiffness) {
            this.legStiffness = stiffness;
            return this;
        }

        /**
         * Caps the body length in ticks, including merges. Default {@value #DEFAULT_MAX_BODY_TICKS}, which means no cap.
         * <p>
         * Without a cap, each merge makes the body longer, until it spans the whole route. With a cap, a stream that is
         * re-emitted every few ticks keeps a body of at most this many ticks, and it drains in about this many ticks after
         * its last emit. Set this equal to {@link #length(int)} for a fixed-length body.
         */
        public Builder maxBodyTicks(int ticks) {
            this.maxBodyTicks = ticks;
            return this;
        }

        /**
         * Gives the stream an identity, so that later emits can extend it instead of starting a new one.
         * <p>
         * An emit whose key matches a live stream extends that stream, for as long as it has not fully drained. That includes a
         * draining stream, whose back end is held again, so a short pause does not restart it. The emit does not start a new
         * head. A stream is found by its key alone: endpoints and colour do not have to match.
         * <p>
         * An extending emit updates these fields of the live stream: the colour (blended in over about half a second, see
         * {@link EssentiaStreamParticle}), the body cap ({@link #maxBodyTicks(int)}), and the body growth from {@code extend}.
         * Everything else is ignored: the route, the speed, the radius, the length, the steering and the twirls. A different
         * route needs a different key. Unkeyed emits behave as before.
         *
         * @param key the identity, or {@code null} for an unkeyed stream
         */
        public Builder key(String key) {
            this.key = key;
            return this;
        }

        /**
         * Rounds each corner of the route between two legs with a circular arc of this radius, tangent to both legs. Default
         * {@value #DEFAULT_CORNER_RADIUS}, which keeps the corners sharp. The arc is walked at cruise speed, so it keeps its
         * radius. It is clamped to half of the shorter adjacent leg, so neighbouring corners never overlap, and it is not applied
         * where a twirl leaves a corner. A corner into a twirl is rounded toward the helix start, which lies on the tangent
         * line from the corner. The launch is not rounded: the head starts along its launch direction.
         */
        public Builder cornerRadius(float radius) {
            this.cornerRadius = radius;
            return this;
        }

        /**
         * Pins the tail to the start of the route while the stream is fed, and lets it travel once feeding stops. Default
         * {@code false}, which keeps the earlier behaviour.
         * <p>
         * While emits with the key keep arriving (see {@link #key(String)}), the tail stays where the stream started, so the body
         * spans the travelled path from the start to the head, and it never grows beyond the path. Once feeding has stopped for a
         * few ticks, the tail moves along the path at the stream's speed, one tick of path per tick, so the drain takes about the
         * path's travel time. A tail that has begun moving stays where it is if feeding resumes, and then holds until feeding stops
         * again. While the tail is anchored, {@link #maxBodyTicks(int)} does not apply, because the path bounds the body.
         */
        public Builder anchorTail(boolean anchorTail) {
            this.anchorTail = anchorTail;
            return this;
        }

        public EssentiaStreamParticleOptions build() {
            Vec3 source = this.exit != null ? this.exit.anchor() : this.from;
            Vec3 destination = this.entry != null ? this.entry.anchor() : this.to;
            boolean straight = source.distanceTo(destination) < SHORT_ROUTE_DISTANCE;

            List<Vec3> waypoints = new ArrayList<>();
            Optional<Vec3> launch = Optional.ofNullable(this.launchDirection);
            // The exit clearance is the first waypoint, so twirls added after the start come one place later.
            int offset = 0;
            if (!straight && this.exit != null) {
                waypoints.add(this.exit.clearance());
                offset = 1;
                if (launch.isEmpty()) {
                    launch = Optional.of(this.exit.clearance().subtract(this.exit.anchor()));
                }
            }
            waypoints.addAll(this.via);
            if (!straight && this.entry != null) {
                waypoints.add(this.entry.clearance());
            }

            List<Twirl> twirlSegments = new ArrayList<>(this.twirls.size());
            for (PendingTwirl pending : this.twirls) {
                Twirl twirl = pending.twirl();
                twirlSegments.add(new Twirl(pending.viaCount() + offset, twirl.center(), twirl.radius(), twirl.turns(), twirl.startY(), twirl.endY()));
            }

            int streamSeed = this.seed != null ? this.seed : RandomSource.create().nextInt();
            return new EssentiaStreamParticleOptions(source, destination, this.color, streamSeed, this.radius, this.extend, this.verticalBoost, waypoints, launch, this.length, this.speed, this.waypointReach, this.legStiffness, this.maxBodyTicks, twirlSegments, Optional.ofNullable(this.key), this.cornerRadius, this.anchorTail);
        }

        // A twirl and the number of via points before it. The index is only known once build() knows about the exit.
        private record PendingTwirl(int viaCount, Twirl twirl) {
        }
    }
}
