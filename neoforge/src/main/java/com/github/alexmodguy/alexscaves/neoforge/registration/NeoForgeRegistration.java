package com.github.alexmodguy.alexscaves.neoforge.registration;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Bridges the loader-agnostic {@link com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider}
 * abstraction to NeoForge's mod event bus.
 *
 * <p>Every {@code DeferredRegister} created through {@link NeoForgeRegistrationFactory} is
 * {@linkplain #enqueue enqueued} here. Because AC's registry classes initialise lazily (some during
 * the mod's static init, some in its constructor), enqueue tolerates being called both before and
 * after the bus is known: registers immediately once the bus is set, otherwise buffers until
 * {@link #finishRegistration} supplies it.
 */
public final class NeoForgeRegistration {

    private static final List<DeferredRegister<?>> PENDING = new ArrayList<>();
    private static IEventBus modBus;

    private NeoForgeRegistration() {
    }

    static synchronized void enqueue(DeferredRegister<?> register) {
        if (modBus != null) {
            register.register(modBus);
        } else {
            PENDING.add(register);
        }
    }

    /**
     * Registers every buffered {@code DeferredRegister} to the mod bus and remembers the bus for any
     * created later. The varargs are only there to force class-initialisation of the passed registry
     * classes (evaluating a static field triggers its class's static init), guaranteeing their
     * {@code DeferredRegister}s exist before we flush.
     */
    public static synchronized void finishRegistration(IEventBus bus, Object... touchRegistries) {
        modBus = bus;
        for (DeferredRegister<?> register : PENDING) {
            register.register(bus);
        }
        PENDING.clear();
    }
}
