package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.QuarryGrinderModel;
import com.github.alexmodguy.alexscaves.server.block.blockentity.QuarryBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class QuarryBlockRenderer<T extends QuarryBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final QuarryGrinderModel GRINDER_MODEL = new QuarryGrinderModel();
    private static final Identifier GRINDER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/quarry_grinder.png");

    public QuarryBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying facing +
        // grindRotation; orient by QuarryBlock.FACING (per-face translate + dir.getOpposite().getRotation()),
        // GRINDER_MODEL.setupAnim(null,spin,0,0,0,0), submit via submitNodeCollector.submitModel with
        // RenderTypes.entityCutout(GRINDER_TEXTURE).
    }
}
