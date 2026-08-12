package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.LimestoneSpearModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.LimestoneSpearEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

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
        LimestoneSpearEntity entity = ACEntityRenderHelper.source(state, LimestoneSpearEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        poseStack.pushPose();
        poseStack.translate(0.0D, (double) 0.25F, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 180F));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot()) + 90.0F));
        poseStack.translate(0.0D, (double) 0.25F, 0.0D);
        // MODEL is shared by every limestone spear on screen and submitCustomGeometry defers the draw, so the
        // pose has to be re-applied inside the deferred lambda rather than here.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1,
                () -> MODEL.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTicks, 0.0F, 0.0F));
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
