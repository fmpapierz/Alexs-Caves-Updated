package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.entity.util.IMultipartEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives an AC multipart entity's {@link PartEntity} sub-entities their client-side entity ids.
 *
 * <p>26.2 made {@link Entity#getId()} THROW when the id is still unassigned, where 1.21.1 harmlessly returned 0.
 * {@code MultiPlayerGameMode.attack} and {@code interact} both send the id of whatever the crosshair hit, so
 * attacking or right-clicking the tail of a Tremorzilla, Sauropod, Hullbreaker, Corrodent, Magnetron, GossamerWorm
 * or Quarry Smasher is an instant client crash unless the parts have ids. Mirror vanilla's {@code EnderDragon}:
 * each part takes {@code parent.getId() + i + 1} the moment the parent is recreated from its spawn packet.</p>
 *
 * <p>This lives in {@code :common} because it is pure vanilla code that BOTH loaders need. It used to sit in
 * {@code :neoforge} only, which meant Fabric had multipart hitboxes you could aim at but not hit: the first swing
 * at a body part killed the client with {@code "Tried to access entity ID before ID assignment"}. See
 * {@link LivingEntityPartIdMixin} for the other half — {@code LivingEntity} overrides {@code recreateFromPacket}
 * without calling super, so one injection cannot cover both.</p>
 */
@Mixin(Entity.class)
public abstract class EntityPartIdMixin {

    @Inject(method = "recreateFromPacket", at = @At("TAIL"))
    private void ac_assignPartIds(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof IMultipartEntity multipart && multipart.isMultipart()) {
            PartEntity<?>[] parts = multipart.getMultiParts();
            if (parts != null) {
                for (int i = 0; i < parts.length; i++) {
                    parts[i].setId(i + packet.getId() + 1);
                }
            }
        }
    }
}
