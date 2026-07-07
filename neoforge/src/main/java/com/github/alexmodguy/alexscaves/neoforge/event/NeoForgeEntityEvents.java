package com.github.alexmodguy.alexscaves.neoforge.event;

import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * Bridges the loader-agnostic entity attribute/spawn-placement data on {@link ACEntityRegistry} to NeoForge's
 * mod-bus events. (Registered as listeners in AlexsCavesNeoForge.)
 */
public final class NeoForgeEntityEvents {

    public static void onAttributes(EntityAttributeCreationEvent event) {
        ACEntityRegistry.buildAttributes(event::put);
    }

    public static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        // Anonymous class (not a lambda) because SpawnPlacementRegister#register is a generic method.
        ACEntityRegistry.registerSpawnPlacements(new ACEntityRegistry.SpawnPlacementRegister() {
            @Override
            public <T extends Entity> void register(EntityType<T> type, SpawnPlacementType placementType,
                                                    Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
                event.register(type, placementType, heightmap, predicate, RegisterSpawnPlacementsEvent.Operation.AND);
            }
        });
    }
}
