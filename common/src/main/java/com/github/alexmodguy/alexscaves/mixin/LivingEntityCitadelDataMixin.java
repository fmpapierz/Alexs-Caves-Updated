package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.citadel.server.entity.ICitadelDataEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backs the vendored {@link ICitadelDataEntity} per-entity data slot, which {@code CaveBookProgress} uses to store
 * the player's cave-book reading progress (synced by {@code ACCitadelTagMessage}).
 *
 * <p>Lives in {@code :common} so BOTH loaders get it: unlike the rest of AC's server mixins this is not
 * loader-specific, and without it {@code CitadelEntityData}'s {@code instanceof ICitadelDataEntity} never matches,
 * so reads silently return an empty tag and writes are dropped.
 *
 * <p>The accessors are deliberately {@code ac_}-prefixed rather than Citadel's original
 * {@code get}/{@code setCitadelEntityData}. Real Citadel ships its own mixin implementing its own
 * {@code ICitadelDataEntity} on this same {@code LivingEntity}; identical signatures would be a duplicate-method
 * mixin crash when both mods are installed. The prefix lets AC's slot coexist with Citadel's, and keeps AC's data
 * independent of whether Citadel is present at all. Persistence uses its own {@code AlexsCavesCitadelData} key for
 * the same reason.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityCitadelDataMixin implements ICitadelDataEntity {

    @Unique
    private CompoundTag alexscaves$citadelEntityData = new CompoundTag();

    @Override
    public CompoundTag ac_getCitadelEntityData() {
        return this.alexscaves$citadelEntityData;
    }

    @Override
    public void ac_setCitadelEntityData(CompoundTag nbt) {
        this.alexscaves$citadelEntityData = nbt;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void ac_saveCitadelData(ValueOutput output, CallbackInfo ci) {
        if (!this.alexscaves$citadelEntityData.isEmpty()) {
            output.store("AlexsCavesCitadelData", CompoundTag.CODEC, this.alexscaves$citadelEntityData);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void ac_readCitadelData(ValueInput input, CallbackInfo ci) {
        this.alexscaves$citadelEntityData =
                input.read("AlexsCavesCitadelData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
    }
}
