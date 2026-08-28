package com.github.alexmodguy.alexscaves.fabric;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.config.ACClientConfig;
import com.github.alexmodguy.alexscaves.fabric.brewing.FabricBrewing;
import com.github.alexmodguy.alexscaves.fabric.chunk.FabricChunkLoadingService;
import com.github.alexmodguy.alexscaves.fabric.config.FabricConfigBuilder;
import com.github.alexmodguy.alexscaves.fabric.entity.FabricEntityAttributes;
import com.github.alexmodguy.alexscaves.fabric.event.FabricBiomeInjection;
import com.github.alexmodguy.alexscaves.fabric.event.FabricCommonEvents;
import com.github.alexmodguy.alexscaves.fabric.loot.FabricLootInjection;
import com.github.alexmodguy.alexscaves.fabric.network.FabricClientPayloadReceivers;
import com.github.alexmodguy.alexscaves.fabric.network.FabricPayloadRegistrar;
import com.github.alexmodguy.alexscaves.fabric.registration.FabricContentRegistration;
import com.github.alexmodguy.alexscaves.server.recipe.ACRecipeRegistry;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import com.github.alexmodguy.alexscaves.platform.Services;
import com.github.alexmodguy.alexscaves.server.CommonProxy;
import com.github.alexmodguy.alexscaves.server.block.blockentity.ACBlockEntityRegistry;
import com.github.alexmodguy.alexscaves.server.block.poi.ACPOIRegistry;
import com.github.alexmodguy.alexscaves.server.config.ACServerConfig;
import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.level.surface.ACSurfaceRules;
import com.github.alexmodguy.alexscaves.server.message.ACNetworkPayloads;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric entrypoint for Alex's Caves.
 *
 * <p>Phase-F bring-up. NeoForge wires all of this on its mod event bus; on Fabric AC's content lives in
 * {@code :common} behind the loader-agnostic {@code RegistrationProvider} (which registers eagerly on class-load),
 * so the initializer sets up the config + proxy and force-registers the content. Loader-specific wiring that
 * NeoForge does via mod-bus events (entity attributes, spawn placements, network payloads, worldgen/biome
 * injection, client renderers) is added in subsequent phases.
 */
public class AlexsCavesFabric implements ModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("alexscaves");

    @Override
    public void onInitialize() {
        LOGGER.info("Alex's Caves (Fabric) initialising on platform {} ({} environment)",
                Services.PLATFORM.getPlatformName(), Services.PLATFORM.getEnvironmentName());

        // Chunk loading: register AC's transient forced-chunk ticket type while the registries are still
        // writable (backs FabricChunkLoadingService for the nuke / beholder eye / occult gem / remote detonator).
        FabricChunkLoadingService.registerTicketType();

        // Config: file-backed TOML mirroring the NeoForge files (config/alexscaves-general.toml and
        // config/alexscaves-client.toml) — same keys, comments and ranges on both loaders. Values load from
        // disk on first read, so they are resolved before BiomeGenerationConfig.reloadConfig() below runs.
        AlexsCaves.COMMON_CONFIG = new ACServerConfig(new FabricConfigBuilder("alexscaves-general.toml"));
        AlexsCaves.CLIENT_CONFIG = new ACClientConfig(new FabricConfigBuilder("alexscaves-client.toml"));

        // Proxy: the common proxy covers server/worldgen and shared logic. A Fabric client proxy (renderers,
        // client-only hooks) is a later phase and may override this in the client entrypoint.
        AlexsCaves.PROXY = new CommonProxy();

        // Register all of AC's content (blocks, items, entities, worldgen registries, ...). Without this, tags that
        // reference AC blocks/items fail to load and world creation aborts during registry loading.
        FabricContentRegistration.registerAll();

        // Per-biome generation conditions, read from config/alexscaves_biome_generation/*.json. NeoForge does this
        // from ModConfigEvent.Loading; Fabric has no equivalent event. Without it BiomeGenerationConfig.BIOMES stays
        // empty, so MultiNoiseBiomeSourceMixin's placement loop never runs and no cave biome ever generates.
        BiomeGenerationConfig.reloadConfig();

        // NeoForge runs these from FMLCommonSetupEvent; on Fabric this is the equivalent window, and all of them
        // dereference registry entries that FabricContentRegistration.registerAll() above has already flushed.
        AlexsCaves.PROXY.initPathfinding();
        ACSurfaceRules.setup();
        ACItemRegistry.setup();
        ACBlockEntityRegistry.expandVanillaDefinitions();
        ACPOIRegistry.registerPoiStates();

        // Entity attributes + spawn placements (NeoForge does these on the mod bus via NeoForgeEntityEvents).
        FabricEntityAttributes.register();

        // Network payloads: register types + server receivers on BOTH sides (a dedicated server needs the C2S
        // receivers and the type registry). Fills FabricPayloadRegistrar's client-receiver list without touching
        // any client-only class.
        ACNetworkPayloads.register(new FabricPayloadRegistrar());

        // Game events (tick, damage, interaction, server start/stop, ...) mapped onto Fabric API.
        FabricCommonEvents.register();

        // Brewing recipes (NeoForge: RegisterBrewingRecipesEvent; Fabric: content-registries' builder event).
        FabricBrewing.register();

        // Chest/archaeology loot injection (NeoForge: global loot modifiers; Fabric: loot-api MODIFY_DROPS).
        FabricLootInjection.register();

        // JEI shows recipes on the client, but 26.2 no longer syncs full recipes; fabric-api's sync is opt-in
        // per serializer (NeoForge's equivalent is OnDatapackSyncEvent#sendRecipes in AlexsCavesNeoForge).
        // Registered on both sides, as the API requires, but only when JEI is actually installed — without it
        // nothing reads the synced recipes and the bandwidth would be wasted. Covers all three types the
        // nuclear furnace can be configured to use, plus crafting_shapeless so the JEI plugin can hide the
        // alex_meal easter-egg recipe by key.
        if (FabricLoader.getInstance().isModLoaded("jei")) {
            RecipeSynchronization.synchronizeRecipeSerializer(BlastingRecipe.SERIALIZER);
            RecipeSynchronization.synchronizeRecipeSerializer(SmeltingRecipe.SERIALIZER);
            RecipeSynchronization.synchronizeRecipeSerializer(ShapelessRecipe.SERIALIZER);
            RecipeSynchronization.synchronizeRecipeSerializer(ACRecipeRegistry.NUCLEAR_FURNACE.get());
        }

        // Overworld cave-biome injection (ported from NeoForge's biome-source mixins + ServerAboutToStart wiring).
        FabricBiomeInjection.init();

        // Worldgen-conflict warnings (NeoForge runs this in commonSetup): populates MOD_GENERATION_CONFLICTS
        // so the join handler in FabricCommonEvents can warn players about known-incompatible generation mods.
        AlexsCaves.readModIncompatibilities();

        // Client-only: drain the stashed clientbound receivers into ClientPlayNetworking. Guarded so a dedicated
        // server never classloads client networking. Runs AFTER ACNetworkPayloads.register above filled the list.
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            FabricClientPayloadReceivers.registerAll();
        }

        LOGGER.info("Alex's Caves (Fabric) content + subsystems registered.");
    }
}
