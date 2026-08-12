package com.github.alexmodguy.alexscaves.client.render;

import net.minecraft.util.Util;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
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

    /**
     * The four AC types that are vanilla's energy swirl drawn TRANSLUCENT instead of additive: particle trails,
     * the void-being cloud, the tesla bulb orb and the rainbow. Memoized per texture as vanilla does.
     *
     * <p>{@code useLightmap()}/{@code useOverlay()} are declared for the same reason vanilla's own energySwirl
     * declares them even though its pipeline is EMISSIVE/NO_OVERLAY: the shader ignores the bindings, but the
     * sampler set stays what entity-format callers expect. {@code sortOnUpload} matches vanilla; the offset
     * texture transform is the identity here because every AC caller passed (0, 0).
     */
    private static final Function<Identifier, RenderType> ENERGY_SWIRL_TRANSLUCENT = Util.memoize(texture ->
            RenderType.create("energy_swirl_translucent",
                    RenderSetup.builder(ACInternalShaders.ENERGY_SWIRL_TRANSLUCENT)
                            .withTexture("Sampler0", texture)
                            .useLightmap().useOverlay().sortOnUpload()
                            .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                            .createRenderSetup()));

    /**
     * Unused by any current caller. Its one difference from the others in this family was a blurred (GL_LINEAR)
     * texture; in 26.2 filtering comes from the texture's own sampler unless a RenderSetup supplies an override,
     * so restoring that means a {@code withTexture(name, id, () -> getClampToEdge(LINEAR, true))} of its own.
     * Not worth a separate type until something draws with it again.
     */
    public static RenderType getParticleTrail(Identifier resourceLocation) {
        return ENERGY_SWIRL_TRANSLUCENT.apply(resourceLocation);
    }

    public static RenderType getVoidBeingCloud(Identifier resourceLocation) {
        return ENERGY_SWIRL_TRANSLUCENT.apply(resourceLocation);
    }

    private static final Function<Identifier, RenderType> EYES_ALPHA = Util.memoize(texture ->
            RenderType.create("eye_alpha", RenderSetup.builder(ACInternalShaders.EYES_ALPHA)
                    .withTexture("Sampler0", texture)
                    .useLightmap().useOverlay()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    public static RenderType getEyesAlphaEnabled(Identifier locationIn) {
        return EYES_ALPHA.apply(locationIn);
    }

    // PARTICLES_TARGET is gone in 26.2 -- OutputTarget only offers main, outline, weather and item-entity -- so
    // this lands on main. Under Fabulous graphics the pre-26.2 type would have been composited with the particle
    // layer rather than the main one; nothing else about the draw changes.
    private static final RenderType AMBERSOL_SHINE = RenderType.create("ambersol_shine",
            RenderSetup.builder(ACInternalShaders.ADDITIVE_LIGHT_QUADS)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .sortOnUpload().createRenderSetup());

    public static RenderType getAmbersolShine() {
        return AMBERSOL_SHINE;
    }

    private static final RenderType NUCLEEPER_LIGHTS = RenderType.create("nucleeper_lights",
            RenderSetup.builder(ACInternalShaders.ADDITIVE_LIGHT_QUADS)
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .sortOnUpload().createRenderSetup());

    public static RenderType getNucleeperLights() {
        return NUCLEEPER_LIGHTS;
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

    private static final RenderType CRUCIBLE_ITEM_BEAM = RenderType.create("crucible_item_beam",
            RenderSetup.builder(ACInternalShaders.TRANSLUCENT_LIGHT_QUADS)
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .sortOnUpload().createRenderSetup());

    public static RenderType getCrucibleItemBeam() {
        return CRUCIBLE_ITEM_BEAM;
    }

    // Carries over the pre-26.2 submarine_lights type: POSITION_COLOR/QUADS, cull, no lightmap, sortOnUpload and the
    // item-entity output target. Blend and depth-write deviate - see ACInternalShaders.ADDITIVE_LIGHT_QUADS.
    private static final RenderType SUBMARINE_LIGHTS = RenderType.create("submarine_lights",
            RenderSetup.builder(ACInternalShaders.ADDITIVE_LIGHT_QUADS).setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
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

    private static final RenderType SUBMARINE_MASK = RenderType.create("submarine_mask",
            RenderSetup.builder(ACInternalShaders.SUBMARINE_MASK).createRenderSetup());

    public static RenderType getSubmarineMask() {
        return SUBMARINE_MASK;
    }

    /** See ACInternalShaders.ENTITY_TRANSLUCENT_UNLIT for why ghostly and watcher_appearance share a pipeline. */
    private static final Function<Identifier, RenderType> ENTITY_TRANSLUCENT_UNLIT = Util.memoize(texture ->
            RenderType.create("entity_translucent_unlit",
                    RenderSetup.builder(ACInternalShaders.ENTITY_TRANSLUCENT_UNLIT)
                            .withTexture("Sampler0", texture)
                            .useLightmap().useOverlay().sortOnUpload()
                            .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                            .createRenderSetup()));

    public static RenderType getGhostly(Identifier texture) {
        return ENTITY_TRANSLUCENT_UNLIT.apply(texture);
    }

    public static RenderType getTeslaBulb(Identifier resourceLocation) {
        return ENERGY_SWIRL_TRANSLUCENT.apply(resourceLocation);
    }

    public static RenderType getRainbow(Identifier resourceLocation) {
        return ENERGY_SWIRL_TRANSLUCENT.apply(resourceLocation);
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
        return ENTITY_TRANSLUCENT_UNLIT.apply(locationIn);
    }

}
