package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/**
 * Loader-agnostic access to an entity's free-form persistent NBT (NeoForge's {@code Entity#getPersistentData},
 * removed from the common-visible API in 26.2). Used by Alex's Caves for player-scoped flags (watcher sightings,
 * spelunkery unlocks, totem possession).
 *
 * <p>NeoForge returns the real per-entity persistent tag; Fabric keeps an equivalent per-entity store. The
 * {@link #PERSISTED_NBT_TAG} sub-key mirrors vanilla/NeoForge's death-persistent player sub-compound.
 */
public interface IEntityDataService {

    /** Sub-compound key whose contents survive player death (mirrors {@code com.github.alexmodguy.alexscaves.platform.services.IEntityDataService.PERSISTED_NBT_TAG}). */
    String PERSISTED_NBT_TAG = "PlayerPersisted";

    /** The entity's mutable free-form persistent NBT tag (created on first access). */
    CompoundTag getPersistentData(Entity entity);
}
