package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.ForsakenModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.ForsakenRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.phys.Vec3;

public class ForsakenHeldMobLayer extends RenderLayer<ForsakenRenderer.RenderState, ForsakenModel> {

    public ForsakenHeldMobLayer(ForsakenRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, ForsakenRenderer.RenderState state, float yRot, float xRot) {
        ACNestedEntityRenderer.Nested heldMob = state.heldMob;
        if (heldMob == null) {
            return;
        }
        float animationIntensity = state.heldMobAnimationIntensity;
        boolean right = state.heldMobRightHand;
        poseStack.pushPose();
        Vec3 offset;
        if (right) {
            offset = new Vec3(0.8F + animationIntensity, 0.8F - animationIntensity, 0.35F * heldMob.bbHeight - animationIntensity * 0.5F);
        } else {
            offset = new Vec3(-0.8F - animationIntensity, 0.8F - animationIntensity, 0.35F * heldMob.bbHeight - animationIntensity * 0.5F);
        }
        // The model is already posed for this forsaken here -- LivingEntityRenderer#submit runs setupAnim before
        // the layer pass -- so the hand position is read straight off it, exactly as the 1.21.1 layer did.
        Vec3 handPosition = getParentModel().getHandPosition(right, offset);
        poseStack.translate(handPosition.x, handPosition.y, handPosition.z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
        poseStack.mulPose(Axis.YP.rotationDegrees(state.bodyRot - state.heldMobBodyRot));
        heldMob.submit(poseStack, submitNodeCollector);
        poseStack.popPose();
    }
}
