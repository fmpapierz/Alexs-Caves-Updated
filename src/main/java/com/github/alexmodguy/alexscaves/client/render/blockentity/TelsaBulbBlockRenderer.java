package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.TeslaBulbModel;
import com.github.alexmodguy.alexscaves.server.block.blockentity.TeslaBulbBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

public class TelsaBulbBlockRenderer<T extends TeslaBulbBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final TeslaBulbModel MODEL = new TeslaBulbModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tesla_bulb.png");

    protected final RandomSource random = RandomSource.create();

    public TelsaBulbBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): submit the tesla bulb model.
        // Was: translate/flip based on TeslaBulbBlock.DOWN, MODEL.setupAnim(..., getExplodeProgress, age, ...),
        // submit via ACRenderTypes.getTeslaBulb(TEXTURE). This is block-entity-derived (DOWN state,
        // explode progress, age) and needs a custom BlockEntityRenderState + submit-pipeline reimplementation.
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
