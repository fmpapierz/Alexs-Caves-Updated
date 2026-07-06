package com.github.alexmodguy.alexscaves.citadel.server.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/** Vendored Citadel per-entity CompoundTag accessor (delegates to {@link ICitadelDataEntity}). */
public class CitadelEntityData {

    public static CompoundTag getOrCreateCitadelTag(LivingEntity entity) {
        CompoundTag tag = getCitadelTag(entity);
        return tag == null ? new CompoundTag() : tag;
    }

    public static CompoundTag getCitadelTag(LivingEntity entity) {
        return entity instanceof ICitadelDataEntity data ? data.ac_getCitadelEntityData() : new CompoundTag();
    }

    public static void setCitadelTag(LivingEntity entity, CompoundTag tag) {
        if (entity instanceof ICitadelDataEntity data) {
            data.ac_setCitadelEntityData(tag);
        }
    }
}
