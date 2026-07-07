package com.github.alexmodguy.alexscaves.client.config;

import com.github.alexmodguy.alexscaves.platform.services.IConfigBuilder;

import java.util.function.Supplier;

/**
 * Common client config. Values are declared against a loader-agnostic {@link IConfigBuilder} and exposed as
 * {@link Supplier}s so read sites ({@code AlexsCaves.CLIENT_CONFIG.x.get()}) are identical on every loader.
 */
public class ACClientConfig {

    public final Supplier<Boolean> caveMapsVisibleInThirdPerson;
    public final Supplier<Boolean> screenShaking;
    public final Supplier<Boolean> emissiveBlockModels;
    public final Supplier<Boolean> nuclearBombFlash;
    public final Supplier<Boolean> biomeAmbientLight;
    public final Supplier<Boolean> biomeAmbientLightColoring;
    public final Supplier<Boolean> biomeSkyOverrides;
    public final Supplier<Boolean> biomeSkyFogOverrides;
    public final Supplier<Boolean> biomeWaterFogOverrides;
    public final Supplier<Boolean> ambersolShines;
    public final Supplier<Boolean> radiationGlowEffect;
    public final Supplier<Boolean> sugarRushSaturationEffect;
    public final Supplier<Integer> subterranodonIndicatorX;
    public final Supplier<Integer> subterranodonIndicatorY;
    public final Supplier<Boolean> nuclearBombMufflesSounds;

    public ACClientConfig(final IConfigBuilder builder) {
        builder.push("visuals");
        caveMapsVisibleInThirdPerson = builder.defineBool("cave_maps_visible_in_third_person", "whether to cave maps are visible when held by players from the third-person perspective.", "cave_maps_visible_in_third_person", true);
        screenShaking = builder.defineBool("screen_shaking", "whether to shake the screen from tremorsaurus stomping, nuclear explosions, etc.", "screen_shaking", true);
        emissiveBlockModels = builder.defineBool("emissive_block_models", "true if some block models, like uranium ore or abyssmarine bricks render as fullbright. May increase load time, no gameplay performance impact.", "emissive_block_models", true);
        nuclearBombFlash = builder.defineBool("nuclear_bomb_flash", "whether to make the screen flash white during nuclear explosions.", "nuclear_bomb_flash", true);
        biomeAmbientLight = builder.defineBool("biome_ambient_light", "true if some biomes, such as primordial caves, have ambient light that makes the biome easier to see in.", "biome_ambient_light", true);
        biomeAmbientLightColoring = builder.defineBool("biome_ambient_light_coloring", "true if some biomes, such as toxic caves, apply a color to ambient light. May conflict with shaders.", "biome_ambient_light_coloring", true);
        biomeSkyOverrides = builder.defineBool("biome_sky_overrides", "true if some biomes, such as primordial caves, have an always well-lit sky when in them. May conflict with shaders.", "biome_sky_overrides", true);
        biomeSkyFogOverrides = builder.defineBool("biome_sky_fog_overrides", "true if some biomes, such as toxic caves, have an thicker fog to them. May conflict with shaders.", "biome_sky_fog_overrides", true);
        biomeWaterFogOverrides = builder.defineBool("biome_water_fog_overrides", "true if some biomes, such as abyssal chasm, have an thicker water fog to them. May conflict with shaders.", "biome_water_fog_overrides", true);
        ambersolShines = builder.defineBool("ambersol_shines", "true if ambersol block renders with rays of light emerging from it.", "ambersol_shines", true);
        radiationGlowEffect = builder.defineBool("radiation_glow_effect", "true if irradiated effect makes mobs glow. May conflict with shaders.", "radiation_glow_effect", true);
        subterranodonIndicatorX = builder.defineInt("subterranodon_indicator_x", "determines how far to the left the subterranodon flight indicator renders on the screen when mounted. Negative numbers will render it on the right. ", "subterranodon_indicator_x", 22, -12000, 12000);
        subterranodonIndicatorY = builder.defineInt("subterranodon_indicator_y", "determines how far from bottom the subterranodon flight indicator renders on the screen when mounted.", "subterranodon_indicator_y", 6, -12000, 12000);
        sugarRushSaturationEffect = builder.defineBool("sugar_rush_saturation_effect", "true if sugar rush makes the world more saturated. May conflict with shaders.", "sugar_rush_saturation_effect", true);
        builder.pop();
        builder.push("audio");
        nuclearBombMufflesSounds = builder.defineBool("nuclear_bomb_muffles_sounds", "whether nuclear explosions briefly muffle other sounds.", "nuclear_bomb_muffles_sounds", true);
        builder.pop();
    }
}
