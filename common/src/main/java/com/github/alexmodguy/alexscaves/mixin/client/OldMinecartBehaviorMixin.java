package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.entity.util.MinecartAccessor;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lifts a MagLev cart's rendered model off the rail it is hovering above.
 *
 * <p>26.2 moved {@code getPos(DDD)} and {@code getPosOffs(DDDD)} off {@code AbstractMinecart} into
 * {@link OldMinecartBehavior}, and {@code AbstractMinecartRenderer.oldExtractState} reads them to build
 * {@code posOnRail}/{@code frontPos}/{@code backPos}. {@code oldRender} then translates the model by
 * {@code (frontPos.y + backPos.y) / 2 - entityY}, which snaps the model back down onto the track no matter where
 * the entity actually is — so a hovering cart still drew flat on the rail. AC applied this offset on
 * {@code AbstractMinecart} in 1.21.1; after the move those two injections matched nothing and, being
 * {@code require = 0}, said nothing about it.</p>
 *
 * <p>{@code OldMinecartBehavior} is the live behaviour: the alternative {@code NewMinecartBehavior} is gated
 * behind the {@code MINECART_IMPROVEMENTS} feature flag, which is off by default — and when it is on,
 * {@code newExtractState} renders at the raw entity position, so no equivalent hook is needed there.</p>
 */
@Mixin(OldMinecartBehavior.class)
public abstract class OldMinecartBehaviorMixin {

    @Inject(method = "getPos(DDD)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true, require = 1)
    private void ac_getPos(double x, double y, double z, CallbackInfoReturnable<Vec3> cir) {
        alexscaves$applyMagLevHover(cir);
    }

    @Inject(method = "getPosOffs(DDDD)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true, require = 1)
    private void ac_getPosOffs(double x, double y, double z, double offs, CallbackInfoReturnable<Vec3> cir) {
        alexscaves$applyMagLevHover(cir);
    }

    /** Blends the rail-snapped Y back toward the cart's real Y by how far it has risen onto the rail. */
    @Unique
    private void alexscaves$applyMagLevHover(CallbackInfoReturnable<Vec3> cir) {
        // Via the accessor, NOT a @Shadow: `minecart` is declared on MinecartBehavior, and a @Shadow of an
        // inherited field does not resolve against the subclass target -- that crashed the client at boot.
        AbstractMinecart cart = ((MinecartBehaviorAccessor) this).ac_getMinecart();
        if (!(cart instanceof MinecartAccessor accessor)) {
            return;
        }
        float partialTicks = AlexsCaves.PROXY.getPartialTicks();
        double magLevAmount = accessor.getMagLevProgress(partialTicks);
        // Strictly greater than zero: at zero this must be a no-op, so ordinary minecarts are untouched. The
        // 1.21.1 original tested >= 0, which is every cart on every rail -- harmless only because the blend
        // factor was then 0 anyway, but it made the injection run for the whole world's minecarts.
        if (magLevAmount <= 0.0D) {
            return;
        }
        double yClientSide = cart.yOld + (cart.getY() - cart.yOld) * partialTicks;
        Vec3 prev = cir.getReturnValue();
        cir.setReturnValue(prev == null
                ? cart.getPosition(partialTicks)
                : new Vec3(prev.x, prev.y + (yClientSide - prev.y) * magLevAmount, prev.z));
    }
}
