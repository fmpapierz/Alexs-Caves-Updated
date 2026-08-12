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

// TODO(26.2-render): net.minecraft.client.renderer.ShaderInstance was removed in 26.2. Custom mod shaders are now
// RenderPipelines (com.mojang.blaze3d.pipeline.RenderPipeline). The hologram pair below is the first ported pipeline;
// the remaining fields are still Object stubs awaiting their own port. Ported pipelines are eager static finals
// (a pipeline is an immutable description; compilation happens in ShaderManager / lazily on first draw), registered
// for precompilation on NeoForge via RegisterRenderPipelinesEvent and on Fabric via the access-widened
// RenderPipelines.register, both iterating getPipelines().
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
     * Additive light quads: the submarine floodlight cone, the siren light's shine cones, the ambersol's shine.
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

    /** Every ported AC pipeline, for loader-specific registration (registration only adds them to the
     * precompile list so a broken shader fails loudly at resource load instead of mid-frame). */
    public static List<RenderPipeline> getPipelines() {
        return List.of(HOLOGRAM, HOLOGRAM_BLIT, HOLOGRAM_LIGHTS, RED_GHOST,
                ADDITIVE_LIGHT_QUADS, TRANSLUCENT_LIGHT_QUADS, EYES_ALPHA,
                ENERGY_SWIRL_TRANSLUCENT, ENERGY_SWIRL_TRANSLUCENT_TRIANGLES,
                ENTITY_TRANSLUCENT_UNLIT, SUBMARINE_MASK);
    }

    @Nullable
    private static Object renderTypeFerrouslimeGelShader;
    @Nullable
    private static Object renderTypeIrradiatedShader;
    @Nullable
    private static Object renderTypeBlueIrradiatedShader;
    @Nullable
    private static Object renderTypeBubbledShader;
    @Nullable
    private static Object renderTypeSepiaShader;
    @Nullable
    private static Object renderTypeSepiaOutlineShader;
    @Nullable
    private static Object renderTypePurpleWitchShader;

    @Nullable
    public static Object getRenderTypeFerrouslimeGelShader() {
        return renderTypeFerrouslimeGelShader;
    }

    public static void setRenderTypeFerrouslimeGelShader(Object instance) {
        renderTypeFerrouslimeGelShader = instance;
    }

    @Nullable
    public static Object getRenderTypeIrradiatedShader() {
        return renderTypeIrradiatedShader;
    }

    public static void setRenderTypeIrradiatedShader(Object instance) {
        renderTypeIrradiatedShader = instance;
    }

    @Nullable
    public static Object getRenderTypeBlueIrradiatedShader() {
        return renderTypeBlueIrradiatedShader;
    }

    public static void setRenderTypeBlueIrradiatedShader(Object instance) {
        renderTypeBlueIrradiatedShader = instance;
    }

    @Nullable
    public static Object getRenderTypeBubbledShader() {
        return renderTypeBubbledShader;
    }

    public static void setRenderTypeBubbledShader(Object instance) {
        renderTypeBubbledShader = instance;
    }

    @Nullable
    public static Object getRenderTypeSepiaShader() {
        return renderTypeSepiaShader;
    }

    public static void setRenderTypeSepiaShader(Object instance) {
        renderTypeSepiaShader = instance;
    }

    @Nullable
    public static Object getRenderTypePurpleWitchShader() {
        return renderTypePurpleWitchShader;
    }

    public static void setRenderTypePurpleWitchShader(Object instance) {
        renderTypePurpleWitchShader = instance;
    }

}
