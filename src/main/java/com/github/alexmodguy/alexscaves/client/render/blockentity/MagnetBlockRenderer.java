package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.server.block.blockentity.MagnetBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class MagnetBlockRenderer<T extends MagnetBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    public MagnetBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying powered,
        // age, azure, rangeVisuality, effective range box(es) and held-item extend/retract flags. Previous logic:
        // when powered, jitter and submit the unpowered block model (BlockRenderDispatcher#renderSingleBlock took a
        // MultiBufferSource, now removed); when rangeVisuality>0, draw range AABB outlines via
        // LevelRenderer.renderLineBox (also took a VertexConsumer) using RenderTypes.lines() / submitShapeOutline.
    }
}
