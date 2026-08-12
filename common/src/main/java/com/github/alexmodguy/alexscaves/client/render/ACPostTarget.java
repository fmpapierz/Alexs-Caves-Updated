package com.github.alexmodguy.alexscaves.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

/**
 * A private render target with a blur-and-add post chain, for the AC effects whose whole look is the BLUR of a
 * silhouette rather than the silhouette itself: the radiation glow and Licowitch's possession halo.
 *
 * <p>Pre-26.2 these were declared as post JSON ({@code shaders/post/irradiated.json},
 * {@code shaders/post/purple_witch.json}) and run by Citadel's PostEffectRegistry. 26.2's post system cannot
 * express "blur a buffer a mod owns and add it back on top of the scene", so the chain is run by hand here, out
 * of {@link ACInternalShaders#POST_TARGET_BLUR} and {@link ACInternalShaders#POST_TARGET_BLIT}.
 *
 * <p>This generalises {@link ACHologramTarget}, which stays separate: the hologram's chain ends in a colour
 * transform rather than a blur, and its geometry pipeline bakes that transform in. Everything about owning a
 * target -- sizing it to main, clearing it, taking main's depth so the world still occludes the effect, and
 * skipping the whole composite in frames where nothing was drawn -- is the same, and is documented there.
 *
 * <p>Two buffers per effect, not one: a blur pass cannot read the texture it is writing, so the horizontal pass
 * goes target -> scratch and the vertical pass comes back scratch -> target. That is the "swap"/"final" pair the
 * old post JSON declared.
 */
public class ACPostTarget {

    /** Cleared to fully transparent black each frame: black adds nothing under the additive composite. */
    private static final Vector4f CLEAR_COLOR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);

    private static final List<ACPostTarget> ALL = new ArrayList<>();

    /**
     * The radiation glow. Radius 32 and a {@code bumpy} pass after the blur, matching the pre-26.2
     * irradiated.json, which is what makes the aura shimmer rather than sit still.
     */
    public static final ACPostTarget IRRADIATED = new ACPostTarget("AC Irradiated", 32.0F, true);

    /**
     * Licowitch's possession halo. Radius 12, no bumpy pass.
     *
     * <p>The pre-26.2 purple_witch.json opened with an {@code entity_outline} pass, which turned the solid
     * silhouette into just its edge before blurring. That pass reads vanilla's entity-outline machinery, which
     * only ever runs over entities flagged for glowing; reproducing it for an arbitrary buffer would need a
     * sobel pass of its own. Without it the halo is a blurred solid rather than a blurred outline -- brighter
     * through the middle of the model than the original. Left as-is deliberately: it is the closer of the two
     * approximations available without shipping another shader.
     */
    public static final ACPostTarget PURPLE_WITCH = new ACPostTarget("AC Purple Witch", 12.0F, false);

    private final String name;
    private final float blurRadius;
    private final boolean bumpy;

    @Nullable
    private RenderTarget target;
    @Nullable
    private RenderTarget scratch;
    /** True once geometry has been submitted this frame; the composite is skipped otherwise. */
    private boolean hasContentThisFrame;

    private ACPostTarget(String name, float blurRadius, boolean bumpy) {
        this.name = name;
        this.blurRadius = blurRadius;
        this.bumpy = bumpy;
        ALL.add(this);
    }

    /**
     * Supplied per loader for the same reason {@link ACHologramTarget.TargetFactory} is: NeoForge lets any mod
     * turn stencil on for the main target, which changes its depth FORMAT, and {@link RenderTarget#copyDepthFrom}
     * throws outright when the formats differ.
     */
    @Nullable
    private static ACHologramTarget.TargetFactory factory;

    public static void setFactory(ACHologramTarget.TargetFactory targetFactory) {
        factory = targetFactory;
    }

    /** The OutputTarget AC's render types draw into. Resolved lazily, per draw. */
    public Supplier<@Nullable RenderTarget> supplier() {
        return () -> this.target;
    }

    /** Called by the render types' output target when something is actually drawn into this buffer. */
    public void markUsed() {
        this.hasContentThisFrame = true;
    }

    /** Per-frame setup for every AC post target. Call after the opaque pass and before the translucent one. */
    public static void beginFrameAll() {
        for (ACPostTarget postTarget : ALL) {
            postTarget.beginFrame();
        }
    }

    /** Run every AC post chain and add the results over the scene. Call after the level render has completed. */
    public static void compositeAll() {
        for (ACPostTarget postTarget : ALL) {
            postTarget.composite();
        }
    }

    public static void closeAll() {
        for (ACPostTarget postTarget : ALL) {
            postTarget.close();
        }
    }

    private void beginFrame() {
        this.hasContentThisFrame = false;
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (main == null || factory == null) {
            return;
        }
        this.target = resize(this.target, this.name, main);
        this.scratch = resize(this.scratch, this.name + " Swap", main);
        if (this.target == null || this.target.getColorTexture() == null || this.target.getDepthTexture() == null) {
            return;
        }
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(this.target.getColorTexture(), CLEAR_COLOR, this.target.getDepthTexture(), 0.0);
        // Reversed-Z: the depth buffer clears to 0.0 (the far plane), not 1.0. copyDepthFrom then overwrites it
        // with the world's depth, so fragments behind terrain fail their GREATER_THAN_OR_EQUAL test.
        this.target.copyDepthFrom(main);
    }

    @Nullable
    private static RenderTarget resize(@Nullable RenderTarget existing, String name, RenderTarget main) {
        if (existing == null) {
            return factory == null ? null : factory.create(name, main.width, main.height);
        }
        if (existing.width != main.width || existing.height != main.height) {
            existing.resize(main.width, main.height);
        }
        return existing;
    }

    private void composite() {
        if (this.target == null || this.scratch == null || !this.hasContentThisFrame) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (main == null || main.getColorTextureView() == null
                || this.target.getColorTextureView() == null || this.scratch.getColorTextureView() == null) {
            return;
        }

        // The two buffers ping-pong: each pass reads the one the previous pass wrote, because a render pass may
        // not sample the texture it is writing to. `finished` follows whichever buffer currently holds the image.
        pass("blur h", this.scratch, blurPipeline(false), this.target.getColorTextureView(), FilterMode.LINEAR);
        pass("blur v", this.target, blurPipeline(true), this.scratch.getColorTextureView(), FilterMode.LINEAR);
        RenderTarget finished = this.target;
        if (this.bumpy) {
            pass("bumpy", this.scratch, ACInternalShaders.POST_TARGET_BUMPY, this.target.getColorTextureView(), FilterMode.LINEAR);
            finished = this.scratch;
        }
        // Add the finished buffer over the scene. Cleared regions are black and so add nothing.
        pass("composite", main, ACInternalShaders.POST_TARGET_BLIT, finished.getColorTextureView(), FilterMode.NEAREST);

        this.hasContentThisFrame = false;
    }

    private RenderPipeline blurPipeline(boolean vertical) {
        if (this.blurRadius == 32.0F) {
            return vertical ? ACInternalShaders.BLUR_32_VERTICAL : ACInternalShaders.BLUR_32_HORIZONTAL;
        }
        return vertical ? ACInternalShaders.BLUR_12_VERTICAL : ACInternalShaders.BLUR_12_HORIZONTAL;
    }

    private void pass(String label, RenderTarget out, RenderPipeline pipeline, GpuTextureView in, FilterMode filter) {
        GpuTextureView outView = out.getColorTextureView();
        if (outView == null) {
            return;
        }
        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "alexscaves " + this.name + " " + label, outView, Optional.empty(),
                null, OptionalDouble.empty())) {
            renderPass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.bindTexture("InSampler", in, RenderSystem.getSamplerCache().getClampToEdge(filter));
            renderPass.draw(3, 1, 0, 0);
        }
    }

    private void close() {
        if (this.target != null) {
            this.target.destroyBuffers();
            this.target = null;
        }
        if (this.scratch != null) {
            this.scratch.destroyBuffers();
            this.scratch = null;
        }
    }
}
