package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.TremorzillaModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.TremorzillaRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public class TremorzillaRiderLayer extends RenderLayer<TremorzillaRenderer.RenderState, TremorzillaModel> {

    public TremorzillaRiderLayer(TremorzillaRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, TremorzillaRenderer.RenderState state, float yRot, float xRot) {
        // The extract pass only fills passengers when the tremorzilla is a vehicle, so this stands in for the
        // original's isVehicle() guard. The first-person local player is skipped inside Nested.submit.
        if (state.passengers.isEmpty()) {
            return;
        }
        float swimProgress = state.swimAmount;
        float burnProgress = state.beamProgress;
        for (ACNestedEntityRenderer.Nested passenger : state.passengers) {
            poseStack.pushPose();
            getParentModel().translateToNeck(poseStack);
            poseStack.translate(0, 0.5F - burnProgress * 0.5F - swimProgress * 0.5F, 0.35F - burnProgress * 0.5F - swimProgress * 0.5F);
            poseStack.mulPose(Axis.XN.rotationDegrees(190F - burnProgress * 40));
            poseStack.mulPose(Axis.YN.rotationDegrees(360 - state.bodyRot));
            passenger.submit(poseStack, submitNodeCollector);
            poseStack.popPose();
        }
    }
}
