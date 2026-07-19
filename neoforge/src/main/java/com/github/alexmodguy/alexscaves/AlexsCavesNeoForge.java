package com.github.alexmodguy.alexscaves;

import com.github.alexmodguy.alexscaves.client.NeoForgeClientProxy;
import com.github.alexmodguy.alexscaves.client.config.ACClientConfig;
import com.github.alexmodguy.alexscaves.client.model.layered.ACModelLayers;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.neoforge.config.NeoForgeConfigBuilder;
import com.github.alexmodguy.alexscaves.server.CommonProxy;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.blockentity.ACBlockEntityRegistry;
import com.github.alexmodguy.alexscaves.server.block.poi.ACPOIRegistry;
import com.github.alexmodguy.alexscaves.server.config.ACServerConfig;
import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityDataRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACFrogRegistry;
import com.github.alexmodguy.alexscaves.neoforge.attachment.ACAttachmentRegistry;
import com.github.alexmodguy.alexscaves.server.event.CommonEvents;
import com.github.alexmodguy.alexscaves.server.inventory.ACMenuRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.level.carver.ACCarverRegistry;
import com.github.alexmodguy.alexscaves.server.level.feature.ACFeatureRegistry;
import com.github.alexmodguy.alexscaves.server.level.structure.ACStructureRegistry;
import com.github.alexmodguy.alexscaves.server.level.structure.piece.ACStructurePieceRegistry;
import com.github.alexmodguy.alexscaves.server.level.structure.processor.ACStructureProcessorRegistry;
import com.github.alexmodguy.alexscaves.server.level.surface.ACSurfaceRuleConditionRegistry;
import com.github.alexmodguy.alexscaves.server.level.surface.ACSurfaceRules;
import com.github.alexmodguy.alexscaves.server.misc.*;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.recipe.ACRecipeRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.io.BufferedReader;
import java.io.IOException;

/**
 * NeoForge entrypoint. Populates the loader-agnostic {@link AlexsCaves} statics (proxy, config) and performs all
 * NeoForge-specific wiring: config-spec registration, mod-bus event listeners, deferred-registry flushing, network
 * payloads, ticket controllers and layer definitions. Shared constants/helpers live on {@link AlexsCaves}.
 */
@Mod(AlexsCaves.MODID)
public class AlexsCavesNeoForge {

    private static final ModConfigSpec COMMON_CONFIG_SPEC;
    private static final ModConfigSpec CLIENT_CONFIG_SPEC;
    private IEventBus modEventBus;

    static {
        final ModConfigSpec.Builder serverBuilder = new ModConfigSpec.Builder();
        AlexsCaves.COMMON_CONFIG = new ACServerConfig(new NeoForgeConfigBuilder(serverBuilder));
        COMMON_CONFIG_SPEC = serverBuilder.build();
        final ModConfigSpec.Builder clientBuilder = new ModConfigSpec.Builder();
        AlexsCaves.CLIENT_CONFIG = new ACClientConfig(new NeoForgeConfigBuilder(clientBuilder));
        CLIENT_CONFIG_SPEC = clientBuilder.build();
        AlexsCaves.PROXY = FMLEnvironment.getDist().isClient() ? new NeoForgeClientProxy() : new CommonProxy();
    }

    public AlexsCavesNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        AlexsCaves.LOGGER.info("Alex's Caves booting on platform {} ({} environment)",
                com.github.alexmodguy.alexscaves.platform.Services.PLATFORM.getPlatformName(),
                com.github.alexmodguy.alexscaves.platform.Services.PLATFORM.getEnvironmentName());
        modContainer.registerConfig(ModConfig.Type.COMMON, COMMON_CONFIG_SPEC, "alexscaves-general.toml");
        modContainer.registerConfig(ModConfig.Type.CLIENT, CLIENT_CONFIG_SPEC, "alexscaves-client.toml");
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::loadComplete);
        modEventBus.addListener(this::loadConfig);
        modEventBus.addListener(this::reloadConfig);
        modEventBus.addListener(this::registerLayerDefinitions);
        modEventBus.addListener(this::registerPayloads);
        modEventBus.addListener(this::registerTicketControllers);
        modEventBus.addListener(com.github.alexmodguy.alexscaves.neoforge.event.NeoForgeEntityEvents::onAttributes);
        modEventBus.addListener(com.github.alexmodguy.alexscaves.neoforge.event.NeoForgeEntityEvents::onSpawnPlacements);
        NeoForge.EVENT_BUS.register(new CommonEvents());
        NeoForge.EVENT_BUS.register(new com.github.alexmodguy.alexscaves.neoforge.event.NeoForgeStrippableEvents());
        NeoForge.EVENT_BUS.addListener(com.github.alexmodguy.alexscaves.neoforge.brewing.NeoForgeBrewing::registerBrewingRecipes);
        ACEntityDataRegistry.init(); // populates the entity-data-serializer DeferredRegister via the platform service
        com.github.alexmodguy.alexscaves.neoforge.entity.NeoForgeEntityDataSerializerService.register(modEventBus);
        ACAttachmentRegistry.DEF_REG.register(modEventBus);
        com.github.alexmodguy.alexscaves.neoforge.fluid.NeoForgeFluids.register(modEventBus);
        com.github.alexmodguy.alexscaves.neoforge.loot.NeoForgeLootModifiers.register(modEventBus);
        // All vanilla-registry-backed registries were converted to the loader-agnostic RegistrationProvider.
        // NeoForgeRegistration registers their DeferredRegisters to the mod bus; passing each provider here forces
        // its registry class to initialise before we flush.
        com.github.alexmodguy.alexscaves.neoforge.registration.NeoForgeRegistration.finishRegistration(
                modEventBus,
                ACBlockRegistry.DEF_REG, ACBlockEntityRegistry.DEF_REG, ACItemRegistry.DEF_REG,
                ACParticleRegistry.DEF_REG, ACEntityRegistry.DEF_REG, ACPOIRegistry.DEF_REG,
                ACFeatureRegistry.DEF_REG, ACSurfaceRuleConditionRegistry.DEF_REG, ACCarverRegistry.DEF_REG,
                ACSoundRegistry.DEF_REG, ACStructureRegistry.DEF_REG, ACStructurePieceRegistry.DEF_REG,
                ACStructureProcessorRegistry.DEF_REG, ACEffectRegistry.DEF_REG, ACEffectRegistry.POTION_DEF_REG,
                ACMenuRegistry.DEF_REG, ACRecipeRegistry.DEF_REG, ACRecipeRegistry.TYPE_DEF_REG,
                ACAdvancementTriggerRegistry.DEF_REG, ACFrogRegistry.DEF_REG, ACCreativeTabRegistry.DEF_REG,
                ACDataComponentRegistry.DEF_REG, ACLootTableRegistry.LOOT_FUNCTION_DEF_REG);
        ACDataComponentRegistry.init();
        ACPotPatternRegistry.init();
        this.modEventBus = modEventBus;
        AlexsCaves.PROXY.commonInit(modEventBus);
        ACBiomeRegistry.init();
    }

    private void loadConfig(final ModConfigEvent.Loading event) {
        BiomeGenerationConfig.reloadConfig();
    }

    private void reloadConfig(final ModConfigEvent.Reloading event) {
        BiomeGenerationConfig.reloadConfig();
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(AlexsCaves.MODID).versioned(AlexsCaves.VERSION).optional();
        com.github.alexmodguy.alexscaves.server.message.ACNetworkPayloads.register(
                new com.github.alexmodguy.alexscaves.neoforge.network.NeoForgePayloadRegistrar(registrar));
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        AlexsCaves.PROXY.initPathfinding();
        event.enqueueWork(() -> {
            ACSurfaceRules.setup();
            ACPlayerCapes.setup();
            ACEffectRegistry.setup();
            ACBlockRegistry.setup();
            ACItemRegistry.setup();
            ACBlockEntityRegistry.expandVanillaDefinitions();
        });
        readModIncompatibilities();
    }

    private void registerTicketControllers(RegisterTicketControllersEvent event) {
        com.github.alexmodguy.alexscaves.neoforge.chunk.NeoForgeChunkLoadingService.registerAll(event,
                AlexsCaves.TICKET_CONTROLLER,
                com.github.alexmodguy.alexscaves.server.entity.item.NuclearExplosionEntity.TICKET_CONTROLLER,
                com.github.alexmodguy.alexscaves.server.entity.item.BeholderEyeEntity.TICKET_CONTROLLER,
                com.github.alexmodguy.alexscaves.server.item.OccultGemItem.TICKET_CONTROLLER,
                com.github.alexmodguy.alexscaves.server.item.RemoteDetonatorItem.TICKET_CONTROLLER);
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> AlexsCaves.PROXY.clientInit(this.modEventBus));
    }

    private void loadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(com.github.alexmodguy.alexscaves.neoforge.fluid.NeoForgeFluids::postInit);
        event.enqueueWork(ACLoadedMods::afterAllModsLoaded);
    }

    private void registerLayerDefinitions(final EntityRenderersEvent.RegisterLayerDefinitions event) {
        ACModelLayers.registerAll(event::registerLayerDefinition);
    }

    private void readModIncompatibilities() {
        BufferedReader urlContents = WebHelper.getURLContents(
                "https://raw.githubusercontent.com/AlexModGuy/AlexsCaves/main/src/main/resources/assets/alexscaves/warning/mod_generation_conflicts.txt",
                "assets/alexscaves/warning/mod_generation_conflicts.txt");
        if (urlContents != null) {
            try {
                String line;
                while ((line = urlContents.readLine()) != null) {
                    AlexsCaves.MOD_GENERATION_CONFLICTS.add(line);
                }
            } catch (IOException e) {
                AlexsCaves.LOGGER.warn("Failed to load mod conflicts");
            }
        } else {
            AlexsCaves.LOGGER.warn("Failed to load mod conflicts");
        }
    }
}
