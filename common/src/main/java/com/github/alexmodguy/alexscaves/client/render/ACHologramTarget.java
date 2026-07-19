package com.github.alexmodguy.alexscaves.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.systems.RenderPass;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector4f;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

/**
 * The hologram's private render target -- the 26.2 replacement for the pre-26.2 HOLOGRAM_OUTPUT.
 *
 * <p>Why this exists at all: AC's hologram was always a TWO stage effect, and every attempt to collapse it into
 * a single per-geometry draw failed in-game, each in its own way.
 * <ul>
 *   <li>additive, no depth write -> every interior and back face sums through the front ("messy");</li>
 *   <li>additive + back-face cull -> STILL interior faces, because a Minecraft model is nested overlapping
 *       cubes whose interiors are <em>front</em>-facing, so culling never touches them;</li>
 *   <li>translucent + depth write -> opaque, and z-fights/flickers on the model's coplanar cubes;</li>
 *   <li>additive + a depth pre-pass testing EQUAL -> correct hologram, but the pre-pass stamps the SHARED
 *       depth buffer, so water and ice drawn afterwards vanish behind the hologram.</li>
 * </ul>
 * 26.2 exposes no stencil ({@code DepthStencilState} is only {@code (CompareOp, writeDepth, bias, bias)}), so
 * there is no way to resolve the model against itself in the shared buffer without damaging the world. It needs
 * its own buffer -- which is exactly what the original did.
 *
 * <p>So: the geometry draws into this target with depth write ON (the original's stage 1, verbatim), resolving
 * against itself in private, and the finished colour is then ADDED over the scene (stage 2). Main's depth is
 * never touched.
 *
 * <p>Modelled on vanilla's own {@code LevelRenderer.entityOutlineTarget}: a plainly-owned TextureTarget created
 * outside the frame graph. That is legal because {@code PreparedRenderType.drawFromBuffer} calls
 * {@code outputTarget.getRenderTarget()} and builds the RenderPass on that target's own texture views -- there
 * is no frame-graph lookup in the binding path, so {@code new OutputTarget(name, supplier)} is enough.
 */
public class ACHologramTarget {

    /** Cleared to fully transparent black each frame: black adds nothing under the additive composite. */
    private static final Vector4f CLEAR_COLOR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);

    @Nullable
    private static RenderTarget target;
    /** True once geometry has been submitted this frame; the composite is skipped otherwise. */
    private static boolean hasContentThisFrame;

    /**
     * Creates the target. Supplied per loader because NeoForge lets any mod turn stencil on for the main target
     * (ConfigureMainRenderTargetEvent), which changes main's depth FORMAT -- and {@link RenderTarget#copyDepthFrom}
     * throws outright if the source and destination depth formats differ. Vanilla/Fabric has no stencil path.
     */
    public interface TargetFactory {
        RenderTarget create(String name, int width, int height);
    }

    @Nullable
    private static TargetFactory factory;

    public static void setFactory(TargetFactory targetFactory) {
        factory = targetFactory;
    }

    /** The OutputTarget AC's hologram render types draw into. Resolved lazily, per draw. */
    public static final Supplier<@Nullable RenderTarget> SUPPLIER = () -> target;

    /**
     * Per-frame setup: size the target to main, clear it, and take main's depth so the hologram is occluded by
     * the world exactly as it would be on screen. Call after the opaque pass and before the translucent one.
     */
    public static void beginFrame() {
        hasContentThisFrame = false;
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (main == null || factory == null) {
            return;
        }
        if (target == null) {
            target = factory.create("AC Hologram", main.width, main.height);
        } else if (target.width != main.width || target.height != main.height) {
            target.resize(main.width, main.height);
        }
        if (target.getColorTexture() == null || target.getDepthTexture() == null) {
            return;
        }
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(target.getColorTexture(), CLEAR_COLOR, target.getDepthTexture(), 0.0);
        // Reversed-Z: the depth buffer clears to 0.0 (the far plane), not 1.0. copyDepthFrom then overwrites it
        // with the world's depth, so hologram fragments behind terrain fail their GREATER_THAN_OR_EQUAL test.
        target.copyDepthFrom(main);
    }

    /** Called by the render types' output target when a hologram is actually drawn. */
    public static void markUsed() {
        hasContentThisFrame = true;
    }

    /**
     * Stage 2: add the finished buffer over the scene. Must run after the level render has completed, so that
     * under Fabulous graphics the transparency chain has already flattened its targets into main.
     */
    public static void composite() {
        if (target == null || !hasContentThisFrame) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        GpuTextureView source = target.getColorTextureView();
        if (main == null || source == null || main.getColorTextureView() == null) {
            return;
        }
        // Not RenderTarget.blitAndBlendToTexture: that hardcodes RenderPipelines.ENTITY_OUTLINE_BLIT, which
        // alpha-blends. The original added its buffer (Citadel blitEffects used SRC_ALPHA/ONE over a buffer whose
        // post pass forced alpha to 1, i.e. a straight add), so this uses AC's own additive blit pipeline.
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "alexscaves hologram composite", main.getColorTextureView(), Optional.empty(),
                null, OptionalDouble.empty())) {
            pass.setPipeline(ACInternalShaders.HOLOGRAM_BLIT);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("InSampler", source, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(3, 1, 0, 0);
        }
        hasContentThisFrame = false;
    }

    public static void close() {
        if (target != null) {
            target.destroyBuffers();
            target = null;
        }
    }
}
