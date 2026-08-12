package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.TremorsaurusModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.TremorsaurusRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public class TremorsaurusHeldMobLayer extends RenderLayer<TremorsaurusRenderer.RenderState, TremorsaurusModel> {

    public TremorsaurusHeldMobLayer(TremorsaurusRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, TremorsaurusRenderer.RenderState state, float yRot, float xRot) {
        ACNestedEntityRenderer.Nested heldMob = state.heldMob;
        if (heldMob == null) {
            return;
        }
        boolean holdSideways = heldMob.bbHeight > heldMob.bbWidth + 0.2F;
        poseStack.pushPose();
        getParentModel().translateToMouth(poseStack);
        poseStack.translate(0, heldMob.bbWidth * 0.35F + 0.2F, -1F);
        poseStack.translate(0, state.heldSubterranodonFlyProgress * -0.5F, 0);
        if (holdSideways) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(90F));
        }
        poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
        poseStack.mulPose(Axis.YP.rotationDegrees(heldMob.yRot + 180F));
        if (!holdSideways) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90F));
        }
        poseStack.translate(0, -heldMob.bbHeight * 0.5F, 0);
        heldMob.submit(poseStack, submitNodeCollector);
        poseStack.popPose();
    }
}
