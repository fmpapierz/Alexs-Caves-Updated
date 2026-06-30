package com.github.alexmodguy.alexscaves.client.render;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

// TODO(26.2-render): The entire custom RenderType machinery (RenderStateShard / ShaderStateShard /
// OutputStateShard / RenderType.CompositeState / RenderType.create(name, format, mode, ...)) was removed in
// 26.2 in favor of the RenderPipeline + RenderSetup system (see net.minecraft.client.renderer.rendertype.RenderSetup
// and com.mojang.blaze3d.pipeline.RenderPipeline). The mod's bespoke shaders (ferrouslime gel, hologram,
// irradiated/blue-irradiated, bubbled, sepia, red-ghost, purple-witch) plus their post-effect output targets
// must be rebuilt as RenderPipelines and registered through that new API. For COMPILE-FIRST every factory below
// delegates to the closest stock RenderTypes.* equivalent so callers link; correct visuals are a later runtime pass.
public class ACRenderTypes {

    public static RenderType getParticleTrail(Identifier resourceLocation) {
        // TODO(26.2-render): was energy-swirl custom particle_trail; approximate with translucent emissive.
        return RenderTypes.energySwirl(resourceLocation, 0.0F, 0.0F);
    }

    public static RenderType getVoidBeingCloud(Identifier resourceLocation) {
        // TODO(26.2-render): was energy-swirl void_being.
        return RenderTypes.energySwirl(resourceLocation, 0.0F, 0.0F);
    }

    public static RenderType getEyesAlphaEnabled(Identifier locationIn) {
        // TODO(26.2-render): custom eye_alpha additive transparency.
        return RenderTypes.eyes(locationIn);
    }

    public static RenderType getAmbersolShine() {
        // TODO(26.2-render): custom ambersol_shine (lightning shader, particles target). Needs a textured type.
        return RenderTypes.lightning();
    }

    public static RenderType getNucleeperLights() {
        // TODO(26.2-render): custom nucleeper_lights (lightning shader, item-entity target).
        return RenderTypes.lightning();
    }

    public static RenderType getHologramLights() {
        // TODO(26.2-render): custom hologram_lights (hologram shader + HOLOGRAM_OUTPUT target).
        return RenderTypes.lightning();
    }

    public static RenderType getCrucibleItemBeam() {
        // TODO(26.2-render): custom crucible_item_beam (lightning shader).
        return RenderTypes.lightning();
    }

    public static RenderType getSubmarineLights() {
        // TODO(26.2-render): custom submarine_lights (lightning shader, item-entity target).
        return RenderTypes.lightning();
    }

    public static RenderType getGel(Identifier locationIn) {
        // TODO(26.2-render): custom ferrouslime_gel shader.
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getRadiationGlow(Identifier locationIn) {
        // TODO(26.2-render): custom radiation_glow (irradiated shader + IRRADIATED_OUTPUT post target).
        return RenderTypes.entityTranslucentEmissive(locationIn);
    }

    public static RenderType getBlueRadiationGlow(Identifier locationIn) {
        // TODO(26.2-render): custom blue_radiation_glow (blue-irradiated shader + IRRADIATED_OUTPUT post target).
        return RenderTypes.entityTranslucentEmissive(locationIn);
    }

    public static RenderType getGelTriangles(Identifier locationIn) {
        // TODO(26.2-render): custom ferrouslime_gel TRIANGLES topology (stock factory is QUADS).
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getSubmarineMask() {
        // TODO(26.2-render): custom submarine_mask water-mask depth-only type.
        return RenderTypes.waterMask();
    }

    public static RenderType getGhostly(Identifier texture) {
        // TODO(26.2-render): custom ghostly (entity translucent emissive).
        return RenderTypes.entityTranslucentEmissive(texture);
    }

    public static RenderType getTeslaBulb(Identifier resourceLocation) {
        // TODO(26.2-render): custom tesla_bulb (energy-swirl).
        return RenderTypes.energySwirl(resourceLocation, 0.0F, 0.0F);
    }

    public static RenderType getRainbow(Identifier resourceLocation) {
        // TODO(26.2-render): custom rainbow (energy-swirl).
        return RenderTypes.energySwirl(resourceLocation, 0.0F, 0.0F);
    }

    public static RenderType getHologram(Identifier locationIn) {
        // TODO(26.2-render): custom hologram (entity translucent shader + HOLOGRAM_OUTPUT post target).
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getRedGhost(Identifier locationIn) {
        // TODO(26.2-render): custom red_ghost shader.
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getCaveMapBackground(Identifier locationIn, boolean showBackground) {
        // TODO(26.2-render): custom cave_map_background (text shader, POSITION_COLOR_TEX_LIGHTMAP, cull toggle).
        return RenderTypes.text(locationIn);
    }

    public static RenderType getBookWidget(Identifier locationIn, boolean sepia) {
        // TODO(26.2-render): sepia branch used custom sepia shader; both now fall back to translucent.
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getBubbledCull(Identifier locationIn) {
        // TODO(26.2-render): custom bubbled_cull shader (item-entity target).
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getBubbledNoCull(Identifier locationIn) {
        // TODO(26.2-render): custom bubbled_no_cull shader (item-entity target, no cull).
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getRaygunRay(Identifier locationIn, boolean irradiated) {
        // TODO(26.2-render): custom raygun_ray (energy-swirl TRIANGLES, optional IRRADIATED_OUTPUT).
        return RenderTypes.energySwirl(locationIn, 0.0F, 0.0F);
    }

    public static RenderType getTremorzillaBeam(Identifier locationIn, boolean irradiated) {
        // TODO(26.2-render): custom tremorzilla_beam (energy-swirl, optional IRRADIATED_OUTPUT).
        return RenderTypes.energySwirl(locationIn, 0.0F, 0.0F);
    }

    public static RenderType getPurpleWitch(Identifier locationIn) {
        // TODO(26.2-render): custom purple_witch (purple-witch shader + PURPLE_WITCH_OUTPUT post target).
        return RenderTypes.entityTranslucent(locationIn);
    }

    public static RenderType getWatcherAppearance(Identifier locationIn) {
        // TODO(26.2-render): custom watcher_appearance (entity translucent cull, no lightmap).
        return RenderTypes.entityTranslucent(locationIn);
    }

}
