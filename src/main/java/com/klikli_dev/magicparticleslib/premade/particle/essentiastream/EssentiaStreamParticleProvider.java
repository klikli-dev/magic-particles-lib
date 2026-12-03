// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib.premade.particle.essentiastream;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

public class EssentiaStreamParticleProvider implements ParticleProvider<EssentiaStreamParticleOptions> {
    // Live streams, keyed by their floored endpoints and colour. Repeated spawns that match a live stream extend it.
    private static final Map<MergeKey, EssentiaStreamParticle> LIVE_STREAMS = new HashMap<>();
    // Live streams with a caller key. An emit with the same key extends the stream, whatever its endpoints and colour.
    private static final Map<String, EssentiaStreamParticle> KEYED_STREAMS = new HashMap<>();
    // The level the map belongs to. It is held weakly, and the map is cleared when a different level is used.
    private static WeakReference<ClientLevel> mergeLevel = new WeakReference<>(null);

    @Override
    public @Nullable Particle createParticle(EssentiaStreamParticleOptions options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
        resetIfLevelChanged(level);
        LIVE_STREAMS.values().removeIf(stream -> !stream.isAlive());
        KEYED_STREAMS.values().removeIf(stream -> !stream.isAlive());

        if (options.key().isPresent()) {
            String key = options.key().get();
            EssentiaStreamParticle keyed = KEYED_STREAMS.get(key);
            if (keyed != null && keyed.isAlive()) {
                // Returning null tells the particle engine that nothing new was added. The stream also takes a draining stream back.
                keyed.extend(options);
                return null;
            }

            EssentiaStreamParticle stream = new EssentiaStreamParticle(level, options);
            KEYED_STREAMS.put(key, stream);
            return stream;
        }

        MergeKey key = MergeKey.of(options);
        EssentiaStreamParticle existing = LIVE_STREAMS.get(key);
        if (existing != null && existing.canAbsorb()) {
            // Returning null tells the particle engine that nothing new was added.
            existing.absorb(options.extend());
            return null;
        }

        EssentiaStreamParticle stream = new EssentiaStreamParticle(level, options);
        LIVE_STREAMS.put(key, stream);
        return stream;
    }

    /**
     * Forgets all live streams so the next spawn creates a new one instead of merging into a stream from a previous level.
     * The particles themselves are removed by the particle engine when the level changes.
     */
    public static void clearLiveStreams() {
        LIVE_STREAMS.clear();
        KEYED_STREAMS.clear();
    }

    private static void resetIfLevelChanged(ClientLevel level) {
        if (mergeLevel.get() != level) {
            LIVE_STREAMS.clear();
            KEYED_STREAMS.clear();
            mergeLevel = new WeakReference<>(level);
        }
    }

    private record MergeKey(BlockPos from, BlockPos to, int color) {
        static MergeKey of(EssentiaStreamParticleOptions options) {
            return new MergeKey(
                    BlockPos.containing(options.from().x, options.from().y, options.from().z),
                    BlockPos.containing(options.to().x, options.to().y, options.to().z),
                    options.color()
            );
        }
    }
}
