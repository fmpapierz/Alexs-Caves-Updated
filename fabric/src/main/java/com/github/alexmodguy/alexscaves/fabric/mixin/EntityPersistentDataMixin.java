package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.fabric.data.FabricEntityDataService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Persists the {@code Services.ENTITY_DATA} tag across save/load on Fabric — the analogue of NeoForge's
 * {@code Entity} patch that saves {@code persistentData} under {@code "NeoForgeData"}. Players are covered
 * too: the player save path ({@code PlayerDataStorage}) calls {@code saveWithoutId} and the login path
 * ({@code PrepareSpawnTask}) calls {@code load}.
 */
@Mixin(Entity.class)
public abstract class EntityPersistentDataMixin {

    @Inject(method = "saveWithoutId", at = @At("TAIL"), require = 1)
    private void alexscaves$savePersistentData(ValueOutput output, CallbackInfo ci) {
        CompoundTag tag = FabricEntityDataService.getExistingData((Entity) (Object) this);
        if (tag != null) {
            output.store(FabricEntityDataService.SAVED_TAG_KEY, CompoundTag.CODEC, tag.copy());
        }
    }

    @Inject(method = "load", at = @At("TAIL"), require = 1)
    private void alexscaves$loadPersistentData(ValueInput input, CallbackInfo ci) {
        input.read(FabricEntityDataService.SAVED_TAG_KEY, CompoundTag.CODEC)
                .ifPresent(tag -> FabricEntityDataService.setPersistentData((Entity) (Object) this, tag));
    }
}
