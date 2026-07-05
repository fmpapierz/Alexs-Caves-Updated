package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.DarkArrowModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.DarkArrowEntity;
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
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class DarkArrowRenderer extends EntityRenderer<DarkArrowEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/dark_arrow.png");
    private static final DarkArrowModel MODEL = new DarkArrowModel();

    public DarkArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        DarkArrowEntity entity = ACEntityRenderHelper.source(state, DarkArrowEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XN.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));
        poseStack.translate(0.0D, 1.5F, -0.15D);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        float shake = (float) entity.shakeTime - partialTicks;
        if (shake > 0.0F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.sin(shake * 3.0F) * shake));
        }
        float ageInTicks = entity.tickCount + partialTicks;
        float alpha = Math.min(ageInTicks / 4F, 1F) * (1.0F - entity.getFadeOut(partialTicks));
        MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(TEXTURE), MODEL,
                240, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(alpha, entity.getArrowRed(partialTicks), 0.0F, 0.0F));
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
