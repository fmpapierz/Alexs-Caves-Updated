package com.github.alexmodguy.alexscaves.mixin.client;

import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reaches {@code MinecartBehavior.minecart}, which is {@code protected final} with no public getter.
 *
 * <p>{@link OldMinecartBehaviorMixin} needs the cart it belongs to, but a {@code @Shadow} of an INHERITED field
 * does not resolve — Mixin looks the field up on the target class itself, and {@code minecart} is declared on
 * {@code MinecartBehavior}, not on {@code OldMinecartBehavior}. That mistake crashed the client at boot with
 * "@Shadow field minecart was not located in the target class". An {@code @Accessor} on the DECLARING class is
 * the reliable way in.</p>
 */
@Mixin(MinecartBehavior.class)
public interface MinecartBehaviorAccessor {

    @Accessor("minecart")
    AbstractMinecart ac_getMinecart();
}
