package com.github.alexmodguy.alexscaves.fabric.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.services.IEntityDataSerializerService;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/**
 * Fabric implementation of {@link IEntityDataSerializerService}. The sanctioned Fabric path is
 * {@link FabricEntityDataRegistry#register}, which assigns a registry-synced id keyed by {@code alexscaves:<name>},
 * mirroring the NeoForge side's synced ENTITY_DATA_SERIALIZERS registry.
 */
public class FabricEntityDataSerializerService implements IEntityDataSerializerService {

    @Override
    public <T> Supplier<EntityDataSerializer<T>> register(String name, EntityDataSerializer<T> serializer) {
        FabricEntityDataRegistry.register(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name), serializer);
        return () -> serializer;
    }
}
