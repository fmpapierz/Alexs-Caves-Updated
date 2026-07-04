package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import java.util.Collection;
import java.util.function.Supplier;

/**
 * A loader-agnostic registration handle for a single registry — the multiloader replacement for
 * NeoForge's {@code DeferredRegister}. One instance is created per (registry, mod id) via
 * {@link com.github.alexmodguy.alexscaves.platform.Registration#create}.
 *
 * <p>On NeoForge this wraps a {@code DeferredRegister} whose entries register when the mod bus
 * fires; on Fabric it registers directly into the vanilla {@link Registry}. In both cases the
 * returned {@link RegistryObject}s behave identically to callers.
 *
 * @param <T> the registry's element type
 */
public interface RegistrationProvider<T> {

    /**
     * Registers an object under {@code name} in this provider's registry.
     *
     * @param name     the path of the object's id (namespace is the provider's mod id)
     * @param supplier factory for the object; on Fabric it is invoked immediately, on NeoForge
     *                 when the registration event fires
     * @return a handle to the registered object
     */
    <R extends T> RegistryObject<T, R> register(String name, Supplier<R> supplier);

    /** All objects registered through this provider so far. */
    Collection<RegistryObject<T, ? extends T>> getEntries();

    /** The registry this provider registers into. */
    ResourceKey<? extends Registry<T>> getRegistryKey();
}
