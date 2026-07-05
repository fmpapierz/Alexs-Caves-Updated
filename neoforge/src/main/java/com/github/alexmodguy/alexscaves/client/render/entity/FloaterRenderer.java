package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.FloaterModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.FloaterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class FloaterRenderer extends EntityRenderer<FloaterEntity, EntityRenderState> {

    private static final FloaterModel FLOATER_MODEL = new FloaterModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/floater.png");

    public FloaterRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        FloaterEntity entity = ACEntityRenderHelper.source(state, FloaterEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        float ageInTicks = entity.tickCount + partialTicks;

        poseStack.pushPose();
        poseStack.translate(0.0D, (double) 1.5F, 0.0D);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        FLOATER_MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);
        // TODO(26.2-render): original used the passed-in packedLightIn; use full-bright until state light is threaded.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getGhostly(TEXTURE), FLOATER_MODEL,
                240, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
