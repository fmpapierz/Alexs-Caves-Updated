package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.network.syncher.EntityDataSerializer;

import java.util.function.Supplier;

/**
 * Loader-specific registration of custom {@link EntityDataSerializer}s.
 *
 * <p>NeoForge 26.2 forbids writing modded serializers into vanilla's static {@code EntityDataSerializers} table —
 * {@code registerSerializer} throws {@link UnsupportedOperationException} for any caller other than the class itself,
 * to keep client/server ids in sync. Modded serializers must go through
 * {@code NeoForgeRegistries.ENTITY_DATA_SERIALIZERS} on NeoForge and {@code FabricEntityDataRegistry.register} on
 * Fabric, both of which assign synced ids keyed by {@code alexscaves:<name>}. This service hides that split: common
 * code defines the serializer instances and names, each loader registers them its own way, and the returned
 * {@link Supplier} yields the registered serializer for use at {@code SynchedEntityData.defineId} sites.
 */
public interface IEntityDataSerializerService {

    /**
     * Register a custom entity-data serializer under {@code alexscaves:<name>}.
     *
     * @param name       loader-stable id path, used to key the serializer in each loader's synced registry
     * @param serializer the serializer instance to register
     * @return a supplier of the registered serializer (contract expected by all read sites: {@code X.get()})
     */
    <T> Supplier<EntityDataSerializer<T>> register(String name, EntityDataSerializer<T> serializer);
}
