package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACCameraHooks;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The stunned camera wobble on Fabric. This is the one piece of AC's camera work with no loader-agnostic form:
 * NeoForge patches {@link Camera} with a {@code roll} field and a {@code setRotation(float, float, float)} overload
 * that feeds {@code -roll * (PI/180)} into {@code Quaternionf.rotationYXZ}, and posts
 * {@code ViewportEvent.ComputeCameraAngles} to fill it. Vanilla has neither — {@code setRotation(FF)} hardcodes
 * {@code 0.0F} as the third (roll, in radians) argument of that same {@code rotationYXZ} call. Substituting that
 * argument reproduces NeoForge's math exactly, including the sign and the degree-to-radian conversion.
 *
 * <p>The injection is scoped to {@code Camera.setRotation(FF)} so it can only ever touch the camera's own rotation
 * quaternion, and it passes vanilla's {@code 0.0F} straight through unless {@link ACCameraHooks#shouldRoll} holds —
 * the wobble crosses zero twice a cycle, so the predicate, not a non-zero test, is what gates it.
 *
 * <p>Fabric-only: NeoForge already gets this from {@code ClientEvents.computeCameraAngles}.
 */
@Mixin(Camera.class)
public class CameraRollMixin {

    @ModifyArg(method = "setRotation(FF)V",
            at = @At(value = "INVOKE", target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;"),
            index = 2)
    private float alexscaves$applyRoll(float roll) {
        Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
        if (!ACCameraHooks.shouldRoll(cameraEntity)) {
            return roll;
        }
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return -ACCameraHooks.computeRoll(cameraEntity, partialTick) * (float) (Math.PI / 180.0);
    }
}
