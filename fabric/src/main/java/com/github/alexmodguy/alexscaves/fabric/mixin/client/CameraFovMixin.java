package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Fabric equivalent of NeoForge's {@code ViewportEvent.ComputeFov}: possession pins the FOV to 90, and riding a
 * submarine underwater divides it back out of vanilla's fluid squeeze. NeoForge patches
 * {@code Camera.modifyFovBasedOnDeathOrFluid} to end with {@code fov = ClientHooks.getFieldOfView(...); return fov;},
 * so TAIL here is the same instruction, and it covers both {@code calculateFov} and {@code calculateHudFov} the same
 * way NeoForge does. Order matters: possession sets 90 first, then the submarine divide applies on top of it.
 *
 * <p>Fabric-only. The NeoForge side of this is {@code ClientEvents.onComputeFOV}, so a shared mixin would apply the
 * effect twice there.
 */
@Mixin(Camera.class)
public abstract class CameraFovMixin {

    @Shadow
    public abstract Entity entity();

    @Shadow
    public abstract FogType getFluidInCamera();

    @Inject(method = "modifyFovBasedOnDeathOrFluid(FF)F", at = @At("TAIL"), cancellable = true)
    private void alexscaves$computeFov(float partialTicks, float fov, CallbackInfoReturnable<Float> cir) {
        float out = cir.getReturnValueF();
        if (this.entity() instanceof PossessesCamera) {
            out = 90;
        }
        Player player = Minecraft.getInstance().player;
        FogType fogtype = this.getFluidInCamera();
        if (player != null && player.isPassenger() && player.getVehicle() instanceof SubmarineEntity
                && fogtype == FogType.WATER) {
            float f = (float) Mth.lerp(Minecraft.getInstance().options.fovEffectScale().get(), 1.0D, 0.85714287F);
            out = out / f;
        }
        if (out != cir.getReturnValueF()) {
            cir.setReturnValue(out);
        }
    }
}
