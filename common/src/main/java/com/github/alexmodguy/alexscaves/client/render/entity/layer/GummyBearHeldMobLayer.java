package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.GummyBearModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.GummyBearRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;

public class GummyBearHeldMobLayer extends RenderLayer<GummyBearRenderer.RenderState, GummyBearModel> {

    public GummyBearHeldMobLayer(GummyBearRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, GummyBearRenderer.RenderState state, float yRot, float xRot) {
        ACNestedEntityRenderer.Nested heldMob = state.heldMob;
        if (heldMob == null) {
            return;
        }
        // state.scale is the entity's own getScale(), which is what the 1.21.1 layer multiplied the hand offset by.
        float scale = state.scale;
        poseStack.pushPose();
        this.getParentModel().translateToHand(state, HumanoidArm.RIGHT, poseStack);
        poseStack.translate(0.1F * scale, 0.7F * scale, -0.3F * scale);
        poseStack.mulPose(Axis.XN.rotationDegrees(180F));
        poseStack.mulPose(Axis.YN.rotationDegrees(-90F));
        poseStack.mulPose(Axis.XN.rotationDegrees(-10F));
        // Nested.submit no-ops for the first-person local player and handles the release/block of the level pass's
        // own draw, so the 1.21.1 isFirstPersonPlayer check and PROXY.releaseRenderingEntity/blockRenderingEntity
        // pair are gone.
        heldMob.submit(poseStack, submitNodeCollector);
        poseStack.popPose();
    }
}
