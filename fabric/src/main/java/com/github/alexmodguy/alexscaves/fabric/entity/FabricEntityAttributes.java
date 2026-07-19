package com.github.alexmodguy.alexscaves.fabric.entity;

import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Registers Alex's Caves entity attributes and spawn placements on Fabric. NeoForge does this from its mod-bus
 * events ({@link com.github.alexmodguy.alexscaves.neoforge.event.NeoForgeEntityEvents}); Fabric has no such bus, so
 * this feeds the SAME loader-agnostic sinks on {@link ACEntityRegistry} into the Fabric/vanilla entry points during
 * mod initialisation.
 */
public final class FabricEntityAttributes {

    private FabricEntityAttributes() {
    }

    public static void register() {
        registerAttributes();
        registerSpawnPlacements();
    }

    private static void registerAttributes() {
        // FabricDefaultAttributeRegistry.register is overloaded (AttributeSupplier.Builder vs AttributeSupplier); the
        // sink hands us an already-built AttributeSupplier, so an explicit-typed lambda (not a method reference) is
        // needed to pin the AttributeSupplier overload unambiguously.
        ACEntityRegistry.buildAttributes(
                (EntityType<? extends LivingEntity> type, AttributeSupplier supplier) ->
                        FabricDefaultAttributeRegistry.register(type, supplier));
    }

    private static void registerSpawnPlacements() {
        // Anonymous class (not a lambda) because SpawnPlacementRegister#register is a generic method. The common sink
        // is declared over <T extends Entity>, but vanilla SpawnPlacements.register is <T extends Mob>; every AC type
        // fed here is a Mob, so we bridge the generics with raw casts (SpawnPlacements.register is made accessible via
        // the access widener).
        ACEntityRegistry.registerSpawnPlacements(new ACEntityRegistry.SpawnPlacementRegister() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public <T extends Entity> void register(EntityType<T> type, SpawnPlacementType placementType,
                                                    Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
                SpawnPlacements.register((EntityType) type, placementType, heightmap, (SpawnPlacements.SpawnPredicate) predicate);
            }
        });
    }
}
