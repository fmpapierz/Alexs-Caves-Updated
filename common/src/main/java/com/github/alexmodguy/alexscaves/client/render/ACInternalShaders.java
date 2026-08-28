package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.List;

// Every custom render pipeline Alex's Caves draws with.
//
// 26.2 removed net.minecraft.client.renderer.ShaderInstance and the whole RenderStateShard machinery the pre-26.2
// types were built from; a mod shader is now a com.mojang.blaze3d.pipeline.RenderPipeline paired with a
// RenderSetup (see ACRenderTypes). Pipelines are eager static finals -- a pipeline is an immutable description,
// and compilation happens in ShaderManager, lazily on first draw -- and every one of them is listed in
// getPipelines(), which NeoForge registers via RegisterRenderPipelinesEvent and Fabric via the access-widened
// RenderPipelines.register. That registration only adds them to the precompile list, which is the point: a broken
// shader then fails at resource load rather than mid-frame.
//
// Three things bite repeatedly when porting one of these:
//   * REVERSED-Z. Depth compares are GREATER_THAN_OR_EQUAL; a carried-over LEQUAL fails every fragment and the
//     draw vanishes while still compiling.
//   * ADDITIVE vs TRANSLUCENT. Geometry whose vertices already fade to alpha 0 wants additive; geometry whose
//     alpha is an opacity wants translucent. Getting this backwards is silent and was the single most common
//     defect in the stand-ins these replaced.
//   * vanilla's pipeline SNIPPETS (MATRICES_FOG_SNIPPET, ENTITY_SNIPPET, ...) are private on the real classpath
//     whatever the decompiled reference shows, so the bind group layouts they contribute are spelled out here.
public class ACInternalShaders {

    // Both hologram pipelines bake the old shaders/program/hologram.fsh post pass into the geometry's own
    // fragment shader (see assets/alexscaves/shaders/core/hologram.fsh).
    //
    // The old effect was TWO stages:
    //   1. geometry -> the private HOLOGRAM_OUTPUT buffer, TRANSLUCENT_TRANSPARENCY + COLOR_DEPTH_WRITE. The
    //      depth write is what made that buffer end up holding only the model's NEAREST surface.
    //   2. Citadel's blitEffects then ADDED that finished buffer over the scene (SRC_ALPHA, ONE), at full
    //      strength (the post pass forced alpha to 1).
    // So what actually reached the screen was ADDITIVE -- that glow IS the original's transparency, and it is
    // also why the original washed out in daylight. This pipeline therefore reproduces stage 2's blend, which
    // is the one the eye sees.
    //
    // The single deviation is withCull(true) (the original was NO_CULL). A bake has no buffer in which to
    // resolve the model against itself, so additive over an un-culled model sums every back and interior face
    // straight through the front -- observed in-game on a Warden: "seeing interior block faces ... very messy".
    // Culling the back faces is the cheap stand-in for what stage 1's depth write did. It is not exact: on
    // concave/overlapping geometry (limbs crossing the torso) two near-facing surfaces still both add.
    // Reproducing stage 1 properly needs the custom-target route (render to an own buffer, resolve there, add
    // the buffer) -- see REMAINING_WORK.md. Depth write stays OFF: writing depth here z-fights the model's own
    // coplanar cubes and flickers, and it would also stamp the hologram into main's depth buffer, which the
    // original never did (it only wrote depth into its private target).
    public static final RenderPipeline HOLOGRAM = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/hologram"))
            .withVertexShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "core/hologram"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "core/hologram"))
            .withShaderDefine("TEXTURED")
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            // Stage 1, verbatim: TRANSLUCENT_TRANSPARENCY + NO_CULL + COLOR_DEPTH_WRITE. Drawn into AC's own
            // buffer (see ACRenderTypes.HOLOGRAM_OUTPUT / ACHologramTarget), the depth write resolves the model
            // against ITSELF in private -- which is the whole point, and is why no cull is needed and why
            // main's depth is never touched.
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            // 26.2 is reversed-Z (near = 1.0): every vanilla pipeline tests GREATER_THAN_OR_EQUAL and none
            // uses LESS_THAN_OR_EQUAL. The pre-26.2 types' LEQUAL_DEPTH_TEST does NOT carry over -- inverted,
            // it fails every fragment and the draw silently vanishes while still compiling.
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
            .build();

    /**
     * Stage 2: adds AC's finished hologram buffer over the scene, as Citadel's blitEffects did.
     * <p>
     * Mirrors vanilla's ENTITY_OUTLINE_BLIT (screenquad + core/blit_screen + IN_SAMPLER), but ADDITIVE rather
     * than alpha-blended -- the old blit was SRC_ALPHA/ONE over a buffer whose post pass forced alpha to 1,
     * i.e. a straight add of the buffer's colour. Cleared regions of the buffer are black and so add nothing.
     * <p>
     * Deliberately has NO depth state at all: with depthStencilState null, GlCommandEncoder.applyPipelineState
     * takes its else branch and does _disableDepthTest() + _depthMask(false), so a full-screen composite cannot
     * stamp main's depth buffer. That is what keeps water and ice intact behind the hologram.
     */
    public static final RenderPipeline HOLOGRAM_BLIT = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/hologram_blit"))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/blit_screen"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
            .withColorTargetState(new ColorTargetState(java.util.Optional.of(BlendFunction.ADDITIVE),
                    GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_ALL))
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build();

    // The projector's light pad + cone. Unlike HOLOGRAM above this stays ADDITIVE, deliberately: it is a light
    // beam, it is a single flat quad each (so it has no interior to self-occlude and needs no depth write), and
    // its vertices already carry the fade (alpha 0.9 at the origin -> 0 at the far corners). Drawn translucent
    // it would be a near-opaque white triangle hanging in the air; additive is the better stand-in for the
    // additive blit the bake cannot reproduce. Confirmed by eye.
    public static final RenderPipeline HOLOGRAM_LIGHTS = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/hologram_lights"))
            .withVertexShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "core/hologram"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "core/hologram"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(true)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            // 26.2 is reversed-Z (near = 1.0): every vanilla pipeline tests GREATER_THAN_OR_EQUAL and none
            // uses LESS_THAN_OR_EQUAL. The pre-26.2 types' LEQUAL_DEPTH_TEST does NOT carry over -- inverted,
            // it fails every fragment and the draw silently vanishes while still compiling.
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    // Re-tints the dinosaur spirit to a single ember colour (see core/red_ghost.fsh). Per-geometry only, so it
    // bakes with no post chain. Mirrors the old getRedGhost shard-for-shard: NO_CULL, EYES_ALPHA_TRANSPARENCY,
    // COLOR_DEPTH_WRITE (depth write stays ON here, unlike the hologram), OVERLAY, and NO lightmap -- the old
    // type never set a lightmap shard and the original fragment shader never sampled one.
    //
    // LIGHTING is bound because the vertex shader needs Light0/Light1_Direction for minecraft_mix_light: the
    // pre-26.2 red_ghost had no vertex shader of its own and inherited vanilla's emissive one. See red_ghost.vsh.
    public static final RenderPipeline RED_GHOST = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/red_ghost"))
            .withVertexShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "core/red_ghost"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "core/red_ghost"))
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withBindGroupLayout(BindGroupLayouts.LIGHTING)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
            // TRANSLUCENT, not additive. The two pre-26.2 sources CONFLICT and cannot be resolved from the
            // artifacts available here (there is no mojmap 1.20 jar on this machine):
            //   * rendertype_red_ghost.json declared "blend" {srcrgb: srcalpha, dstrgb: 1-srcalpha} => TRANSLUCENT
            //   * getRedGhost's RenderType set EYES_ALPHA_TRANSPARENCY (SRC_ALPHA, ONE, ...)         => ADDITIVE
            // 1.20's ShaderInstance.apply() applied the json's BlendMode AFTER the RenderType's transparency
            // shard, which would make the json win (i.e. the original was translucent all along) -- but
            // BlendMode.apply() short-circuits on a static lastApplied, so that is NOT asserted here.
            // What is certain is that additive cannot be made to look right on this model: its overlapping
            // cubes interpenetrate, so with depth write ON the far->near centroid sort is wrong along the
            // intersection lines and quads get depth-rejected there (hard seams), and with depth write OFF
            // every layer simply sums (blotchy, form-less). Both were rejected on sight. Translucent has
            // neither failure and was confirmed by eye as the better-looking result.
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            // Reversed-Z: see the note on HOLOGRAM. The old type's LEQUAL_DEPTH_TEST is GREATER_THAN_OR_EQUAL here.
            // Depth write is ON, as COLOR_DEPTH_WRITE was: RenderSetup.sortOnUpload() IS still honoured on the
            // submitCustomGeometry path (RenderTypeFeatureRenderer sorts far->near via
            // RenderSystem.getProjectionType().vertexSorting()), so the old sorted-translucent behaviour carries over.
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
            .build();

    // ------------------------------------------------------------------------------------------------------
    // Light quads: POSITION_COLOR geometry AC builds by hand (cones, beams, shine planes). Both are vanilla's
    // LIGHTNING pipeline with one thing changed, so both reuse vanilla's core/rendertype_lightning shader.
    // ------------------------------------------------------------------------------------------------------

    /**
     * Additive light quads: the submarine floodlight cone, the siren light's shine cones, the ambersol's shine,
     * and the Citadel lightning bolts (see {@link ACRenderTypes#getLightningBolt()}).
     *
     * <p>Every one of these is a flat fan whose vertices already carry the fade (opaque at the source, alpha 0 at
     * the far corners), which is why the pre-26.2 types set EYES_ALPHA_TRANSPARENCY -- SRC_ALPHA/ONE, i.e. exactly
     * {@link BlendFunction#LIGHTNING}. Drawn translucent instead they read as near-opaque white triangles.
     *
     * <p>The one deviation is depth write, off here where the pre-26.2 types left it on: under an additive blend
     * the alpha-0 far end contributes no colour but would still stamp depth, turning each beam into an invisible
     * occluder for the bubbles and particles drawn after it.
     *
     * <p>{@code submarine_lights} alone was TRANSLUCENT_TRANSPARENCY pre-26.2; it is drawn additive here for the
     * reason above, which is a deliberate deviation. {@code nucleeper_lights} and {@code ambersol_shine} were
     * already additive, so for them this is a faithful port.
     *
     * <p>Reversed-Z, hence GREATER_THAN_OR_EQUAL.
     */
    public static final RenderPipeline ADDITIVE_LIGHT_QUADS = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/additive_light_quads"))
            .withVertexShader(Identifier.withDefaultNamespace("core/rendertype_lightning"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/rendertype_lightning"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(true)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    /**
     * Translucent light quads: the conversion crucible's item beam, the only AC POSITION_COLOR type that really
     * was TRANSLUCENT_TRANSPARENCY.
     *
     * <p>That distinction is the whole point. The beam's alpha is driven by the crucible's pulse, and under the
     * additive stand-in a low pulse multiplies the colour toward black against the world behind it -- so the
     * shell did not fade out, it stopped being able to brighten anything and vanished in one step. Translucent
     * interpolates toward the background instead, which is the fade the original had.
     *
     * <p>Depth write stays on, as pre-26.2: this is a solid-looking shell, not a fading beam, so it should
     * occlude what is behind it.
     */
    public static final RenderPipeline TRANSLUCENT_LIGHT_QUADS = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/translucent_light_quads"))
            .withVertexShader(Identifier.withDefaultNamespace("core/rendertype_lightning"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/rendertype_lightning"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(true)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    // ------------------------------------------------------------------------------------------------------
    // Entity-format types. All of these are vanilla's core/entity mega-shader driven by #defines, so none of
    // them needs GLSL of its own -- only the pipeline STATE differs from the closest vanilla pipeline, which is
    // exactly what the stand-ins got wrong.
    // ------------------------------------------------------------------------------------------------------

    /**
     * The pre-26.2 {@code eye_alpha} type: a glow decal laid exactly over an already-drawn model surface. Used by
     * the nuclear furnace's glow, the raygun, the galena gauntlet, the resistor shield, the submarine's buttons
     * and about a dozen entity glow layers.
     *
     * <p>Two things separate it from vanilla's EYES, and the stand-in had neither:
     * <ul>
     *   <li>the blend is SRC_ALPHA/ONE (={@link BlendFunction#LIGHTNING}), not TRANSLUCENT. Vanilla's own eyes
     *       type was additive too before 26.2; 26.2 changed vanilla's, not AC's intent. Additive is what makes a
     *       glow add light to the surface rather than replace its colour;</li>
     *   <li>the depth test is EQUAL. That is what pins the decal to the surface it belongs to: it draws only
     *       where the depth already in the buffer is the model's own, so it cannot bleed onto anything in front
     *       of or behind the model. Vanilla uses the same idiom for armour decals (ARMOR_DECAL_CUTOUT_NO_CULL).
     *       EQUAL is direction-agnostic, so reversed-Z does not affect it -- but it does require the base pass to
     *       have drawn and written depth first, which for every AC caller it has.</li>
     * </ul>
     * Depth write cannot matter under an EQUAL test (it would write back the value it just matched) and is off,
     * matching vanilla's decal pipeline. NO_CULL as pre-26.2.
     */
    public static final RenderPipeline EYES_ALPHA = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/eyes_alpha"))
            .withVertexShader(Identifier.withDefaultNamespace("core/entity"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/entity"))
            // Vanilla builds its entity pipelines from RenderPipelines.MATRICES_FOG_SNIPPET, which is private, so
            // the layouts it contributes (GLOBALS + MATRICES_PROJECTION + FOG) are spelled out here instead.
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.EQUAL, false))
            .build();

    /**
     * Vanilla's ENERGY_SWIRL with a translucent blend: the tesla bulb's orb, the conversion crucible's liquid,
     * hexagons and overlay, the rainbow, the void-being cloud, particle trails and the tremorzilla beam.
     *
     * <p>Every one of those AC types set TRANSLUCENT_TRANSPARENCY on top of the energy-swirl shader, and every
     * one of them fell back to the stock {@code RenderTypes.energySwirl}, which is ADDITIVE. That is the single
     * reason these effects all read brighter and washed out than they should.
     *
     * <p>Their {@code setLightmapState(LIGHTMAP)} was already inert pre-26.2 -- the energy-swirl shader is
     * emissive and never sampled Sampler2 -- so the defines here are vanilla's ENERGY_SWIRL verbatim. The
     * lightmap and overlay bindings are still declared on the render types, exactly as vanilla's own
     * energySwirl does, so that the sampler set matches what callers expect.
     */
    public static final RenderPipeline ENERGY_SWIRL_TRANSLUCENT = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/energy_swirl_translucent"))
            .withVertexShader(Identifier.withDefaultNamespace("core/entity"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/entity"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("APPLY_TEXTURE_MATRIX")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    /** {@link #ENERGY_SWIRL_TRANSLUCENT} as TRIANGLES, for the raygun ray -- the one caller that builds a fan. */
    public static final RenderPipeline ENERGY_SWIRL_TRANSLUCENT_TRIANGLES = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/energy_swirl_translucent_triangles"))
            .withVertexShader(Identifier.withDefaultNamespace("core/entity"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/entity"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("APPLY_TEXTURE_MATRIX")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    /**
     * Unlit translucent entity geometry that still writes depth: the {@code ghostly} type (notor, floater,
     * gossamer worm, deep one glow) and {@code watcher_appearance}.
     *
     * <p>Those two arrived at the same place from opposite directions. {@code ghostly} used the entity translucent
     * EMISSIVE shader, which deliberately ignores the lightmap. {@code watcher_appearance} used the entity
     * translucent CULL shader -- which does sample a lightmap -- but set NO_LIGHTMAP, so nothing was bound and it
     * sampled nothing. Either way the result is unlit, so one emissive pipeline serves both.
     *
     * <p>The only difference from vanilla's ENTITY_TRANSLUCENT_EMISSIVE is depth write, which vanilla turned off
     * in 26.2 and both AC types had on (COLOR_DEPTH_WRITE). Kept on: these are solid-bodied ghosts that should
     * occlude each other, not stacked glow sheets.
     */
    public static final RenderPipeline ENTITY_TRANSLUCENT_UNLIT = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/entity_translucent_unlit"))
            .withVertexShader(Identifier.withDefaultNamespace("core/entity"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/entity"))
            // RenderPipelines.ENTITY_EMISSIVE_SNIPPET spelled out (it is private): GLOBALS + MATRICES_PROJECTION
            // + FOG + LIGHTING, core/entity, SAMPLER0, EMISSIVE, ENTITY/QUADS, default depth.
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withBindGroupLayout(BindGroupLayouts.LIGHTING)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .withShaderDefine("PER_FACE_LIGHTING")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    /**
     * The cave book's model, drawn flat. This is the pre-26.2 {@code NeoForgeRenderTypes.getUnlitTranslucent}:
     * the texture exactly as authored, with no shading of any kind.
     *
     * <p>It cannot reuse {@link #ENTITY_TRANSLUCENT_UNLIT}, despite the name: that one declares
     * {@code PER_FACE_LIGHTING}, so it still shades each face by its normal direction. The book is drawn inside
     * the picture-in-picture pass, whose base transform scales depth by the GUI scale — a non-uniform scale that
     * skews the normal matrix — so ANY normal-dependent shading is wrong there by construction. EMISSIVE plus
     * NO_CARDINAL_LIGHTING removes both the lightmap and the face shading, which is what a book in a GUI wants.</p>
     */
    public static final RenderPipeline BOOK_MODEL = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/book_model"))
            .withVertexShader(Identifier.withDefaultNamespace("core/entity"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/entity"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withBindGroupLayout(BindGroupLayouts.LIGHTING)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    /**
     * The submarine's water mask: vanilla's WATER_MASK (depth-only, colour write mask 0) with culling off, which
     * is the one thing the pre-26.2 {@code submarine_mask} changed. The submarine's mask geometry is a hull the
     * camera sits inside, so back faces have to survive or the mask has a hole exactly where it is needed.
     */
    public static final RenderPipeline SUBMARINE_MASK = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/submarine_mask"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withVertexShader(Identifier.withDefaultNamespace("core/rendertype_water_mask"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/rendertype_water_mask"))
            .withColorTargetState(new ColorTargetState(java.util.Optional.of(BlendFunction.TRANSLUCENT),
                    GpuFormat.RGBA8_UNORM, 0))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    // ------------------------------------------------------------------------------------------------------
    // AC's own GLSL. Everything above reuses a vanilla shader; these six do not.
    // ------------------------------------------------------------------------------------------------------

    /**
     * Ferrouslime's gel, and the same thing as TRIANGLES for its procedural blob geometry.
     *
     * <p>Only the VERTEX stage is AC's: {@code core/gel.vsh} crawls each vertex along a sine of its own position
     * and is otherwise vanilla's {@code core/entity.vsh} for this exact define set, so the fragment stage is
     * vanilla's {@code core/entity.fsh} unchanged. Pairing a mod vertex shader with a vanilla fragment shader is
     * legal and vanilla does it too (HOLOGRAM_BLIT), but it does mean the two must agree about the defines --
     * hence no PER_FACE_LIGHTING, no EMISSIVE and no NO_OVERLAY here, matching what core/gel.vsh emits.
     */
    public static final RenderPipeline FERROUSLIME_GEL = wobblingEntity("ferrouslime_gel", "core/gel", PrimitiveTopology.QUADS);

    /** {@link #FERROUSLIME_GEL} as TRIANGLES: the pre-26.2 ferrouslime_gel_triangles type. */
    public static final RenderPipeline FERROUSLIME_GEL_TRIANGLES = wobblingEntity("ferrouslime_gel_triangles", "core/gel", PrimitiveTopology.TRIANGLES);

    /**
     * The bubbled types, for the water bolt and things seen through disturbed water. Same construction as
     * {@link #FERROUSLIME_GEL} with a different wobble; cull is the only difference between the two variants,
     * and depth write is off (the pre-26.2 types set COLOR_WRITE, i.e. colour but not depth).
     */
    public static final RenderPipeline BUBBLED_CULL = bubbled("bubbled_cull", true);

    /** {@link #BUBBLED_CULL} with back faces kept. */
    public static final RenderPipeline BUBBLED_NO_CULL = bubbled("bubbled_no_cull", false);

    private static RenderPipeline wobblingEntity(String name, String vertexShader, PrimitiveTopology topology) {
        return wobblingEntity(name, vertexShader, topology, true, true);
    }

    private static RenderPipeline bubbled(String name, boolean cull) {
        return wobblingEntity(name, "core/bubbled", PrimitiveTopology.QUADS, cull, false);
    }

    private static RenderPipeline wobblingEntity(String name, String vertexShader, PrimitiveTopology topology,
                                                 boolean cull, boolean writeDepth) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/" + name))
                .withVertexShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, vertexShader))
                .withFragmentShader(Identifier.withDefaultNamespace("core/entity"))
                .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.LIGHTING)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withCull(cull)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(topology)
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, writeDepth))
                .build();
    }

    /**
     * The cave book's sepia print. Both stages are AC's, but neither is exotic: {@code core/unlit_tint.vsh}
     * strips lighting and {@code core/sepia.fsh} applies a colour matrix.
     */
    public static final RenderPipeline SEPIA = unlitTint("sepia", "core/sepia", BlendFunction.TRANSLUCENT, null);

    /**
     * The radiation glow, and its blue variant, which differ only by a shader define.
     *
     * <p>These draw into AC's private irradiated buffer rather than straight to the screen -- see
     * {@link ACPostTarget} -- because the effect is the BLUR of the silhouette, not the silhouette. Drawn to main
     * they would be flat green cut-outs of the mob.
     */
    public static final RenderPipeline IRRADIATED = unlitTint("irradiated", "core/irradiated", BlendFunction.TRANSLUCENT, null);

    /** {@link #IRRADIATED} in cyan; one define apart. */
    public static final RenderPipeline BLUE_IRRADIATED = unlitTint("blue_irradiated", "core/irradiated", BlendFunction.TRANSLUCENT, "BLUE_IRRADIATED");

    /**
     * Licowitch's possession halo. Additive (the pre-26.2 type set LIGHTNING_TRANSPARENCY, SRC_ALPHA/ONE), into
     * AC's private purple-witch buffer.
     *
     * <p>The vertex format is ENTITY, not the POSITION_COLOR_TEX_LIGHTMAP the 1.21.1 type declared. That
     * declaration did not match what either caller actually writes -- LicowitchRenderer goes through submitModel
     * and SugarStaffHexRenderer emits position/colour/uv/overlay/light/normal, both entity-format -- and 26.2
     * builds the vertex buffer from the pipeline's declared format, so the mismatch is no longer survivable.
     */
    public static final RenderPipeline PURPLE_WITCH = unlitTint("purple_witch", "core/purple_witch", BlendFunction.LIGHTNING, null);

    private static RenderPipeline unlitTint(String name, String fragmentShader, BlendFunction blend, @Nullable String define) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/" + name))
                .withVertexShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "core/unlit_tint"))
                .withFragmentShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, fragmentShader))
                .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withColorTargetState(new ColorTargetState(blend))
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(DepthStencilState.DEFAULT);
        if (define != null) {
            builder.withShaderDefine(define);
        }
        return builder.build();
    }

    /**
     * Adds a finished {@link ACPostTarget} buffer over the scene. Identical to {@link #HOLOGRAM_BLIT} -- see there
     * for why the composite is additive and why it deliberately carries no depth state at all -- but kept
     * separate so the two have distinct pipeline identities.
     */
    public static final RenderPipeline POST_TARGET_BLIT = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/post_target_blit"))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(Identifier.withDefaultNamespace("core/blit_screen"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
            .withColorTargetState(new ColorTargetState(java.util.Optional.of(BlendFunction.ADDITIVE),
                    GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_ALL))
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build();

    /**
     * The separable blur AC's post chains run over their own buffers, one pipeline per axis per radius.
     *
     * <p>Vanilla's own {@code post/box_blur} is unusable from a mod: it takes its axis and radius from a
     * BlurConfig UBO and its texture size from a SamplerInfo UBO, and neither has a BindGroupLayout constant to
     * bind against -- only vanilla's PostChain fills them in. {@code post/ac_blur.fsh} is that shader with both
     * blocks replaced by compile-time defines and a {@code textureSize()}, which is what makes these four
     * fixed-configuration pipelines necessary. Radius 32 is the irradiated chain's, 12 the purple witch's.
     */
    public static final RenderPipeline BLUR_32_HORIZONTAL = blur("blur_32_horizontal", 32.0F, false);

    public static final RenderPipeline BLUR_32_VERTICAL = blur("blur_32_vertical", 32.0F, true);

    public static final RenderPipeline BLUR_12_HORIZONTAL = blur("blur_12_horizontal", 12.0F, false);

    public static final RenderPipeline BLUR_12_VERTICAL = blur("blur_12_vertical", 12.0F, true);

    private static RenderPipeline blur(String name, float radius, boolean vertical) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
                .withFragmentShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "post/ac_blur"))
                .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
                .withShaderDefine("BLUR_RADIUS", radius)
                .withColorTargetState(new ColorTargetState(java.util.Optional.empty(),
                        GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_ALL))
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
        if (vertical) {
            builder.withShaderDefine("BLUR_VERTICAL");
        }
        return builder.build();
    }

    /**
     * The irradiated chain's final wobble, which is what makes the aura shimmer instead of sitting still.
     * {@code post/bumpy.fsh} needs GLOBALS for GameTime.
     */
    public static final RenderPipeline POST_TARGET_BUMPY = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "pipeline/post_target_bumpy"))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "post/bumpy"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
            .withColorTargetState(new ColorTargetState(java.util.Optional.empty(),
                    GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_ALL))
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build();

    /** Every ported AC pipeline, for loader-specific registration (registration only adds them to the
     * precompile list so a broken shader fails loudly at resource load instead of mid-frame). */
    public static List<RenderPipeline> getPipelines() {
        return List.of(HOLOGRAM, HOLOGRAM_BLIT, HOLOGRAM_LIGHTS, RED_GHOST,
                ADDITIVE_LIGHT_QUADS, TRANSLUCENT_LIGHT_QUADS, EYES_ALPHA,
                ENERGY_SWIRL_TRANSLUCENT, ENERGY_SWIRL_TRANSLUCENT_TRIANGLES,
                ENTITY_TRANSLUCENT_UNLIT, BOOK_MODEL, SUBMARINE_MASK,
                FERROUSLIME_GEL, FERROUSLIME_GEL_TRIANGLES, BUBBLED_CULL, BUBBLED_NO_CULL,
                SEPIA, IRRADIATED, BLUE_IRRADIATED, PURPLE_WITCH,
                POST_TARGET_BLIT, POST_TARGET_BUMPY,
                BLUR_32_HORIZONTAL, BLUR_32_VERTICAL, BLUR_12_HORIZONTAL, BLUR_12_VERTICAL);
    }

}
