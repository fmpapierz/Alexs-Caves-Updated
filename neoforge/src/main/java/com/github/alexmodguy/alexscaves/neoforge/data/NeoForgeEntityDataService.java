package com.github.alexmodguy.alexscaves.neoforge.data;

import com.github.alexmodguy.alexscaves.platform.services.IEntityDataService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/** NeoForge implementation of {@link IEntityDataService}, backed by {@code Entity#getPersistentData}. */
public class NeoForgeEntityDataService implements IEntityDataService {
    @Override
    public CompoundTag getPersistentData(Entity entity) {
        return entity.getPersistentData();
    }
}
