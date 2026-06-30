package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.LimestoneSpearModel;
import com.github.alexmodguy.alexscaves.server.entity.item.LimestoneSpearEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class LimestoneSpearRenderer extends EntityRenderer<LimestoneSpearEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/limestone_spear.png");
    private static final LimestoneSpearModel MODEL = new LimestoneSpearModel();

    public LimestoneSpearRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): old render() oriented MODEL to the spear's yaw/pitch and drew it via entityCutoutNoCull +
        // model.renderToBuffer. Reimplement with SubmitNodeCollector.submitModel and a custom render state carrying yaw/pitch.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
