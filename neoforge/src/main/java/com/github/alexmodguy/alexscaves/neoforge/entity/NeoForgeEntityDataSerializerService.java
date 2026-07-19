package com.github.alexmodguy.alexscaves.neoforge.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.services.IEntityDataSerializerService;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * NeoForge implementation of {@link IEntityDataSerializerService}. NeoForge 26.2 forbids modded serializers in
 * vanilla's static table, so each one is queued into {@code NeoForgeRegistries.ENTITY_DATA_SERIALIZERS} (a synced
 * registry) via a {@link DeferredRegister} that is flushed on the mod event bus. {@link #register(IEventBus)} is
 * called from {@code AlexsCavesNeoForge}'s constructor after {@code ACEntityDataRegistry.init()} has populated it.
 */
public class NeoForgeEntityDataSerializerService implements IEntityDataSerializerService {

    public static final DeferredRegister<EntityDataSerializer<?>> DEF_REG =
            DeferredRegister.create(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, AlexsCaves.MODID);

    @Override
    public <T> Supplier<EntityDataSerializer<T>> register(String name, EntityDataSerializer<T> serializer) {
        // Queue the serializer for registration under alexscaves:<name>; flushed on the mod bus RegisterEvent.
        DEF_REG.register(name, () -> serializer);
        // Read sites need the serializer instance itself — the same object NeoForge registers and looks up by id.
        return () -> serializer;
    }

    /** Attach the deferred registry to the mod event bus (mirrors {@code ACAttachmentRegistry.DEF_REG.register(bus)}). */
    public static void register(IEventBus bus) {
        DEF_REG.register(bus);
    }
}
