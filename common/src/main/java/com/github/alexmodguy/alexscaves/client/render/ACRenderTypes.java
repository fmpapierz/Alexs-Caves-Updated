package com.github.alexmodguy.alexscaves.client.render;

import net.minecraft.util.Util;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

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

    // The 26.2 replacement for the pre-26.2 HOLOGRAM_OUTPUT shard. OutputTarget takes an arbitrary supplier and
    // PreparedRenderType.drawFromBuffer binds whatever it returns directly -- no frame-graph registration is
    // involved -- so this is all it takes to send these draws into AC's private buffer instead of main.
    // markUsed() arms the composite: no hologram drawn, no blit.
    private static final OutputTarget HOLOGRAM_OUTPUT = new OutputTarget("alexscaves:hologram_target", () -> {
        ACHologramTarget.markUsed();
        return ACHologramTarget.SUPPLIER.get();
    });

    // Both hologram types draw into AC's private buffer (HOLOGRAM_OUTPUT), which ACHologramTarget then adds
    // over the scene -- the pre-26.2 two-stage effect, restored.
    private static final RenderType HOLOGRAM_LIGHTS = RenderType.create("hologram_lights",
            RenderSetup.builder(ACInternalShaders.HOLOGRAM_LIGHTS).setOutputTarget(HOLOGRAM_OUTPUT)
                    .sortOnUpload().createRenderSetup());

    private static final Function<Identifier, RenderType> HOLOGRAM = Util.memoize(texture ->
            RenderType.create("hologram", RenderSetup.builder(ACInternalShaders.HOLOGRAM)
                    .withTexture("Sampler0", texture).setOutputTarget(HOLOGRAM_OUTPUT)
                    .sortOnUpload().createRenderSetup()));

    // Checked by eye 2026-07-15: drawing this geometry with the vanilla stages the pre-26.2 original actually
    // declared (rendertype_hologram.json at 4718f428 was "vertex"/"fragment": "rendertype_lightning") renders a
    // plain, un-effected player model -- confirming AC's hologram rendertype shader did nothing on its own and
    // the entire cyan/scanline/wobble look came from the post chain over HOLOGRAM_OUTPUT. 26.2 cannot run that
    // chain (see REMAINING_WORK.md), which is why the look is baked into the pipeline below instead.
    public static RenderType getHologramLights() {
        return HOLOGRAM_LIGHTS;
    }

    public static RenderType getCrucibleItemBeam() {
        // TODO(26.2-render): custom crucible_item_beam (lightning shader).
        return RenderTypes.lightning();
    }

    // Carries over the pre-26.2 submarine_lights type: POSITION_COLOR/QUADS, cull, no lightmap, sortOnUpload and the
    // item-entity output target. Blend and depth-write deviate - see ACInternalShaders.SUBMARINE_LIGHTS.
    private static final RenderType SUBMARINE_LIGHTS = RenderType.create("submarine_lights",
            RenderSetup.builder(ACInternalShaders.SUBMARINE_LIGHTS).setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .sortOnUpload().createRenderSetup());

    public static RenderType getSubmarineLights() {
        return SUBMARINE_LIGHTS;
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
        return HOLOGRAM.apply(locationIn);
    }

    // No useLightmap(): the pre-26.2 type never set a lightmap shard and its fragment shader never sampled one
    // (it inherited vanilla's *emissive* vertex stage). Binding one washed every face to constant full brightness.
    private static final Function<Identifier, RenderType> RED_GHOST = Util.memoize(texture ->
            RenderType.create("red_ghost", RenderSetup.builder(ACInternalShaders.RED_GHOST)
                    .withTexture("Sampler0", texture).useOverlay().sortOnUpload()
                    .createRenderSetup()));

    public static RenderType getRedGhost(Identifier locationIn) {
        return RED_GHOST.apply(locationIn);
    }

    public static RenderType getCaveMapBackground(Identifier locationIn, boolean showBackground) {
        // Superseded, kept only so nothing re-ports a pipeline that is not needed: pre-26.2 cave_map_background was
        // RenderType.text state-for-state apart from setCullState(NO_CULL : CULL). RenderPipelines.TEXT is that state
        // with culling on, and CaveMapRenderHelper reproduces NO_CULL by emitting the mirrored winding instead.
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
