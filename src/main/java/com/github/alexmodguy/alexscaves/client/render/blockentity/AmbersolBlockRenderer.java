package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.server.block.blockentity.AmbersolBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;

public class AmbersolBlockRenderer<T extends AmbersolBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final Map<BlockPos, AmbersolBlockEntity> allOnScreen = new HashMap<>();
    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0D) / 2.0D);
    private static final int SHINE_R = 215;
    private static final int SHINE_G = 89;
    private static final int SHINE_B = 32;

    private static final int SHINE_CENTER_R = 255;
    private static final int SHINE_CENTER_G = 254;
    private static final int SHINE_CENTER_B = 233;

    public AmbersolBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    // Called from ClientEvents on the level-render hook. Signature kept stable for that caller.
    public static void renderEntireBatch(LevelRenderer levelRenderer, PoseStack poseStack, int renderTick, Camera camera, float partialTick) {
        // TODO(26.2-render): port the sorted transparent-shine batch to the submit pipeline. The old path obtained a
        // MultiBufferSource.BufferSource (removed in 26.2) and drew per-block shine quads (ACRenderTypes.getAmbersolShine)
        // plus a RenderTypes.lines() backing box so transparency sorts. Reimplement via SubmitNodeCollector
        // (submitCustomGeometry) once a render-hook collector is available. For now just drain the queue.
        allOnScreen.clear();
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // This renderer batches: the actual draw happens in renderEntireBatch from a level-render hook.
        // TODO(26.2-render): registration into allOnScreen needs the live BlockEntity (not the render state).
        // Move enqueue into extractRenderState (which still receives the BlockEntity) or a custom render state.
    }

    public int getViewDistance() {
        return 256;
    }
}
