package com.github.alexmodguy.alexscaves.client.render;

import com.mojang.blaze3d.PrimitiveTopology;
import net.minecraft.util.Util;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

// Alex's Caves' custom render types.
//
// 26.2 removed the RenderStateShard / ShaderStateShard / OutputStateShard / CompositeState machinery these were
// built from. A type is now RenderType.create(name, RenderSetup) over a RenderPipeline: the PIPELINE carries
// everything baked at compile time (shader, defines, blend, depth, cull, vertex format, topology) and lives in
// ACInternalShaders, while the SETUP carries what is bound per draw (textures, lightmap/overlay, output target,
// layering, sort-on-upload, outline). Anything that differs only per texture is memoized, as vanilla does.
//
// Every factory below is a real port. The reference is the 1.21.1 source recovered from git (a4415fd1), not the
// 1.20.1 tree -- this port descends from the 1.21.1 branch and several types differ between them.
//
// Two output targets are AC's own private buffers, for effects whose look is a POST pass over the silhouette
// rather than the silhouette itself: HOLOGRAM_OUTPUT (see ACHologramTarget) and the irradiated / purple witch
// pair (see ACPostTarget).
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

    /**
     * The Citadel lightning bolts (magnetron arcs, galena gauntlet hand-to-weapon arc). Vanilla's
     * {@link RenderTypes#lightning()} cannot be used for these, for two reasons that only bite because AC's bolts
     * persist for as long as the effect does rather than flashing for four ticks:
     *
     * <p>Its pipeline writes depth ({@code DepthStencilState.DEFAULT}). Custom geometry on a blending render type
     * is drained in the translucent feature phase, which LevelRenderer#addMainPass runs BEFORE the TRANSLUCENT
     * chunk layer -- so a depth-writing bolt stamps the depth buffer and every water fragment behind it then fails
     * the GREATER_THAN_OR_EQUAL test and is never drawn. Water seen through the bolt simply disappears.
     * {@link ACInternalShaders#ADDITIVE_LIGHT_QUADS} is the same pipeline (same shader, same LIGHTNING blend, same
     * POSITION_COLOR quads, same cull) with depth write off, which is what an additive effect wants anyway.
     *
     * <p>Its setup targets WEATHER_TARGET. That buffer only exists under Fabulous graphics and never has the main
     * depth buffer copied into it, so bolts sent there draw through terrain; on every other graphics setting it
     * falls back to main regardless. Main is therefore both the correct and the only consistent choice.
     */
    private static final RenderType LIGHTNING_BOLT = RenderType.create("lightning_bolt",
            RenderSetup.builder(ACInternalShaders.ADDITIVE_LIGHT_QUADS)
                    .sortOnUpload().createRenderSetup());

    public static RenderType getLightningBolt() {
        return LIGHTNING_BOLT;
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

    /** Both AC post targets, wired the same way HOLOGRAM_OUTPUT is: markUsed() arms the composite. */
    private static final OutputTarget IRRADIATED_OUTPUT = new OutputTarget("alexscaves:irradiated_target", () -> {
        ACPostTarget.IRRADIATED.markUsed();
        return ACPostTarget.IRRADIATED.supplier().get();
    });

    private static final OutputTarget PURPLE_WITCH_OUTPUT = new OutputTarget("alexscaves:purple_witch_target", () -> {
        ACPostTarget.PURPLE_WITCH.markUsed();
        return ACPostTarget.PURPLE_WITCH.supplier().get();
    });

    private static final Function<Identifier, RenderType> GEL = Util.memoize(texture ->
            RenderType.create("ferrouslime_gel", RenderSetup.builder(ACInternalShaders.FERROUSLIME_GEL)
                    .withTexture("Sampler0", texture)
                    .useLightmap().useOverlay().sortOnUpload()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    public static RenderType getGel(Identifier locationIn) {
        return GEL.apply(locationIn);
    }

    private static final Function<Identifier, RenderType> GEL_TRIANGLES = Util.memoize(texture ->
            RenderType.create("ferrouslime_gel_triangles", RenderSetup.builder(ACInternalShaders.FERROUSLIME_GEL_TRIANGLES)
                    .withTexture("Sampler0", texture)
                    .useLightmap().useOverlay()
                    .createRenderSetup()));

    public static RenderType getGelTriangles(Identifier locationIn) {
        return GEL_TRIANGLES.apply(locationIn);
    }

    private static final Function<Identifier, RenderType> RADIATION_GLOW = Util.memoize(texture ->
            RenderType.create("radiation_glow", RenderSetup.builder(ACInternalShaders.IRRADIATED)
                    .withTexture("Sampler0", texture).setOutputTarget(IRRADIATED_OUTPUT)
                    .useLightmap().sortOnUpload()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    public static RenderType getRadiationGlow(Identifier locationIn) {
        return RADIATION_GLOW.apply(locationIn);
    }

    private static final Function<Identifier, RenderType> BLUE_RADIATION_GLOW = Util.memoize(texture ->
            RenderType.create("blue_radiation_glow", RenderSetup.builder(ACInternalShaders.BLUE_IRRADIATED)
                    .withTexture("Sampler0", texture).setOutputTarget(IRRADIATED_OUTPUT)
                    .useLightmap().sortOnUpload()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    public static RenderType getBlueRadiationGlow(Identifier locationIn) {
        return BLUE_RADIATION_GLOW.apply(locationIn);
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

    /** The cave book's model: flat, unshaded, exactly as authored. See ACInternalShaders.BOOK_MODEL. */
    private static final Function<Identifier, RenderType> BOOK_MODEL = Util.memoize(texture ->
            RenderType.create("book_model",
                    RenderSetup.builder(ACInternalShaders.BOOK_MODEL)
                            .withTexture("Sampler0", texture)
                            .useLightmap().useOverlay().sortOnUpload()
                            .createRenderSetup()));

    public static RenderType getBookModel(Identifier texture) {
        return BOOK_MODEL.apply(texture);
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

    private static final Function<Identifier, RenderType> BOOK_WIDGET_SEPIA = Util.memoize(texture ->
            RenderType.create("book_widget", RenderSetup.builder(ACInternalShaders.SEPIA)
                    .withTexture("Sampler0", texture)
                    .useLightmap().useOverlay()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    /** Outside the book this was always plain entity translucent, as pre-26.2. */
    public static RenderType getBookWidget(Identifier locationIn, boolean sepia) {
        return sepia ? BOOK_WIDGET_SEPIA.apply(locationIn) : RenderTypes.entityTranslucent(locationIn);
    }

    private static final Function<Identifier, RenderType> BUBBLED_CULL = Util.memoize(texture ->
            RenderType.create("bubbled_cull", RenderSetup.builder(ACInternalShaders.BUBBLED_CULL)
                    .withTexture("Sampler0", texture).setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .useLightmap().useOverlay().sortOnUpload()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    public static RenderType getBubbledCull(Identifier locationIn) {
        return BUBBLED_CULL.apply(locationIn);
    }

    private static final Function<Identifier, RenderType> BUBBLED_NO_CULL = Util.memoize(texture ->
            RenderType.create("bubbled_no_cull", RenderSetup.builder(ACInternalShaders.BUBBLED_NO_CULL)
                    .withTexture("Sampler0", texture).setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .useLightmap().useOverlay()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    public static RenderType getBubbledNoCull(Identifier locationIn) {
        return BUBBLED_NO_CULL.apply(locationIn);
    }

    /**
     * The raygun ray and the tremorzilla beam are the energy swirl again, but with a choice of output: into the
     * irradiated buffer when the radiation glow is on (so the beam grows an aura), or straight to the item-entity
     * target when it is off. Both callers are live: RaygunRenderHelper#renderRay and TremorzillaRenderer#renderBeam.
     * Picking the irradiated variant is now also what ARMS the glow composite -- ACPostTarget skips a frame in
     * which nothing was drawn into its buffer -- so the boolean is not just a colour choice.
     */
    private static final Function<Identifier, RenderType> RAYGUN_RAY = Util.memoize(texture ->
            energySwirlBeam("raygun_ray", ACInternalShaders.ENERGY_SWIRL_TRANSLUCENT_TRIANGLES, texture, false));

    private static final Function<Identifier, RenderType> RAYGUN_RAY_IRRADIATED = Util.memoize(texture ->
            energySwirlBeam("raygun_ray", ACInternalShaders.ENERGY_SWIRL_TRANSLUCENT_TRIANGLES, texture, true));

    public static RenderType getRaygunRay(Identifier locationIn, boolean irradiated) {
        return (irradiated ? RAYGUN_RAY_IRRADIATED : RAYGUN_RAY).apply(locationIn);
    }

    private static final Function<Identifier, RenderType> TREMORZILLA_BEAM = Util.memoize(texture ->
            energySwirlBeam("tremorzilla_beam", ACInternalShaders.ENERGY_SWIRL_TRANSLUCENT, texture, false));

    private static final Function<Identifier, RenderType> TREMORZILLA_BEAM_IRRADIATED = Util.memoize(texture ->
            energySwirlBeam("tremorzilla_beam", ACInternalShaders.ENERGY_SWIRL_TRANSLUCENT, texture, true));

    public static RenderType getTremorzillaBeam(Identifier locationIn, boolean irradiated) {
        return (irradiated ? TREMORZILLA_BEAM_IRRADIATED : TREMORZILLA_BEAM).apply(locationIn);
    }

    private static RenderType energySwirlBeam(String name, com.mojang.blaze3d.pipeline.RenderPipeline pipeline,
                                              Identifier texture, boolean irradiated) {
        RenderSetup.RenderSetupBuilder builder = RenderSetup.builder(pipeline)
                .withTexture("Sampler0", texture)
                .setOutputTarget(irradiated ? IRRADIATED_OUTPUT : OutputTarget.ITEM_ENTITY_TARGET)
                .useLightmap();
        // sortOnUpload is only legal on a QUADS topology now. StagedVertexBuffer#appendDraw throws
        // "Cannot sort draw with TRIANGLES" outright, where pre-26.2 the flag was simply ignored for a
        // non-quad mode -- so the raygun ray (two crossed triangles) carried it harmlessly then and would
        // take the whole frame down with it now. The tremorzilla beam is QUADS and keeps it.
        if (pipeline.getPrimitiveTopology() == PrimitiveTopology.QUADS) {
            builder.sortOnUpload();
        }
        return RenderType.create(name, builder.createRenderSetup());
    }

    private static final Function<Identifier, RenderType> PURPLE_WITCH = Util.memoize(texture ->
            RenderType.create("purple_witch", RenderSetup.builder(ACInternalShaders.PURPLE_WITCH)
                    .withTexture("Sampler0", texture).setOutputTarget(PURPLE_WITCH_OUTPUT)
                    .sortOnUpload().createRenderSetup()));

    public static RenderType getPurpleWitch(Identifier locationIn) {
        return PURPLE_WITCH.apply(locationIn);
    }

    public static RenderType getWatcherAppearance(Identifier locationIn) {
        return ENTITY_TRANSLUCENT_UNLIT.apply(locationIn);
    }

}
