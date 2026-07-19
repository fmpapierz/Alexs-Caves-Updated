package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Half of the Fabric equivalent of NeoForge's {@code EntityTickEvent.Post} (the other half is
 * {@link EntityRideTickMixin}). Despite its javadoc, that event is not fired from {@code LivingEntity#tick} — on the
 * client it fires from exactly two patch sites, and this is the first: immediately after {@code entity.tick()} in
 * {@code ClientLevel.tickNonPassenger}, before the profiler pop. That method contains a single {@code Entity.tick()V}
 * invocation, so {@code shift = AFTER} is unambiguous.
 */
@Mixin(ClientLevel.class)
public class ClientLevelEntityTickMixin {

    @Inject(method = "tickNonPassenger(Lnet/minecraft/world/entity/Entity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V", shift = At.Shift.AFTER))
    private void alexscaves$afterEntityTick(Entity entity, CallbackInfo ci) {
        ACClientEventHooks.onEntityTickPost(entity);
    }
}
