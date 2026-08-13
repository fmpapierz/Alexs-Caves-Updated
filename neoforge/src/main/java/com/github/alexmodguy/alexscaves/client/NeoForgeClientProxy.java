package com.github.alexmodguy.alexscaves.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.event.ClientEvents;
import com.github.alexmodguy.alexscaves.client.gui.NuclearFurnaceScreen;
import com.github.alexmodguy.alexscaves.client.gui.SpelunkeryTableScreen;
import com.github.alexmodguy.alexscaves.client.model.baked.BakedModelShadeLayerFullbright;
import com.github.alexmodguy.alexscaves.client.particle.*;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.ClientLayerRegistry;
import com.github.alexmodguy.alexscaves.client.render.item.ACArmorRenderProperties;
import com.github.alexmodguy.alexscaves.client.render.item.ACItemRenderProperties;
import com.github.alexmodguy.alexscaves.client.render.item.tooltip.ClientSackOfSatingTooltip;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.FrostedChocolateBlock;
import com.github.alexmodguy.alexscaves.server.inventory.ACMenuRegistry;
import com.github.alexmodguy.alexscaves.server.item.tooltip.SackOfSatingTooltip;
import com.github.alexmodguy.alexscaves.server.misc.ACKeybindRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import net.neoforged.bus.api.IEventBus;

import java.util.List;
import java.util.stream.Collectors;

/**
 * NeoForge-specific client proxy. Extends the loader-agnostic {@link ClientProxy} (which holds all client
 * state + the shared {@link ClientProxy#registerRenderers()} call) and adds the NeoForge mod-bus registration
 * that has no Fabric equivalent: particle providers/groups, menu screens, special item renderers, key mappings,
 * tooltip factories, colour handlers, model baking, and the {@link net.neoforged.neoforge.client.extensions.common.IClientItemExtensions}
 * item/armor render properties.
 */
public class NeoForgeClientProxy extends ClientProxy {

    private final ACItemRenderProperties isterProperties = new ACItemRenderProperties();
    private final ACArmorRenderProperties armorProperties = new ACArmorRenderProperties();

    @SuppressWarnings("removal")
    @Override
    public void commonInit(Object modEventBus0) {
        IEventBus modEventBus = (IEventBus) modEventBus0;
        modEventBus.addListener(this::setupParticles);
        modEventBus.addListener(this::registerKeybinds);
        modEventBus.addListener(this::onItemColors);
        modEventBus.addListener(this::onBlockColors);
        modEventBus.addListener(this::onRegisterTooltips);
        modEventBus.addListener(this::onRegisterMenuScreens);
        // Must be registered during mod construction (commonInit runs synchronously in the mod ctor);
        // RegisterSpecialModelRendererEvent fires before FMLClientSetupEvent, so registering it in clientInit
        // (which runs inside clientSetup.enqueueWork) would be too late and item models would fail to parse.
        modEventBus.addListener(this::registerSpecialItemRenderers);
        modEventBus.addListener(this::registerParticleGroups);
        modEventBus.addListener(this::registerFluidModels);
        modEventBus.addListener(this::registerRenderPipelines);
        modEventBus.addListener(this::registerPictureInPictureRenderers);
    }

    // Adds AC's custom RenderPipelines to the static precompile list so ShaderManager compiles (and validates)
    // them at resource load; without this they would still compile lazily on first draw, but a broken shader
    // would then fail mid-frame instead of at startup. Fabric does the same via a RenderPipelines invoker mixin.
    public void registerRenderPipelines(net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent event) {
        com.github.alexmodguy.alexscaves.client.render.ACInternalShaders.getPipelines().forEach(event::registerPipeline);
    }

    // 26.2 only builds a FluidModel for water and lava; every other fluid falls back to the missing-texture
    // model unless it registers one here. Fabric does the same registration via FluidRenderingRegistry.
    public void registerFluidModels(net.neoforged.neoforge.client.event.RegisterFluidModelsEvent event) {
        event.register(com.github.alexmodguy.alexscaves.client.render.ACFluidModels.ACID,
                ACFluidRegistry.ACID_FLUID_SOURCE.get(), ACFluidRegistry.ACID_FLUID_FLOWING.get());
        event.register(com.github.alexmodguy.alexscaves.client.render.ACFluidModels.PURPLE_SODA,
                ACFluidRegistry.PURPLE_SODA_FLUID_SOURCE.get(), ACFluidRegistry.PURPLE_SODA_FLUID_FLOWING.get());
    }

    @SuppressWarnings("removal")
    @Override
    public void clientInit(Object modEventBus0) {
        IEventBus modEventBus = (IEventBus) modEventBus0;
        NeoForge.EVENT_BUS.register(new ClientEvents());
        // NeoForge lets any mod enable stencil on the main target (ConfigureMainRenderTargetEvent), which
        // changes main's depth FORMAT -- and RenderTarget.copyDepthFrom THROWS outright if the source and
        // destination depth formats differ. So the hologram target has to be built to match main. The 6-arg
        // ctor and RenderTarget.useStencil are NeoForge patches and do not exist on Fabric, which is why this
        // is supplied per loader.
        com.github.alexmodguy.alexscaves.client.render.ACHologramTarget.TargetFactory targetFactory =
                (name, width, height) -> new com.mojang.blaze3d.pipeline.TextureTarget(name, width, height, true,
                        net.minecraft.client.Minecraft.getInstance().gameRenderer.mainRenderTarget().useStencil,
                        com.mojang.blaze3d.GpuFormat.RGBA8_UNORM);
        com.github.alexmodguy.alexscaves.client.render.ACHologramTarget.setFactory(targetFactory);
        com.github.alexmodguy.alexscaves.client.render.ACPostTarget.setFactory(targetFactory);
        modEventBus.addListener(ClientLayerRegistry::addLayers);
        modEventBus.addListener(this::bakeModels);
        // Shared, loader-agnostic renderer registration + client-init side effects. NeoForge exposes the vanilla
        // static registrars directly.
        ClientProxy.registerRenderers(EntityRenderers::register, BlockEntityRenderers::register);
    }

    // The cave book draws itself into an offscreen texture (picture-in-picture) and the GUI blits it, so its
    // renderer has to be in GuiRenderer's pool. NeoForge has an event for that; Fabric has none and appends it
    // with a GuiRenderer constructor mixin instead.
    public void registerPictureInPictureRenderers(net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent event) {
        event.register(com.github.alexmodguy.alexscaves.client.gui.book.ACBookRenderState.class,
                com.github.alexmodguy.alexscaves.client.gui.book.ACBookRenderer::new);
    }

    public void registerParticleGroups(net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent event) {
        event.register(com.github.alexmodguy.alexscaves.client.particle.LightningParticleGroup.LIGHTNING,
                com.github.alexmodguy.alexscaves.client.particle.LightningParticleGroup::new);
        event.register(com.github.alexmodguy.alexscaves.client.particle.ACCustomParticleGroup.AC_CUSTOM,
                com.github.alexmodguy.alexscaves.client.particle.ACCustomParticleGroup::new);
    }

    public void onRegisterMenuScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(ACMenuRegistry.SPELUNKERY_TABLE_MENU.get(), SpelunkeryTableScreen::new);
        event.register(ACMenuRegistry.NUCLEAR_FURNACE_MENU.get(), NuclearFurnaceScreen::new);
    }

    public void registerSpecialItemRenderers(net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent event) {
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "istack"),
                com.github.alexmodguy.alexscaves.client.render.item.ACSpecialItemRenderer.Unbaked.MAP_CODEC);
    }

    public void setupParticles(RegisterParticleProvidersEvent registry) {
        AlexsCaves.LOGGER.debug("Registered particle factories");
        registry.registerSpecial(ACParticleRegistry.SCARLET_MAGNETIC_ORBIT.get(),
                new MagneticOrbitParticle.ScarletFactory());
        registry.registerSpecial(ACParticleRegistry.AZURE_MAGNETIC_ORBIT.get(),
                new MagneticOrbitParticle.AzureFactory());
        registry.registerSpecial(ACParticleRegistry.SCARLET_MAGNETIC_FLOW.get(),
                new MagneticFlowParticle.ScarletFactory());
        registry.registerSpecial(ACParticleRegistry.AZURE_MAGNETIC_FLOW.get(), new MagneticFlowParticle.AzureFactory());
        registry.registerSpecial(ACParticleRegistry.TESLA_BULB_LIGHTNING.get(),
                new TeslaBulbLightningParticle.Factory());
        registry.registerSpecial(ACParticleRegistry.MAGNET_LIGHTNING.get(), new MagnetLightningParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.GALENA_DEBRIS.get(), GalenaDebrisParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.MAGNETIC_CAVES_AMBIENT.get(),
                new MagneticCavesAmbientParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.FERROUSLIME.get(), FerrouslimeParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.QUARRY_BORDER_LIGHTING.get(),
                new QuarryBorderLightningParticle.Factory());
        registry.registerSpecial(ACParticleRegistry.AZURE_SHIELD_LIGHTNING.get(),
                new ResistorShieldLightningParticle.AzureFactory());
        registry.registerSpecial(ACParticleRegistry.SCARLET_SHIELD_LIGHTNING.get(),
                new ResistorShieldLightningParticle.ScarletFactory());
        registry.registerSpriteSet(ACParticleRegistry.FLY.get(), FlyParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.WATER_TREMOR.get(), WaterTremorParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.AMBER_MONOLITH.get(), AmberMonolithParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.AMBER_EXPLOSION.get(), SmallExplosionParticle.AmberFactory::new);
        registry.registerSpecial(ACParticleRegistry.DINOSAUR_TRANSFORMATION_AMBER.get(),
                new DinosaurTransformParticle.AmberFactory());
        registry.registerSpecial(ACParticleRegistry.DINOSAUR_TRANSFORMATION_TECTONIC.get(),
                new DinosaurTransformParticle.TectonicFactory());
        registry.registerSpecial(ACParticleRegistry.STUN_STAR.get(), new StunStarParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.TEPHRA.get(), TephraParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.TEPHRA_SMALL.get(), TephraParticle.SmallFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.TEPHRA_FLAME.get(), TephraParticle.FlameFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.LUXTRUCTOSAURUS_SPIT.get(),
                LuxtructosaurusSpitParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.LUXTRUCTOSAURUS_ASH.get(),
                LuxtructosaurusAshParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.HAPPINESS.get(), HappinessParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.ACID_BUBBLE.get(), AcidBubbleParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.BLACK_VENT_SMOKE.get(), VentSmokeParticle.BlackFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.WHITE_VENT_SMOKE.get(), VentSmokeParticle.WhiteFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.GREEN_VENT_SMOKE.get(), VentSmokeParticle.GreenFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.RED_VENT_SMOKE.get(), VentSmokeParticle.RedFactory::new);
        registry.registerSpecial(ACParticleRegistry.MUSHROOM_CLOUD.get(), new MushroomCloudParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.MUSHROOM_CLOUD_SMOKE.get(),
                SmallExplosionParticle.NukeFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.MUSHROOM_CLOUD_EXPLOSION.get(),
                SmallExplosionParticle.NukeFactory::new);
        registry.registerSpecial(ACParticleRegistry.PROTON.get(), new ProtonParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.FALLOUT.get(), FalloutParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.GAMMAROACH.get(), GammaroachParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.HAZMAT_BREATHE.get(), HazmatBreatheParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.BLUE_HAZMAT_BREATHE.get(),
                HazmatBreatheParticle.BlueFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.RADGILL_SPLASH.get(), RadgillSplashParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.ACID_DROP.get(), AcidDropParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.NUCLEAR_SIREN_SONAR.get(),
                NuclearSirenSonarParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.RAYGUN_EXPLOSION.get(),
                SmallExplosionParticle.RaygunFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.BLUE_RAYGUN_EXPLOSION.get(),
                SmallExplosionParticle.BlueRaygunFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.RAYGUN_BLAST.get(), RaygunBlastParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_EXPLOSION.get(),
                SmallExplosionParticle.TremorzillaFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_RETRO_EXPLOSION.get(),
                SmallExplosionParticle.TremorzillaRetroFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_TECTONIC_EXPLOSION.get(),
                SmallExplosionParticle.TremorzillaTectonicFactory::new);
        registry.registerSpecial(ACParticleRegistry.TREMORZILLA_PROTON.get(), new TremorzillaProtonParticle.Factory());
        registry.registerSpecial(ACParticleRegistry.TREMORZILLA_RETRO_PROTON.get(),
                new TremorzillaProtonParticle.RetroFactory());
        registry.registerSpecial(ACParticleRegistry.TREMORZILLA_TECTONIC_PROTON.get(),
                new TremorzillaProtonParticle.TectonicFactory());
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_LIGHTNING.get(),
                TremorzillaLightningParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_RETRO_LIGHTNING.get(),
                TremorzillaLightningParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_TECTONIC_LIGHTNING.get(),
                TremorzillaLightningParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_BLAST.get(),
                RaygunBlastParticle.TremorzillaFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.TREMORZILLA_STEAM.get(), TremorzillaSteamParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.TUBE_WORM.get(), new TubeWormParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.DEEP_ONE_MAGIC.get(), DeepOneMagicParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.WATER_FOAM.get(), WaterFoamParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.BIG_SPLASH.get(), new BigSplashParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.BIG_SPLASH_EFFECT.get(), BigSplashEffectParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.MINE_EXPLOSION.get(), SmallExplosionParticle.MineFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.BIO_POP.get(), BioPopParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.WATCHER_APPEARANCE.get(), new WatcherAppearanceParticle.Factory());
        registry.registerSpecial(ACParticleRegistry.VOID_BEING_CLOUD.get(), new VoidBeingCloudParticle.Factory());
        registry.registerSpecial(ACParticleRegistry.VOID_BEING_TENDRIL.get(), new VoidBeingTendrilParticle.Factory());
        registry.registerSpecial(ACParticleRegistry.VOID_BEING_EYE.get(), new VoidBeingEyeParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.UNDERZEALOT_MAGIC.get(), UnderzealotMagicParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.UNDERZEALOT_EXPLOSION.get(),
                SmallExplosionParticle.UnderzealotFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.FALLING_GUANO.get(), FallingGuanoParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.MOTH_DUST.get(), MothDustParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.FORSAKEN_SPIT.get(), ForsakenSpitParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.FORSAKEN_SONAR.get(), ForsakenSonarParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.FORSAKEN_SONAR_LARGE.get(),
                ForsakenSonarParticle.LargeFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.TOTEM_EXPLOSION.get(), SmallExplosionParticle.TotemFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.ICE_CREAM_DRIP.get(), IceCreamDripParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.ICE_CREAM_SPLASH.get(), IceCreamSplashParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.PURPLE_SODA_BUBBLE.get(), PurpleSodaBubbleParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.PURPLE_SODA_BUBBLE_EMITTER.get(),
                PurpleSodaBubbleEmitterParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.PURPLE_SODA_FIZZ.get(), PurpleSodaFizzParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.SUNDROP.get(), SundropParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.RAINBOW.get(), new RainbowParticle.Factory());
        registry.registerSpecial(ACParticleRegistry.PLAYER_RAINBOW.get(), new PlayerRainbowParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.CANDICORN_CHARGE.get(), CandicornChargeParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.BIG_BLOCK_DUST.get(), BigBlockDustParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.CARAMEL_DROP.get(), CaramelDropParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.JELLY_BEAN_EAT.get(), new JellyBeanEatParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.SLEEP.get(), SleepParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.WITCH_COOKIE.get(), WitchCookieParticle.Factory::new);
        registry.registerSpecial(ACParticleRegistry.PURPLE_WITCH_MAGIC.get(), new PurpleWitchMagicParticle.Factory());
        registry.registerSpriteSet(ACParticleRegistry.PURPLE_WITCH_EXPLOSION.get(),
                SmallExplosionParticle.PurpleWitchFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.GOBTHUMPER.get(), GobthumperParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.COLORED_DUST.get(), ColoredDustParticle.Factory::new);
        registry.registerSpriteSet(ACParticleRegistry.SMALL_COLORED_DUST.get(), ColoredDustParticle.SmallFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.CONVERSION_CRUCIBLE_EXPLOSION.get(),
                SmallExplosionParticle.ConversionCrucibleFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.FROSTMINT_EXPLOSION.get(),
                SmallExplosionParticle.FrostmintFactory::new);
        registry.registerSpriteSet(ACParticleRegistry.SUGAR_FLAKE.get(), SugarFlakeParticle.Factory::new);
    }

    // NOTE(26.2-render): AC's four dynamic item tints are still missing and cannot be restored from here
    // alone. 1.21.1 registered an ItemColor lambda per item; 26.2 made item tints data-driven — an
    // ItemTintSource is a MapCodec registered by Identifier on this event, and it only ever runs if the
    // item's model JSON opts in with a matching "tints" entry. Restoring them therefore needs, per tint,
    // (a) an ItemTintSource implementation with a MapCodec — it belongs in :common so Fabric can register
    // the same class — and (b) a "tints" array added to assets/alexscaves/items/<item>.json. Neither is a
    // NeoForge file. The tints and the values they must produce:
    //   CAVE_TABLET / CAVE_CODEX (tint layer 1) -> CaveInfoItem.getBiomeColorOf(level, stack, false) | 0xFF000000
    //   GAZING_PEARL (tint layer 0)             -> GazingPearlItem.getPearlColor(stack)
    //   JELLY_BEAN (tint layer 0)               -> JellyBeanItem.getBeanColor(stack)
    //   BIOME_TREAT (tint layer 1)              -> BiomeTreatItem.getBiomeTreatColorOf(level, stack) | 0xFF000000
    // ItemTintSource#calculate is handed (stack, ClientLevel, LivingEntity owner), so the level no longer
    // has to be fished out of Minecraft.getInstance() as the 1.21.1 lambdas did.
    public void onItemColors(RegisterColorHandlersEvent.ItemTintSources event) {
    }

    // Block tints did NOT become data-driven: BlockColors still maps a block to a list of BlockTintSource,
    // and the list index is the model's tintindex. So the 1.21.1 "colorIn != 0 ? -1 : frosting" lambda is a
    // one-element list holding the tint for layer 0.
    public void onBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(FROSTING_TINT), ACBlockRegistry.BLOCK_OF_FROSTED_CHOCOLATE.get(),
                ACBlockRegistry.BLOCK_OF_FROSTING.get());
    }

    /**
     * The swirled frosting colour, sampled from a Voronoi field at the block's position. 26.2 multiplies the
     * tint into the quad colour with {@link net.minecraft.util.ARGB#multiply}, which multiplies the alpha
     * channel too — {@code calculateFrostingColor} returns a bare RGB, so it has to be made opaque or the
     * block draws away to nothing.
     */
    private static final BlockTintSource FROSTING_TINT = new BlockTintSource() {
        @Override
        public int color(BlockState state) {
            // No position: matches the null-BlockPos branch of the helper, i.e. plain white.
            return ARGB.opaque(FrostedChocolateBlock.calculateFrostingColor(null));
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return ARGB.opaque(FrostedChocolateBlock.calculateFrostingColor(pos));
        }
    };

    private void onRegisterTooltips(RegisterClientTooltipComponentFactoriesEvent registry) {
        registry.register(SackOfSatingTooltip.class, ClientSackOfSatingTooltip::new);
    }

    private void bakeModels(final ModelEvent.ModifyBakingResult e) {
        if (!AlexsCaves.CLIENT_CONFIG.emissiveBlockModels.get()) {
            return;
        }
        long time = System.currentTimeMillis();
        // 26.2 keys the baked block models by BlockState (ModelResourceLocation is gone), so the match is on a
        // rebuilt "namespace:path#properties" string -- see fullbrightKey.
        e.getBakingResult().blockStateModels()
                .replaceAll((state, model) -> isFullbright(state) ? new BakedModelShadeLayerFullbright(model) : model);
        AlexsCaves.LOGGER.info("Loaded emissive block models in {} ms", System.currentTimeMillis() - time);
    }

    /**
     * The models whose unshaded faces render at full brightness. Kept verbatim from the 1.21.1 list, which was
     * matched with {@code ModelResourceLocation#toString().startsWith(...)} — hence the trailing {@code '#'} on
     * the whole-block entries and the bare-prefix {@code alexscaves:abyssmarine_}.
     */
    private static final List<String> FULLBRIGHTS = List.of(
            "alexscaves:ambersol#", "alexscaves:radrock_uranium_ore#", "alexscaves:acidic_radrock#",
            "alexscaves:uranium_rod#axis=x", "alexscaves:uranium_rod#axis=y", "alexscaves:uranium_rod#axis=z",
            "alexscaves:block_of_uranium#", "alexscaves:abyssal_altar#active=true", "alexscaves:abyssmarine_",
            "alexscaves:peering_coprolith#", "alexscaves:forsaken_idol#", "alexscaves:magnetic_light#",
            "alexscaves:tremorzilla_egg#");

    private static boolean isFullbright(BlockState state) {
        String key = fullbrightKey(state);
        for (String prefix : FULLBRIGHTS) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Rebuilds the string a 1.21.1 {@code ModelResourceLocation} printed for a block state variant,
     * {@code "namespace:path#prop=value,prop=value"}. {@code BlockState#getValues()} walks the state
     * definition's property keys, which come from an {@code ImmutableSortedMap} keyed by property name, so the
     * property order is the same one the old variant string had — which is what lets an entry like
     * {@code alexscaves:abyssal_altar#active=true} still match a state that has further properties after it.
     */
    private static String fullbrightKey(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock())
                + "#"
                + state.getValues().map(Object::toString).collect(Collectors.joining(","));
    }

    private void registerKeybinds(RegisterKeyMappingsEvent e) {
        e.register(ACKeybindRegistry.KEY_SPECIAL_ABILITY);
    }

    @Override
    public Object getISTERProperties() {
        return isterProperties;
    }

    @Override
    public Object getArmorProperties() {
        return armorProperties;
    }
}
