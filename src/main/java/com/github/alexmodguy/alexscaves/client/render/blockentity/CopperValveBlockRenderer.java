package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CopperValveModel;
import com.github.alexmodguy.alexscaves.server.block.blockentity.CopperValveBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

public class CopperValveBlockRenderer<T extends CopperValveBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final CopperValveModel MODEL = new CopperValveModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/copper_valve.png");

    protected final RandomSource random = RandomSource.create();

    public CopperValveBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying
        // facing direction + downAmount; orient by FACING (per-face translate + dir.getOpposite().getRotation()),
        // MODEL.setupAnim(null,0,0,downAmount,0,0), submit MODEL via submitNodeCollector.submitModel with
        // RenderTypes.entityCutout(TEXTURE).
    }

    public int getViewDistance() {
        return 256;
    }
}
