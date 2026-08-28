package com.github.alexmodguy.alexscaves.fabric.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.event.ACClientTickHandler;
import com.github.alexmodguy.alexscaves.client.gui.NuclearFurnaceScreen;
import com.github.alexmodguy.alexscaves.client.gui.SpelunkeryTableScreen;
import com.github.alexmodguy.alexscaves.client.model.layered.ACModelLayers;
import com.github.alexmodguy.alexscaves.client.render.ACFluidModels;
import com.github.alexmodguy.alexscaves.client.render.block.ACBlockTintSources;
import com.github.alexmodguy.alexscaves.client.render.item.ACItemTintSources;
import com.github.alexmodguy.alexscaves.client.render.item.tooltip.ClientSackOfSatingTooltip;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.item.tooltip.SackOfSatingTooltip;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import com.github.alexmodguy.alexscaves.server.inventory.ACMenuRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACKeybindRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric client entrypoint. NeoForge does the equivalent registration on its mod event bus via
 * {@code NeoForgeClientProxy}; here we run it against the Fabric client rendering APIs.
 *
 * <p>Wired here: entity + block-entity renderers, model layers, particle providers/groups
 * ({@link FabricParticles}), menu screens, the special-ability key mapping, the HUD overlays
 * ({@link ACFabricHud}), and the client tick that samples
 * biome fog. The {@code istack} special item renderer is handled by a client mixin
 * ({@code SpecialModelRenderersMixin}); the fog, FOV, camera, nuke flash, contextual info bar and boss bars have no
 * Fabric event equivalent and are driven by client mixins over the same shared {@code :common} logic. The four
 * dynamic item tints and the frosting block tint are registered below from the shared
 * {@link ACItemTintSources} / {@link ACBlockTintSources}, and the sack-of-sating tooltip factory below (which is
 * not optional: an unregistered {@code TooltipComponent} is a crash, not a fallback). Custom armour models need
 * nothing here -- {@code HumanoidArmorLayerMixin} in {@code :common} draws every AC set on both loaders.
 */
public class AlexsCavesFabricClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("alexscaves");

    @Override
    public void onInitializeClient() {
        // On the client the proxy becomes the client proxy (the common ClientProxy is concrete and holds all the
        // loader-agnostic client state + logic). The main initializer set a plain CommonProxy; override it here.
        AlexsCaves.PROXY = new ClientProxy();

        // AC's hologram draws into its own render target (see ACHologramTarget). Vanilla has no stencil path at
        // all -- no RenderTarget.useStencil, no 6-arg TextureTarget -- so main is always D32_FLOAT here and a
        // plain depth target matches it. NeoForge needs the stencil-aware ctor instead, hence the factory.
        com.github.alexmodguy.alexscaves.client.render.ACHologramTarget.TargetFactory targetFactory =
                (name, width, height) -> new com.mojang.blaze3d.pipeline.TextureTarget(name, width, height, true,
                        com.mojang.blaze3d.GpuFormat.RGBA8_UNORM);
        com.github.alexmodguy.alexscaves.client.render.ACHologramTarget.setFactory(targetFactory);
        com.github.alexmodguy.alexscaves.client.render.ACPostTarget.setFactory(targetFactory);
        // Size/clear the target and take main's depth after the opaque pass, before the translucent pass the
        // hologram's render types draw in. NeoForge uses RenderLevelStageEvent.AfterOpaqueFeatures.
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.AFTER_SOLID_FEATURES.register(
                context -> {
                    com.github.alexmodguy.alexscaves.client.render.ACHologramTarget.beginFrame();
                    com.github.alexmodguy.alexscaves.client.render.ACPostTarget.beginFrameAll();
                });
        // The composite back into main needs no registration here: NeoForge uses
        // RenderLevelStageEvent.AfterLevel, which fires after the level's frame graph has executed, and Fabric
        // has no post-frame-graph event (LevelRenderEvents.END_MAIN fires inside the main pass, before the
        // Fabulous transparency chain flattens into main, which put holograms under translucent terrain there).
        // LevelRendererCompositeMixin injects at TAIL of LevelRenderer#render instead — the same moment
        // NeoForge's event fires at.

        // Custom RenderPipelines onto ShaderManager's precompile list (NeoForge: RegisterRenderPipelinesEvent;
        // Fabric has no API, so the private RenderPipelines.register is access-widened). Client entrypoints run
        // in the Minecraft constructor, before the initial resource reload compiles the static pipeline list.
        com.github.alexmodguy.alexscaves.client.render.ACInternalShaders.getPipelines()
                .forEach(net.minecraft.client.renderer.RenderPipelines::register);

        // AC's four dynamic item tints, same codecs and ids as NeoForge registers on
        // RegisterColorHandlersEvent.ItemTintSources. Fabric has no such event and ItemTintSources keeps its
        // LateBoundIdMapper private, so the field is access-widened and we put onto it directly. It must happen
        // before item models are parsed -- an unknown tint type is a model parse error, not a fallback -- and
        // this entrypoint runs in the Minecraft constructor, well ahead of the first resource reload.
        ACItemTintSources.register(net.minecraft.client.color.item.ItemTintSources.ID_MAPPER::put);

        // AC's custom item model properties (has_custom_data / count_modulo / sack_of_sating_state), same codecs
        // and ids as NeoForge registers on RegisterConditionalItemModelPropertyEvent /
        // RegisterRangeSelectItemModelPropertyEvent. Exactly the tint-source situation above: no Fabric event,
        // private LateBoundIdMappers, access-widened, and it must land before item models are parsed.
        com.github.alexmodguy.alexscaves.client.render.item.property.ACItemModelProperties.registerConditional(
                net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties.ID_MAPPER::put);
        com.github.alexmodguy.alexscaves.client.render.item.property.ACItemModelProperties.registerRangeSelect(
                net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.ID_MAPPER::put);

        // The frosting block tint (block of frosted chocolate + block of frosting). Block tints did NOT go
        // data-driven with item tints -- BlockColors is still a code-side map from block to
        // List<BlockTintSource> indexed by the model's tintindex -- so each loader needs its own sink and only
        // the tint itself is shared. NeoForge uses RegisterColorHandlersEvent.BlockTintSources; this is
        // fabric-rendering-v1's equivalent, and it queues registrations made before BlockColors.createDefault
        // runs, so it does not matter that a client entrypoint may run either side of that.
        ACBlockTintSources.register(BlockColorRegistry::register);

        // The sack of sating's custom tooltip. This is NOT optional polish: vanilla
        // ClientTooltipComponent.create THROWS IllegalArgumentException("Unknown TooltipComponent") for a
        // TooltipComponent it does not recognise, so without this, merely HOVERING a sack of sating -- in the
        // creative menu, an inventory, anywhere -- crashes the client while rendering the screen. NeoForge
        // registers the same pair through RegisterClientTooltipComponentFactoriesEvent.
        ClientTooltipComponentCallback.EVENT.register(component ->
                component instanceof SackOfSatingTooltip sackOfSating ? new ClientSackOfSatingTooltip(sackOfSating) : null);

        // Entity + block-entity renderers. ClientProxy.registerRenderers holds every (type, provider) pair and the
        // one-time client-init side effects; we supply Fabric's accessible registrars.
        ClientProxy.registerRenderers(EntityRendererRegistry::register, BlockEntityRendererRegistry::register);

        // Model layer definitions (NeoForge does this via EntityRenderersEvent.RegisterLayerDefinitions).
        ACModelLayers.registerAll((location, supplier) -> ModelLayerRegistry.registerModelLayer(location, supplier::get));

        // Particle providers (NeoForge does this via RegisterParticleProvidersEvent).
        FabricParticles.register();

        // Fluid sprites. 26.2 only builds a FluidModel for water and lava, so without this AC's fluids render
        // with the missing-texture model (NeoForge does the same registration via RegisterFluidModelsEvent).
        FluidRenderingRegistry.register(ACFluidRegistry.ACID_FLUID_SOURCE.get(), ACFluidRegistry.ACID_FLUID_FLOWING.get(),
                ACFluidModels.ACID);
        FluidRenderingRegistry.register(ACFluidRegistry.PURPLE_SODA_FLUID_SOURCE.get(),
                ACFluidRegistry.PURPLE_SODA_FLUID_FLOWING.get(), ACFluidModels.PURPLE_SODA);

        // Menu screens (vanilla MenuScreens.register is public; NeoForge routes this through RegisterMenuScreensEvent).
        MenuScreens.register(ACMenuRegistry.SPELUNKERY_TABLE_MENU.get(), SpelunkeryTableScreen::new);
        MenuScreens.register(ACMenuRegistry.NUCLEAR_FURNACE_MENU.get(), NuclearFurnaceScreen::new);

        // Special-ability key mapping (NeoForge uses RegisterKeyMappingsEvent). The module is
        // fabric-key-mapping-api-v1 (renamed from the older key-binding module).
        KeyMappingHelper.registerKeyMapping(ACKeybindRegistry.KEY_SPECIAL_ABILITY);

        // Magnetic rotation, hand posing, splash text and glow outlines need no registration here: they fire
        // from AC's own client mixins in :common, identically on both loaders.

        // Emissive block models (NeoForge wraps the bake result in ModelEvent.ModifyBakingResult; Fabric uses
        // model-loading-api's AfterBakeBlock). Model loading plugins must exist before the first resource
        // reload, which this entrypoint (running in the Minecraft constructor) precedes.
        FabricEmissiveModels.register();

        // The JEI plugin's view of the server's synced recipes (NeoForge: RecipesReceivedEvent listener).
        // Harmless without JEI: the listener only fires when fabric-api's opt-in recipe sync delivers data.
        FabricSyncedRecipes.register();

        // HUD overlays (NeoForge uses RenderGuiLayerEvent.Pre/Post).
        ACFabricHud.register();

        // Client tick (NeoForge uses ClientTickEvent.Post). Populates ClientProxy.lastSampled* for the fog hooks.
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> ACClientTickHandler.onClientTick());

        LOGGER.info("Alex's Caves (Fabric) client renderers + model layers + keybind registered.");
    }
}
