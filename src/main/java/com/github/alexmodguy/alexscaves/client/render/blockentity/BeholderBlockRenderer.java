package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BeholderModel;
import com.github.alexmodguy.alexscaves.server.block.blockentity.BeholderBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

public class BeholderBlockRenderer<T extends BeholderBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final BeholderModel MODEL = new BeholderModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/beholder.png");
    private static final Identifier TEXTURE_EYE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/beholder_eye.png");

    protected final RandomSource random = RandomSource.create();

    public BeholderBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying
        // eyeXRot/eyeYRot/age/firstPersonView; submit MODEL via submitNodeCollector.submitModel with
        // RenderTypes.entityCutout(TEXTURE) (body) + ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EYE) (eyes).
        // Previous logic: translate(0.5,1.5,0.5), rotX(-180), MODEL.hideEye(...), MODEL.setupAnim(...), two renderToBuffer passes.
    }

    public int getViewDistance() {
        return 128;
    }
}
