package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.fabric.data.FabricEntityDataService;
import com.github.alexmodguy.alexscaves.platform.Services;
import com.github.alexmodguy.alexscaves.platform.services.IEntityDataService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carries the {@link IEntityDataService#PERSISTED_NBT_TAG} sub-compound of the per-entity persistent tag onto
 * the fresh {@link ServerPlayer} created on respawn / end-exit — exactly what NeoForge's
 * {@code ServerPlayer#restoreFrom} patch does with its {@code PERSISTED_NBT_TAG} copy. Watcher sightings and
 * spelunkery-table tutorial progress live in that sub-compound and must survive death.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRestoreFromMixin {

    @Inject(method = "restoreFrom", at = @At("TAIL"), require = 1)
    private void alexscaves$copyPersistedData(ServerPlayer oldPlayer, boolean restoreAll, CallbackInfo ci) {
        CompoundTag oldData = FabricEntityDataService.getExistingData(oldPlayer);
        if (oldData != null && oldData.contains(IEntityDataService.PERSISTED_NBT_TAG)) {
            Services.ENTITY_DATA.getPersistentData((ServerPlayer) (Object) this)
                    .put(IEntityDataService.PERSISTED_NBT_TAG, oldData.get(IEntityDataService.PERSISTED_NBT_TAG));
        }
    }
}
