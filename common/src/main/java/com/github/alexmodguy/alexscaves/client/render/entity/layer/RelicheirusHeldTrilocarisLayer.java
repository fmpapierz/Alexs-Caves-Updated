package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.RelicheirusModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.RelicheirusRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public class RelicheirusHeldTrilocarisLayer extends RenderLayer<RelicheirusRenderer.RenderState, RelicheirusModel> {

    public RelicheirusHeldTrilocarisLayer(RelicheirusRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RelicheirusRenderer.RenderState state, float yRot, float xRot) {
        ACNestedEntityRenderer.Nested heldMob = state.heldTrilocaris;
        if (heldMob == null) {
            return;
        }
        poseStack.pushPose();
        getParentModel().translateToMouth(poseStack);
        poseStack.translate(0, -1.34F, -1F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
        poseStack.mulPose(Axis.YP.rotationDegrees(heldMob.yRot + 180F));
        poseStack.mulPose(Axis.YP.rotationDegrees(90F));
        poseStack.translate(0, -heldMob.bbHeight * 0.5F, 0);
        heldMob.submit(poseStack, submitNodeCollector);
        poseStack.popPose();
    }
}
