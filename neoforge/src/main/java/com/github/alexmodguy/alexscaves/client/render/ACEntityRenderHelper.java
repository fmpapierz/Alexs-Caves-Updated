package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexmodguy.alexscaves.citadel.client.model.basic.BasicEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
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
    public static void submit(SubmitNodeCollector col, PoseStack poseStack, RenderType renderType, BasicEntityModel<?> model, int light, int overlay, int color) {
        submit(col, poseStack, renderType, model, light, overlay, color, null);
    }

    /**
     * Submits a model draw, running {@code beforeRender} INSIDE the deferred geometry lambda (i.e. immediately
     * before {@code model.render}). This is required whenever the model is a shared static instance that must be
     * posed per-particle: {@code submitCustomGeometry} defers the render, so posing the shared model up-front
     * (before this call) would let every particle's deferred draw see only the LAST particle's pose. Passing the
     * pose/animate step here re-applies it right before each draw, so concurrent particles render correctly.
     */
    public static void submit(SubmitNodeCollector col, PoseStack poseStack, RenderType renderType, BasicEntityModel<?> model, int light, int overlay, int color, Runnable beforeRender) {
        col.submitCustomGeometry(poseStack, renderType, (p, vertexConsumer) -> {
            if (beforeRender != null) {
                beforeRender.run();
            }
            PoseStack ps = new PoseStack();
            ps.last().pose().set(p.pose());
            ps.last().normal().set(p.normal());
            model.render(ps, vertexConsumer, light, overlay, color);
        });
    }
}
