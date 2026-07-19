package com.github.alexmodguy.alexscaves.fabric.client;

import com.github.alexmodguy.alexscaves.client.particle.*;
import net.fabricmc.fabric.api.client.particle.v1.ParticleGroupRegistry;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;

/**
 * Fabric particle-provider registration. Mirrors NeoForge's {@code NeoForgeClientProxy#setupParticles} (which uses
 * {@code RegisterParticleProvidersEvent}) against Fabric's {@link ParticleProviderRegistry}. Both {@code registerSpecial}
 * (a {@code ParticleProvider} instance) and {@code registerSpriteSet} (a {@code SpriteSet -> ParticleProvider} factory)
 * map onto the two {@code ParticleProviderRegistry#register} overloads — overload resolution distinguishes an instance
 * argument from a factory method-reference, and {@code FabricSpriteSet extends SpriteSet} so the {@code Factory::new}
 * constructor refs adapt cleanly.
 */
public final class FabricParticles {

    private FabricParticles() {
    }

    public static void register() {
        // Custom particle render groups (NeoForge uses RegisterParticleGroupsEvent). These render types must be
        // registered for AC's lightning + custom-geometry particles to batch/render correctly.
        ParticleGroupRegistry.register(LightningParticleGroup.LIGHTNING, LightningParticleGroup::new);
        ParticleGroupRegistry.register(ACCustomParticleGroup.AC_CUSTOM, ACCustomParticleGroup::new);

        final ParticleProviderRegistry ppr = ParticleProviderRegistry.getInstance();
        ppr.register(ACParticleRegistry.SCARLET_MAGNETIC_ORBIT.get(),
                new MagneticOrbitParticle.ScarletFactory());
        ppr.register(ACParticleRegistry.AZURE_MAGNETIC_ORBIT.get(),
                new MagneticOrbitParticle.AzureFactory());
        ppr.register(ACParticleRegistry.SCARLET_MAGNETIC_FLOW.get(),
                new MagneticFlowParticle.ScarletFactory());
        ppr.register(ACParticleRegistry.AZURE_MAGNETIC_FLOW.get(), new MagneticFlowParticle.AzureFactory());
        ppr.register(ACParticleRegistry.TESLA_BULB_LIGHTNING.get(),
                new TeslaBulbLightningParticle.Factory());
        ppr.register(ACParticleRegistry.MAGNET_LIGHTNING.get(), new MagnetLightningParticle.Factory());
        ppr.register(ACParticleRegistry.GALENA_DEBRIS.get(), GalenaDebrisParticle.Factory::new);
        ppr.register(ACParticleRegistry.MAGNETIC_CAVES_AMBIENT.get(),
                new MagneticCavesAmbientParticle.Factory());
        ppr.register(ACParticleRegistry.FERROUSLIME.get(), FerrouslimeParticle.Factory::new);
        ppr.register(ACParticleRegistry.QUARRY_BORDER_LIGHTING.get(),
                new QuarryBorderLightningParticle.Factory());
        ppr.register(ACParticleRegistry.AZURE_SHIELD_LIGHTNING.get(),
                new ResistorShieldLightningParticle.AzureFactory());
        ppr.register(ACParticleRegistry.SCARLET_SHIELD_LIGHTNING.get(),
                new ResistorShieldLightningParticle.ScarletFactory());
        ppr.register(ACParticleRegistry.FLY.get(), FlyParticle.Factory::new);
        ppr.register(ACParticleRegistry.WATER_TREMOR.get(), WaterTremorParticle.Factory::new);
        ppr.register(ACParticleRegistry.AMBER_MONOLITH.get(), AmberMonolithParticle.Factory::new);
        ppr.register(ACParticleRegistry.AMBER_EXPLOSION.get(), SmallExplosionParticle.AmberFactory::new);
        ppr.register(ACParticleRegistry.DINOSAUR_TRANSFORMATION_AMBER.get(),
                new DinosaurTransformParticle.AmberFactory());
        ppr.register(ACParticleRegistry.DINOSAUR_TRANSFORMATION_TECTONIC.get(),
                new DinosaurTransformParticle.TectonicFactory());
        ppr.register(ACParticleRegistry.STUN_STAR.get(), new StunStarParticle.Factory());
        ppr.register(ACParticleRegistry.TEPHRA.get(), TephraParticle.Factory::new);
        ppr.register(ACParticleRegistry.TEPHRA_SMALL.get(), TephraParticle.SmallFactory::new);
        ppr.register(ACParticleRegistry.TEPHRA_FLAME.get(), TephraParticle.FlameFactory::new);
        ppr.register(ACParticleRegistry.LUXTRUCTOSAURUS_SPIT.get(),
                LuxtructosaurusSpitParticle.Factory::new);
        ppr.register(ACParticleRegistry.LUXTRUCTOSAURUS_ASH.get(),
                LuxtructosaurusAshParticle.Factory::new);
        ppr.register(ACParticleRegistry.HAPPINESS.get(), HappinessParticle.Factory::new);
        ppr.register(ACParticleRegistry.ACID_BUBBLE.get(), AcidBubbleParticle.Factory::new);
        ppr.register(ACParticleRegistry.BLACK_VENT_SMOKE.get(), VentSmokeParticle.BlackFactory::new);
        ppr.register(ACParticleRegistry.WHITE_VENT_SMOKE.get(), VentSmokeParticle.WhiteFactory::new);
        ppr.register(ACParticleRegistry.GREEN_VENT_SMOKE.get(), VentSmokeParticle.GreenFactory::new);
        ppr.register(ACParticleRegistry.RED_VENT_SMOKE.get(), VentSmokeParticle.RedFactory::new);
        ppr.register(ACParticleRegistry.MUSHROOM_CLOUD.get(), new MushroomCloudParticle.Factory());
        ppr.register(ACParticleRegistry.MUSHROOM_CLOUD_SMOKE.get(),
                SmallExplosionParticle.NukeFactory::new);
        ppr.register(ACParticleRegistry.MUSHROOM_CLOUD_EXPLOSION.get(),
                SmallExplosionParticle.NukeFactory::new);
        ppr.register(ACParticleRegistry.PROTON.get(), new ProtonParticle.Factory());
        ppr.register(ACParticleRegistry.FALLOUT.get(), FalloutParticle.Factory::new);
        ppr.register(ACParticleRegistry.GAMMAROACH.get(), GammaroachParticle.Factory::new);
        ppr.register(ACParticleRegistry.HAZMAT_BREATHE.get(), HazmatBreatheParticle.Factory::new);
        ppr.register(ACParticleRegistry.BLUE_HAZMAT_BREATHE.get(),
                HazmatBreatheParticle.BlueFactory::new);
        ppr.register(ACParticleRegistry.RADGILL_SPLASH.get(), RadgillSplashParticle.Factory::new);
        ppr.register(ACParticleRegistry.ACID_DROP.get(), AcidDropParticle.Factory::new);
        ppr.register(ACParticleRegistry.NUCLEAR_SIREN_SONAR.get(),
                NuclearSirenSonarParticle.Factory::new);
        ppr.register(ACParticleRegistry.RAYGUN_EXPLOSION.get(),
                SmallExplosionParticle.RaygunFactory::new);
        ppr.register(ACParticleRegistry.BLUE_RAYGUN_EXPLOSION.get(),
                SmallExplosionParticle.BlueRaygunFactory::new);
        ppr.register(ACParticleRegistry.RAYGUN_BLAST.get(), RaygunBlastParticle.Factory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_EXPLOSION.get(),
                SmallExplosionParticle.TremorzillaFactory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_RETRO_EXPLOSION.get(),
                SmallExplosionParticle.TremorzillaRetroFactory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_TECTONIC_EXPLOSION.get(),
                SmallExplosionParticle.TremorzillaTectonicFactory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_PROTON.get(), new TremorzillaProtonParticle.Factory());
        ppr.register(ACParticleRegistry.TREMORZILLA_RETRO_PROTON.get(),
                new TremorzillaProtonParticle.RetroFactory());
        ppr.register(ACParticleRegistry.TREMORZILLA_TECTONIC_PROTON.get(),
                new TremorzillaProtonParticle.TectonicFactory());
        ppr.register(ACParticleRegistry.TREMORZILLA_LIGHTNING.get(),
                TremorzillaLightningParticle.Factory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_RETRO_LIGHTNING.get(),
                TremorzillaLightningParticle.Factory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_TECTONIC_LIGHTNING.get(),
                TremorzillaLightningParticle.Factory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_BLAST.get(),
                RaygunBlastParticle.TremorzillaFactory::new);
        ppr.register(ACParticleRegistry.TREMORZILLA_STEAM.get(), TremorzillaSteamParticle.Factory::new);
        ppr.register(ACParticleRegistry.TUBE_WORM.get(), new TubeWormParticle.Factory());
        ppr.register(ACParticleRegistry.DEEP_ONE_MAGIC.get(), DeepOneMagicParticle.Factory::new);
        ppr.register(ACParticleRegistry.WATER_FOAM.get(), WaterFoamParticle.Factory::new);
        ppr.register(ACParticleRegistry.BIG_SPLASH.get(), new BigSplashParticle.Factory());
        ppr.register(ACParticleRegistry.BIG_SPLASH_EFFECT.get(), BigSplashEffectParticle.Factory::new);
        ppr.register(ACParticleRegistry.MINE_EXPLOSION.get(), SmallExplosionParticle.MineFactory::new);
        ppr.register(ACParticleRegistry.BIO_POP.get(), BioPopParticle.Factory::new);
        ppr.register(ACParticleRegistry.WATCHER_APPEARANCE.get(), new WatcherAppearanceParticle.Factory());
        ppr.register(ACParticleRegistry.VOID_BEING_CLOUD.get(), new VoidBeingCloudParticle.Factory());
        ppr.register(ACParticleRegistry.VOID_BEING_TENDRIL.get(), new VoidBeingTendrilParticle.Factory());
        ppr.register(ACParticleRegistry.VOID_BEING_EYE.get(), new VoidBeingEyeParticle.Factory());
        ppr.register(ACParticleRegistry.UNDERZEALOT_MAGIC.get(), UnderzealotMagicParticle.Factory::new);
        ppr.register(ACParticleRegistry.UNDERZEALOT_EXPLOSION.get(),
                SmallExplosionParticle.UnderzealotFactory::new);
        ppr.register(ACParticleRegistry.FALLING_GUANO.get(), FallingGuanoParticle.Factory::new);
        ppr.register(ACParticleRegistry.MOTH_DUST.get(), MothDustParticle.Factory::new);
        ppr.register(ACParticleRegistry.FORSAKEN_SPIT.get(), ForsakenSpitParticle.Factory::new);
        ppr.register(ACParticleRegistry.FORSAKEN_SONAR.get(), ForsakenSonarParticle.Factory::new);
        ppr.register(ACParticleRegistry.FORSAKEN_SONAR_LARGE.get(),
                ForsakenSonarParticle.LargeFactory::new);
        ppr.register(ACParticleRegistry.TOTEM_EXPLOSION.get(), SmallExplosionParticle.TotemFactory::new);
        ppr.register(ACParticleRegistry.ICE_CREAM_DRIP.get(), IceCreamDripParticle.Factory::new);
        ppr.register(ACParticleRegistry.ICE_CREAM_SPLASH.get(), IceCreamSplashParticle.Factory::new);
        ppr.register(ACParticleRegistry.PURPLE_SODA_BUBBLE.get(), PurpleSodaBubbleParticle.Factory::new);
        ppr.register(ACParticleRegistry.PURPLE_SODA_BUBBLE_EMITTER.get(),
                PurpleSodaBubbleEmitterParticle.Factory::new);
        ppr.register(ACParticleRegistry.PURPLE_SODA_FIZZ.get(), PurpleSodaFizzParticle.Factory::new);
        ppr.register(ACParticleRegistry.SUNDROP.get(), SundropParticle.Factory::new);
        ppr.register(ACParticleRegistry.RAINBOW.get(), new RainbowParticle.Factory());
        ppr.register(ACParticleRegistry.PLAYER_RAINBOW.get(), new PlayerRainbowParticle.Factory());
        ppr.register(ACParticleRegistry.CANDICORN_CHARGE.get(), CandicornChargeParticle.Factory::new);
        ppr.register(ACParticleRegistry.BIG_BLOCK_DUST.get(), BigBlockDustParticle.Factory::new);
        ppr.register(ACParticleRegistry.CARAMEL_DROP.get(), CaramelDropParticle.Factory::new);
        ppr.register(ACParticleRegistry.JELLY_BEAN_EAT.get(), new JellyBeanEatParticle.Factory());
        ppr.register(ACParticleRegistry.SLEEP.get(), SleepParticle.Factory::new);
        ppr.register(ACParticleRegistry.WITCH_COOKIE.get(), WitchCookieParticle.Factory::new);
        ppr.register(ACParticleRegistry.PURPLE_WITCH_MAGIC.get(), new PurpleWitchMagicParticle.Factory());
        ppr.register(ACParticleRegistry.PURPLE_WITCH_EXPLOSION.get(),
                SmallExplosionParticle.PurpleWitchFactory::new);
        ppr.register(ACParticleRegistry.GOBTHUMPER.get(), GobthumperParticle.Factory::new);
        ppr.register(ACParticleRegistry.COLORED_DUST.get(), ColoredDustParticle.Factory::new);
        ppr.register(ACParticleRegistry.SMALL_COLORED_DUST.get(), ColoredDustParticle.SmallFactory::new);
        ppr.register(ACParticleRegistry.CONVERSION_CRUCIBLE_EXPLOSION.get(),
                SmallExplosionParticle.ConversionCrucibleFactory::new);
        ppr.register(ACParticleRegistry.FROSTMINT_EXPLOSION.get(),
                SmallExplosionParticle.FrostmintFactory::new);
        ppr.register(ACParticleRegistry.SUGAR_FLAKE.get(), SugarFlakeParticle.Factory::new);

    }
}
