package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GobthumperModel;
import com.github.alexmodguy.alexscaves.server.block.blockentity.GobthumperBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class GobthumperBlockRenderer<T extends GobthumperBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final GobthumperModel MODEL = new GobthumperModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gobthumper.png");
    private static final Identifier TEXTURE_JELLY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gobthumper_jelly.png");

    public GobthumperBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying thumpTime;
        // translate(0.5,1.5,0.5), rotX(-180), MODEL.setupAnim(null,0,0,thumpTime,0,0), submit MODEL twice via
        // submitNodeCollector.submitModel: RenderTypes.entityCutout(TEXTURE) then RenderTypes.entityTranslucent(TEXTURE_JELLY).
    }

    public int getViewDistance() {
        return 128;
    }
}
