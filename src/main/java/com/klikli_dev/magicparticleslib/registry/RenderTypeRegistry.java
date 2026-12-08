// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib.registry;

import com.klikli_dev.magicparticleslib.MagicParticlesLib;
import com.klikli_dev.magicparticleslib.premade.particle.glow.GlowParticle;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.function.Function;

public final class RenderTypeRegistry {
    public static final ParticleRenderType ELECTRIC_ARC_GROUP = new ParticleRenderType(MagicParticlesLib.MODID + ":electric_arc", "electric_arc");
    public static final ParticleRenderType LIGHTNING_GROUP = new ParticleRenderType(MagicParticlesLib.MODID + ":lightning", "lightning");
    public static final ParticleRenderType NITOR_GROUP = new ParticleRenderType(MagicParticlesLib.MODID + ":nitor", "nitor");
    public static final ParticleRenderType AURA_NODE_GROUP = new ParticleRenderType(MagicParticlesLib.MODID + ":aura_node", "aura_node");
    public static final ParticleRenderType ESSENTIA_STREAM_GROUP = new ParticleRenderType(MagicParticlesLib.MODID + ":essentia_stream", "essentia_stream");
    private static final Identifier RIFT_SHADER_ID = Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "core/rift");
    private static final Identifier ELECTRIC_ARC_SHADER_ID = Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "core/electric_arc");
    private static final Identifier ESSENTIA_STREAM_SHADER_ID = Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "core/essentia_stream");
    private static final Identifier PORTAL_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/end_portal/end_portal.png");
    private static final Identifier ELECTRIC_ARC_TEXTURE = Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "textures/effect/electric_arc.png");
    private static final Identifier ESSENTIA_STREAM_TEXTURE = Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "textures/effect/essentia_stream.png");
    private static final Identifier LIGHTNING_TEXTURE = Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "textures/effect/lightning_core.png");
    private static final BlendFunction ALPHA_WEIGHTED_ADDITIVE = new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE);
    private static final RenderPipeline.Snippet MATRICES_FOG_SNIPPET = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .buildSnippet();

    private static final RenderPipeline RIFT_HALO_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/rift_halo"))
            .withVertexShader(RIFT_SHADER_ID)
            .withFragmentShader(RIFT_SHADER_ID)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline RIFT_PORTAL_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/rift"))
            .withVertexShader(RIFT_SHADER_ID)
            .withFragmentShader(RIFT_SHADER_ID)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
            .build();

    private static final RenderPipeline ELECTRIC_ARC_HALO_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/electric_arc_halo"))
            .withVertexShader(ELECTRIC_ARC_SHADER_ID)
            .withFragmentShader(ELECTRIC_ARC_SHADER_ID)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(ALPHA_WEIGHTED_ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline ELECTRIC_ARC_CORE_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/electric_arc_core"))
            .withVertexShader(ELECTRIC_ARC_SHADER_ID)
            .withFragmentShader(ELECTRIC_ARC_SHADER_ID)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(ALPHA_WEIGHTED_ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline LIGHTNING_HALO_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/lightning_halo"))
            .withVertexShader(ELECTRIC_ARC_SHADER_ID)
            .withFragmentShader(ELECTRIC_ARC_SHADER_ID)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(ALPHA_WEIGHTED_ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline LIGHTNING_CORE_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/lightning_core"))
            .withVertexShader(ELECTRIC_ARC_SHADER_ID)
            .withFragmentShader(ELECTRIC_ARC_SHADER_ID)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(ALPHA_WEIGHTED_ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline NITOR_FLAME_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/nitor_flame"))
            .withVertexShader(Identifier.withDefaultNamespace("core/particle"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/particle"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.PARTICLE)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(ALPHA_WEIGHTED_ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
            .build();

    private static final RenderPipeline NITOR_CORE_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/nitor_core"))
            .withVertexShader(Identifier.withDefaultNamespace("core/particle"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/particle"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.PARTICLE)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
            .build();

    private static final RenderPipeline AURA_NODE_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/aura_node"))
            .withVertexShader(Identifier.withDefaultNamespace("core/particle"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/particle"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.PARTICLE)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(ALPHA_WEIGHTED_ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
            .build();

    private static final RenderPipeline AURA_NODE_NORMAL_BLEND_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/aura_node_normal_blend"))
            .withVertexShader(Identifier.withDefaultNamespace("core/particle"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/particle"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.PARTICLE)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
            .build();

    // Liquid, not light: plain alpha blending, no depth writes so overlapping streams don't cut holes in each other,
    // and no culling so the inside of the tube shows through the translucent texture.
    private static final RenderPipeline ESSENTIA_STREAM_PIPELINE = RenderPipeline.builder(MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MagicParticlesLib.MODID, "pipeline/essentia_stream"))
            .withVertexShader(ESSENTIA_STREAM_SHADER_ID)
            .withFragmentShader(ESSENTIA_STREAM_SHADER_ID)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    private static final Function<Identifier, RenderType> RIFT_HALO = Util.memoize(RenderTypeRegistry::createRiftHalo);
    private static final Function<Identifier, RenderType> RIFT_PORTAL = Util.memoize(RenderTypeRegistry::createRiftPortal);
    private static final Function<Identifier, RenderType> ELECTRIC_ARC_HALO = Util.memoize(RenderTypeRegistry::createElectricArcHalo);
    private static final Function<Identifier, RenderType> ELECTRIC_ARC_CORE = Util.memoize(RenderTypeRegistry::createElectricArcCore);
    private static final Function<Identifier, RenderType> LIGHTNING_HALO = Util.memoize(RenderTypeRegistry::createLightningHalo);
    private static final Function<Identifier, RenderType> LIGHTNING_CORE = Util.memoize(RenderTypeRegistry::createLightningCore);
    private static final Function<Identifier, RenderType> NITOR_FLAME = Util.memoize(RenderTypeRegistry::createNitorFlame);
    private static final Function<Identifier, RenderType> NITOR_CORE = Util.memoize(RenderTypeRegistry::createNitorCore);
    private static final Function<Identifier, RenderType> AURA_NODE = Util.memoize(RenderTypeRegistry::createAuraNode);
    private static final Function<Identifier, RenderType> AURA_NODE_NORMAL_BLEND = Util.memoize(RenderTypeRegistry::createAuraNodeNormalBlend);
    private static final Function<Identifier, RenderType> ESSENTIA_STREAM = Util.memoize(RenderTypeRegistry::createEssentiaStream);

    private RenderTypeRegistry() {
    }

    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(RIFT_HALO_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(RIFT_PORTAL_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ELECTRIC_ARC_HALO_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ELECTRIC_ARC_CORE_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(LIGHTNING_HALO_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(LIGHTNING_CORE_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(NITOR_FLAME_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(NITOR_CORE_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(AURA_NODE_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(AURA_NODE_NORMAL_BLEND_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ESSENTIA_STREAM_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
        event.registerDynamicPipelines((registrar, context) -> registrar.registerOit(GlowParticle::noDepthPipeline));
    }

    public static RenderType riftHalo() {
        return RIFT_HALO.apply(PORTAL_TEXTURE);
    }

    public static RenderType riftPortal() {
        return RIFT_PORTAL.apply(PORTAL_TEXTURE);
    }

    public static RenderType electricArcHalo() {
        return ELECTRIC_ARC_HALO.apply(ELECTRIC_ARC_TEXTURE);
    }

    public static RenderType electricArcCore() {
        return ELECTRIC_ARC_CORE.apply(ELECTRIC_ARC_TEXTURE);
    }

    public static RenderType lightningHalo() {
        return LIGHTNING_HALO.apply(LIGHTNING_TEXTURE);
    }

    public static RenderType lightningCore() {
        return LIGHTNING_CORE.apply(LIGHTNING_TEXTURE);
    }

    public static RenderType nitorFlame() {
        return NITOR_FLAME.apply(particleAtlasLocation());
    }

    public static RenderType nitorCore() {
        return NITOR_CORE.apply(particleAtlasLocation());
    }

    private static Identifier particleAtlasLocation() {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).location();
    }

    public static RenderType auraNode() {
        return AURA_NODE.apply(particleAtlasLocation());
    }

    public static RenderType auraNodeNormalBlend() {
        return AURA_NODE_NORMAL_BLEND.apply(particleAtlasLocation());
    }

    public static RenderType essentiaStream() {
        return ESSENTIA_STREAM.apply(ESSENTIA_STREAM_TEXTURE);
    }

    private static RenderType createRiftHalo(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(RIFT_HALO_PIPELINE)
                .withTexture("Sampler0", texture)
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_rift_halo", state);
    }

    private static RenderType createRiftPortal(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(RIFT_PORTAL_PIPELINE)
                .withTexture("Sampler0", texture)
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_rift", state);
    }

    private static RenderType createElectricArcHalo(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(ELECTRIC_ARC_HALO_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_electric_arc_halo", state);
    }

    private static RenderType createElectricArcCore(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(ELECTRIC_ARC_CORE_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_electric_arc_core", state);
    }

    private static RenderType createLightningHalo(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(LIGHTNING_HALO_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_lightning_halo", state);
    }

    private static RenderType createLightningCore(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(LIGHTNING_CORE_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_lightning_core", state);
    }

    private static RenderType createNitorFlame(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(NITOR_FLAME_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_nitor_flame", state);
    }

    private static RenderType createNitorCore(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(NITOR_CORE_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_nitor_core", state);
    }

    private static RenderType createAuraNode(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(AURA_NODE_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_aura_node", state);
    }

    private static RenderType createAuraNodeNormalBlend(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(AURA_NODE_NORMAL_BLEND_PIPELINE)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_aura_node_normal_blend", state);
    }

    private static RenderType createEssentiaStream(Identifier texture) {
        RenderSetup state = RenderSetup.nonOitBuilder(ESSENTIA_STREAM_PIPELINE)
                .withTexture("Sampler0", texture)
                .createRenderSetup();
        return RenderType.create(MagicParticlesLib.MODID + "_essentia_stream", state);
    }
}
