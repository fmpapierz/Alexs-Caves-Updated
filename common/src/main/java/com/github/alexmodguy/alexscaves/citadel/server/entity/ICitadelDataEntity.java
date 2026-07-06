package com.github.alexmodguy.alexscaves.citadel.server.entity;

import net.minecraft.nbt.CompoundTag;

/**
 * Vendored Citadel per-entity data slot. Methods are ac_-prefixed (NOT the original get/setCitadelEntityData)
 * so the AC LivingEntity mixin doesn't collide with real Citadel's own mixin (both target LivingEntity on the
 * NeoForge classpath).
 */
public interface ICitadelDataEntity {
    CompoundTag ac_getCitadelEntityData();

    void ac_setCitadelEntityData(CompoundTag nbt);
}
