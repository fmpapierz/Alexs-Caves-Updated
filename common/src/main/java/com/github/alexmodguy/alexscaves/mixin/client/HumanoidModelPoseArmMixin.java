package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHandlers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AC-native replacement for Citadel's {@code EventPosePlayerHand} — arm posing for AC items and vehicles.
 * Injects at the head of each arm-pose call so vanilla's arm rotations are cancelled when AC claims the
 * pose. Head rotation is already applied by this point ({@code HumanoidModel.setupAnim} poses the head
 * before reaching {@code poseRightArm}/{@code poseLeftArm}), which AC's handler relies on when it reads
 * {@code model.head.xRot}/{@code yRot}.
 *
 * <p>The live entity is not available in 26.2 — {@link ACClientEventHandlers#posePlayerHand} recovers it
 * from the render state through the {@code ACRenderStateSource} duck. The trailing {@code false} is the
 * old {@code alreadyHandled} flag: with a single AC-owned dispatch there are no peer listeners to inherit
 * a result from, so it is always false.
 */
@Mixin(HumanoidModel.class)
public class HumanoidModelPoseArmMixin {

    @Inject(method = "poseRightArm", at = @At("HEAD"), cancellable = true)
    private void ac_poseRightArm(HumanoidRenderState state, CallbackInfo ci) {
        if (ACClientEventHandlers.posePlayerHand(state, (HumanoidModel<?>) (Object) this, false, false)) {
            ci.cancel();
        }
    }

    @Inject(method = "poseLeftArm", at = @At("HEAD"), cancellable = true)
    private void ac_poseLeftArm(HumanoidRenderState state, CallbackInfo ci) {
        if (ACClientEventHandlers.posePlayerHand(state, (HumanoidModel<?>) (Object) this, true, false)) {
            ci.cancel();
        }
    }
}
