package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.AtlatitanModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.AtlatitanRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.phys.Vec3;

public class AtlatitanRiderLayer extends RenderLayer<AtlatitanRenderer.RenderState, AtlatitanModel> {

    public AtlatitanRiderLayer(AtlatitanRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, AtlatitanRenderer.RenderState state, float yRot, float xRot) {
        if (state.passengers.isEmpty()) {
            return;
        }
        Vec3 offset = new Vec3(0, -5.75F, -0.5F - 0.7F * state.stompProgress);
        Vec3 ridePos = getParentModel().getRiderPosition(offset);
        for (ACNestedEntityRenderer.Nested passenger : state.passengers) {
            poseStack.pushPose();
            poseStack.translate(ridePos.x, ridePos.y - 1.65F + passenger.bbHeight, ridePos.z);
            poseStack.mulPose(Axis.XN.rotationDegrees(180F));
            poseStack.mulPose(Axis.YN.rotationDegrees(360 - state.bodyRot));
            passenger.submit(poseStack, submitNodeCollector);
            poseStack.popPose();
        }
    }
}
