package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHooks;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The passenger half of NeoForge's {@code EntityTickEvent.Post} (see {@link ClientLevelEntityTickMixin} for the
 * other). NeoForge fires it inside {@code Entity.rideTick}, between {@code this.tick()} and
 * {@code getVehicle().positionRider(this)} — so this must sit at that single {@code tick()V} invocation and not at
 * TAIL, which would sample a rider that has already been repositioned. The hook's own {@code isClientSide} guard
 * filters out integrated-server entities.
 */
@Mixin(Entity.class)
public class EntityRideTickMixin {

    @Inject(method = "rideTick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V", shift = At.Shift.AFTER))
    private void alexscaves$afterRideTick(CallbackInfo ci) {
        ACClientEventHooks.onEntityTickPost((Entity) (Object) this);
    }
}
