package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexmodguy.alexscaves.citadel.client.model.basic.BasicEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared helpers for the non-living AC entity renderers (which each have a custom {@code submit} that must
 * re-render its Citadel model into the 26.2 submit pipeline). Citadel models draw via their own
 * {@code render(PoseStack, VertexConsumer, …)} (empty vanilla root), so geometry is submitted through
 * {@code submitCustomGeometry} rather than {@code submitModel}.
 */
public final class ACEntityRenderHelper {
    private ACEntityRenderHelper() {
    }

    /** The source entity stored on the render state by EntityRendererExtractMixin, cast to {@code type}, or null. */
    public static <T extends Entity> T source(EntityRenderState state, Class<T> type) {
        if (state instanceof ACRenderStateSourceEntity src && type.isInstance(src.ac_getSourceEntityRaw())) {
            return type.cast(src.ac_getSourceEntityRaw());
        }
        return null;
    }

    public static float partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    /**
     * The partial tick this render state was extracted with — the replacement for the pre-26.2 {@code
     * partialTicks} argument of {@code render(...)}.
     *
     * <p>Do NOT reach for {@code EntityRenderState.partialTick}: that field is a <b>NeoForge patch</b> and is
     * absent from the vanilla classpath {@code :common} compiles against, so it breaks the Fabric build. It is
     * carried on the AC duck instead, stored by {@code EntityRendererExtractMixin}.</p>
     */
    public static float partialTick(EntityRenderState state) {
        return state instanceof ACRenderStateSourceEntity src ? src.ac_getSourcePartialTickRaw() : partialTick();
    }

    /**
     * Submits one moving-block draw at the current {@code poseStack} (the 26.2 replacement for the old
     * BlockRenderDispatcher.renderSingleBlock in a block-carrying entity renderer, mirroring vanilla
     * FallingBlockRenderer). Only RenderShape.MODEL blocks draw (26.2 dropped ENTITYBLOCK_ANIMATED).
     */
    public static void submitBlock(SubmitNodeCollector col, PoseStack poseStack, BlockState blockState, Entity entity, int outlineColor) {
        if (blockState.getRenderShape() != RenderShape.MODEL) {
            return;
        }
        MovingBlockRenderState movingBlock = new MovingBlockRenderState();
        BlockPos pos = entity.blockPosition();
        movingBlock.randomSeedPos = pos;
        movingBlock.blockPos = pos;
        movingBlock.blockState = blockState;
        if (entity.level() instanceof ClientLevel level) {
            movingBlock.biome = level.getBiome(pos);
            movingBlock.cardinalLighting = level.cardinalLighting();
            movingBlock.lightEngine = level.getLightEngine();
        }
        col.submitMovingBlock(poseStack, movingBlock, outlineColor);
    }

    /** Submits one custom-geometry draw of {@code model} at the current {@code poseStack}. */
    public static void submit(OrderedSubmitNodeCollector col, PoseStack poseStack, RenderType renderType, BasicEntityModel<?> model, int light, int overlay, int color) {
        submit(col, poseStack, renderType, model, light, overlay, color, null, null);
    }

    /**
     * Submits a model draw, running {@code beforeRender} INSIDE the deferred geometry lambda (i.e. immediately
     * before {@code model.render}). This is required whenever the model is a shared static instance that must be
     * posed per-particle: {@code submitCustomGeometry} defers the render, so posing the shared model up-front
     * (before this call) would let every particle's deferred draw see only the LAST particle's pose. Passing the
     * pose/animate step here re-applies it right before each draw, so concurrent particles render correctly.
     */
    public static void submit(OrderedSubmitNodeCollector col, PoseStack poseStack, RenderType renderType, BasicEntityModel<?> model, int light, int overlay, int color, Runnable beforeRender) {
        submit(col, poseStack, renderType, model, light, overlay, color, beforeRender, null);
    }

    /**
     * As above, but also runs {@code afterRender} inside the deferred lambda once the draw is done. Use this for
     * any pose/visibility toggle that must be undone around a single draw (e.g. a glow layer that hides some
     * boxes): because {@code submitCustomGeometry} defers, restoring the model state after this call instead of
     * inside the lambda would restore it before anything had drawn.
     */
    public static void submit(OrderedSubmitNodeCollector col, PoseStack poseStack, RenderType renderType, BasicEntityModel<?> model, int light, int overlay, int color, Runnable beforeRender, Runnable afterRender) {
        col.submitCustomGeometry(poseStack, renderType, (p, vertexConsumer) -> {
            if (beforeRender != null) {
                beforeRender.run();
            }
            PoseStack ps = new PoseStack();
            // Copies pose, normal AND trustedNormals — a bare pose copy leaves an identity normal matrix, which
            // makes the entity shader light every Citadel model as if it were unrotated.
            ps.last().set(p);
            model.render(ps, vertexConsumer, light, overlay, color);
            if (afterRender != null) {
                afterRender.run();
            }
        });
    }

    /**
     * Submits one overlay-layer draw of a living entity renderer's Citadel model. Ordered after the body
     * ({@code order(1)}, matching vanilla's own layers) because intra-phase draw order is otherwise HashMap
     * iteration order over RenderType identity, which flickers against the body's depth writes.
     */
    public static void submitLayer(SubmitNodeCollector col, PoseStack poseStack, RenderType renderType, BasicEntityModel<?> model, LivingEntityRenderState state, int light, int color) {
        submitLayer(col, poseStack, renderType, model, state, light, color, null, null);
    }

    /**
     * Layer submit with pose/visibility hooks run inside the deferred draw. See {@link #submit}.
     *
     * <p>The model is re-posed from {@code state} inside the deferred draw before {@code beforeRender} runs.
     * That is not redundant with the posing {@code LivingEntityRenderer#submit} already did: the model is one
     * shared instance, so by the time these deferred draws actually run, its fields hold whichever entity was
     * submitted LAST. Two of the same mob in view would otherwise share one pose and one set of per-entity
     * model flags.</p>
     */
    @SuppressWarnings("unchecked")
    public static void submitLayer(SubmitNodeCollector col, PoseStack poseStack, RenderType renderType, BasicEntityModel<?> model, LivingEntityRenderState state, int light, int color, Runnable beforeRender, Runnable afterRender) {
        Runnable poseThenPrepare = () -> {
            ((EntityModel<LivingEntityRenderState>) model).setupAnim(state);
            if (beforeRender != null) {
                beforeRender.run();
            }
        };
        submit(col.order(1), poseStack, renderType, model, light, LivingEntityRenderer.getOverlayCoords(state, 0.0F), color, poseThenPrepare, afterRender);
    }
}
