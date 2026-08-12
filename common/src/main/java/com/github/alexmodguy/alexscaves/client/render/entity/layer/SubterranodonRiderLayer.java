package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.SubterranodonModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.SubterranodonRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.phys.Vec3;

public class SubterranodonRiderLayer extends RenderLayer<SubterranodonRenderer.RenderState, SubterranodonModel> {

    public SubterranodonRiderLayer(SubterranodonRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, SubterranodonRenderer.RenderState state, float yRot, float xRot) {
        if (state.passengers.isEmpty()) {
            return;
        }
        float flight = state.flight;
        float flightRoll = state.flightRoll;
        Vec3 offset = new Vec3(0, 0.25F, 0.5F);
        Vec3 centerLegPos = getParentModel().getLegPosition(true, offset).add(getParentModel().getLegPosition(false, offset)).scale(0.5F);
        for (ACNestedEntityRenderer.Nested passenger : state.passengers) {
            poseStack.pushPose();
            poseStack.translate(centerLegPos.x, centerLegPos.y + passenger.bbHeight - 1.25F * flight, centerLegPos.z + 2 * flight);
            poseStack.mulPose(Axis.XP.rotationDegrees(70F * flight));
            poseStack.mulPose(Axis.XN.rotationDegrees(180F));
            poseStack.mulPose(Axis.YN.rotationDegrees(360 - state.bodyRot + flightRoll));
            passenger.submit(poseStack, submitNodeCollector);
            poseStack.popPose();
        }
    }
}
