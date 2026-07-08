package com.github.alexmodguy.alexscaves.fabric.data;

import com.github.alexmodguy.alexscaves.platform.services.IEntityDataService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Fabric implementation of {@link IEntityDataService}. Fabric has no {@code Entity#getPersistentData}; this keeps an
 * equivalent per-entity tag in a weak map. Persistence across save/load will be wired via a Fabric mixin later.
 */
public class FabricEntityDataService implements IEntityDataService {
    private static final Map<Entity, CompoundTag> STORE = Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public CompoundTag getPersistentData(Entity entity) {
        return STORE.computeIfAbsent(entity, e -> new CompoundTag());
    }
}
