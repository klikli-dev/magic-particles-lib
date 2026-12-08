// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib.premade.particle.glow;

import com.klikli_dev.magicparticleslib.MagicParticlesLib;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public class GlowParticle extends SingleQuadParticle {
    private static final SingleQuadParticle.Layer TRANSLUCENT_NO_DEPTH = new SingleQuadParticle.Layer(
            true, TextureAtlas.LOCATION_PARTICLES, GlowParticle::noDepthPipeline);

    private final SpriteSet sprites;
    private final float initialScale;
    private final float initialAlpha;
    private final boolean disableDepthTest;
    private final boolean shrinkWithAge;

    protected GlowParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            double xSpeed,
            double ySpeed,
            double zSpeed,
            GlowParticleOptions options,
            SpriteSet sprites
    ) {
        super(level, x, y, z, 0.0, 0.0, 0.0, sprites.first());
        this.hasPhysics = false;
        this.sprites = sprites;
        this.disableDepthTest = options.disableDepthTest();
        this.shrinkWithAge = options.shrinkWithAge();
        this.initialScale = options.size();
        this.initialAlpha = options.alpha();
        this.lifetime = Math.max(1, options.age());
        this.quadSize = this.initialScale;
        this.alpha = this.initialAlpha;
        this.xd = xSpeed * 2.0F;
        this.yd = ySpeed * 2.0F;
        this.zd = zSpeed * 2.0F;
        this.setColor(options.red(), options.green(), options.blue());
        this.setSpriteFromAge(sprites);
    }

    public static RenderPipeline noDepthPipeline(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(
                stage,
                MagicParticlesLib.MODID + ":particle_translucent_no_depth",
                oitStage -> {
                    RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                            .withBindGroupLayout(BindGroupLayouts.FOG)
                            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                            .withVertexShader("core/particle")
                            .withFragmentShader("core/particle")
                            .withVertexBinding(0, DefaultVertexFormat.PARTICLE)
                            .withPrimitiveTopology(PrimitiveTopology.QUADS);

                    if (oitStage != null) {
                        switch (oitStage) {
                            case DEPTH_BOUNDS -> builder.withSnippet(RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET);
                            case TRANSMITTANCE -> builder.withSnippet(RenderPipelines.OIT_TRANSMITTANCE_SNIPPET);
                            case ACCUMULATE -> builder.withSnippet(RenderPipelines.OIT_ACCUMULATE_SNIPPET)
                                    .withBindGroupLayout(BindGroupLayouts.SAMPLER2);
                        }
                    } else {
                        builder.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
                    }

                    // Keep depth testing disabled across both non-OIT and OIT permutations.
                    builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
                    String prefix = oitStage != null ? "oit_" + oitStage.name().toLowerCase(Locale.ROOT) + "_" : "";
                    return builder.withLocation(Identifier.fromNamespaceAndPath(
                            MagicParticlesLib.MODID, "pipeline/" + prefix + "particle_translucent_no_depth"))
                            .build();
                }
        );
    }

    @Override
    public SingleQuadParticle.@NonNull Layer getLayer() {
        return this.disableDepthTest ? TRANSLUCENT_NO_DEPTH : SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.random.nextInt(6) == 0) {
            this.age++;
        }

        float lifeCoeff = (float) this.age / (float) this.lifetime;
        this.quadSize = this.shrinkWithAge ? this.initialScale * (1.0F - lifeCoeff) : this.initialScale;
        this.alpha = this.initialAlpha * (1.0F - lifeCoeff);
        this.oRoll = this.roll;
        this.roll += 1.0F;
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public boolean isAlive() {
        return this.age < this.lifetime;
    }
}
