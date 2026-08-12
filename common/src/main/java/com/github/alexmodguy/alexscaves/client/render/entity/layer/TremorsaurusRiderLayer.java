package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.TremorsaurusModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.TremorsaurusRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.phys.Vec3;

public class TremorsaurusRiderLayer extends RenderLayer<TremorsaurusRenderer.RenderState, TremorsaurusModel> {

    public TremorsaurusRiderLayer(TremorsaurusRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, TremorsaurusRenderer.RenderState state, float yRot, float xRot) {
        if (state.passengers.isEmpty()) {
            return;
        }
        Vec3 ridePos = getParentModel().getRiderPosition(new Vec3(0, -0.5F, -0.75F));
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
