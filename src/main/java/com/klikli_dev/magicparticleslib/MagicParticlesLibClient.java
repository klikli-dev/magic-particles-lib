// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.magicparticleslib;

import com.klikli_dev.magicparticleslib.premade.entity.branchingrift.BranchingRiftRenderer;
import com.klikli_dev.magicparticleslib.example.command.SpawnElectricArcClientCommand;
import com.klikli_dev.magicparticleslib.example.command.SpawnGlowTrailProjectileClientCommand;
import com.klikli_dev.magicparticleslib.example.command.SpawnLightningClientCommand;
import com.klikli_dev.magicparticleslib.example.command.SpawnNitorClientCommand;
import com.klikli_dev.magicparticleslib.example.command.SpawnAuraNodeClientCommand;
import com.klikli_dev.magicparticleslib.example.command.SpawnEssentiaStreamClientCommand;
import com.klikli_dev.magicparticleslib.premade.particle.electricarc.ElectricArcParticleGroup;
import com.klikli_dev.magicparticleslib.premade.particle.electricarc.ElectricArcParticleProvider;
import com.klikli_dev.magicparticleslib.premade.particle.essentiastream.EssentiaStreamParticleGroup;
import com.klikli_dev.magicparticleslib.premade.particle.essentiastream.EssentiaStreamParticleProvider;
import com.klikli_dev.magicparticleslib.premade.entity.rift.RiftRenderer;
import com.klikli_dev.magicparticleslib.premade.particle.auranode.AuraNodeParticleGroup;
import com.klikli_dev.magicparticleslib.premade.particle.auranode.AuraNodeParticleProvider;
import com.klikli_dev.magicparticleslib.premade.particle.bubble.BubbleParticleProvider;
import com.klikli_dev.magicparticleslib.premade.projectile.glowtrail.GlowTrailProjectileRenderer;
import com.klikli_dev.magicparticleslib.premade.particle.lightning.LightningParticleGroup;
import com.klikli_dev.magicparticleslib.premade.particle.lightning.LightningParticleProvider;
import com.klikli_dev.magicparticleslib.premade.particle.nitor.NitorParticleGroup;
import com.klikli_dev.magicparticleslib.premade.particle.nitor.NitorParticleProvider;
import com.klikli_dev.magicparticleslib.registry.EntityTypeRegistry;
import com.klikli_dev.magicparticleslib.registry.RenderTypeRegistry;
import com.klikli_dev.magicparticleslib.premade.particle.glow.GlowParticleProvider;
import com.klikli_dev.magicparticleslib.registry.ParticleTypeRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.registries.DeferredClientRegister;

@Mod(value = MagicParticlesLib.MODID, dist = Dist.CLIENT)
public class MagicParticlesLibClient {
    private static final DeferredClientRegister.EntityRenderers ENTITY_RENDERERS = new DeferredClientRegister.EntityRenderers(MagicParticlesLib.MODID);
    private static final DeferredClientRegister.ParticleProviders PARTICLE_PROVIDERS = new DeferredClientRegister.ParticleProviders(MagicParticlesLib.MODID);

    static {
        ENTITY_RENDERERS.registerRenderer(EntityTypeRegistry.GLOW_TRAIL_PROJECTILE, GlowTrailProjectileRenderer::new);
        ENTITY_RENDERERS.registerRenderer(EntityTypeRegistry.RIFT, RiftRenderer::new);
        ENTITY_RENDERERS.registerRenderer(EntityTypeRegistry.BRANCHING_RIFT, BranchingRiftRenderer::new);

        PARTICLE_PROVIDERS.registerSpriteRegistration(ParticleTypeRegistry.GLOW, () -> GlowParticleProvider::new);
        PARTICLE_PROVIDERS.registerProvider(ParticleTypeRegistry.ELECTRIC_ARC, ElectricArcParticleProvider::new);
        PARTICLE_PROVIDERS.registerProvider(ParticleTypeRegistry.LIGHTNING, LightningParticleProvider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ParticleTypeRegistry.NITOR, () -> NitorParticleProvider::new);
        PARTICLE_PROVIDERS.registerProvider(ParticleTypeRegistry.AURA_NODE, AuraNodeParticleProvider::new);
        PARTICLE_PROVIDERS.registerProvider(ParticleTypeRegistry.ESSENTIA_STREAM, EssentiaStreamParticleProvider::new);
        PARTICLE_PROVIDERS.registerSpriteRegistration(ParticleTypeRegistry.BUBBLE, () -> BubbleParticleProvider::new);
    }

    public MagicParticlesLibClient(IEventBus modEventBus, ModContainer container) {
        ENTITY_RENDERERS.register(modEventBus);
        PARTICLE_PROVIDERS.register(modEventBus);
        modEventBus.addListener(MagicParticlesLibClient::registerRenderPipelines);
        modEventBus.addListener(MagicParticlesLibClient::registerParticleGroups);
        NeoForge.EVENT_BUS.addListener(MagicParticlesLibClient::registerClientCommands);
        NeoForge.EVENT_BUS.addListener(MagicParticlesLibClient::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(MagicParticlesLibClient::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(SpawnElectricArcClientCommand::onClientTick);
        NeoForge.EVENT_BUS.addListener(SpawnLightningClientCommand::onClientTick);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static void registerRenderPipelines(RegisterRenderPipelinesEvent event) {
        RenderTypeRegistry.register(event);
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        // The event is posted for server levels too, e.g. in singleplayer, so only client levels matter here.
        if (event.getLevel().isClientSide()) {
            EssentiaStreamParticleProvider.clearLiveStreams();
        }
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        EssentiaStreamParticleProvider.clearLiveStreams();
    }

    private static void registerClientCommands(RegisterClientCommandsEvent event) {
        SpawnElectricArcClientCommand.register(event.getDispatcher());
        SpawnLightningClientCommand.register(event.getDispatcher());
        SpawnGlowTrailProjectileClientCommand.register(event.getDispatcher());
        SpawnNitorClientCommand.register(event.getDispatcher());
        SpawnAuraNodeClientCommand.register(event.getDispatcher());
        SpawnEssentiaStreamClientCommand.register(event.getDispatcher());
    }

    private static void registerParticleGroups(RegisterParticleGroupsEvent event) {
        event.register(RenderTypeRegistry.ELECTRIC_ARC_GROUP, ElectricArcParticleGroup::new);
        event.register(RenderTypeRegistry.LIGHTNING_GROUP, LightningParticleGroup::new);
        event.register(RenderTypeRegistry.NITOR_GROUP, NitorParticleGroup::new);
        event.register(RenderTypeRegistry.AURA_NODE_GROUP, AuraNodeParticleGroup::new);
        event.register(RenderTypeRegistry.ESSENTIA_STREAM_GROUP, EssentiaStreamParticleGroup::new);
    }
}
