package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.entity.util.IMultipartEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The living half of {@link EntityPartIdMixin}, and the one that actually matters in practice: every AC multipart
 * mob is a {@link LivingEntity}, and {@code LivingEntity.recreateFromPacket} OVERRIDES {@code Entity}'s without
 * calling super, so the {@code Entity}-level injection never fires for them.
 *
 * <p>See {@link EntityPartIdMixin} for why unassigned part ids are fatal in 26.2.</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPartIdMixin {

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
