package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SirenLightModel;
import com.github.alexmodguy.alexscaves.server.block.blockentity.SirenLightBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class SirenLightBlockRenderer<T extends SirenLightBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final SirenLightModel MODEL = new SirenLightModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/siren_light.png");
    private static final Identifier COLOR_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/siren_light_color.png");

    public SirenLightBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying facing,
        // color (r/g/b), sirenRotation, onProgress, powered. Previous logic: orient by SirenLightBlock.FACING,
        // MODEL.setupAnim(null, rotation,0,0,0,0), submit MODEL via RenderTypes.entityCutout(TEXTURE); when
        // onProgress>0 draw two light cones (ACRenderTypes.getNucleeperLights()) via submitNodeCollector.submitCustomGeometry;
        // then submit MODEL via RenderTypes.entityTranslucent(COLOR_TEXTURE) tinted by color (light 240 when powered).
    }

    public int getViewDistance() {
        return 128;
    }
}
