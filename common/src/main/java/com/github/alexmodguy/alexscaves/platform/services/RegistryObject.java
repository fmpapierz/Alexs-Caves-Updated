package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.function.Supplier;

/**
 * A loader-agnostic handle to a registered object — the multiloader replacement for NeoForge's
 * {@code DeferredHolder}. It is a {@link Supplier} of the registered value; a {@link Holder} view is
 * available via {@link #asHolder()} (vanilla's {@code Holder} is a sealed interface, so this type
 * cannot itself be a {@code Holder} in common code).
 *
 * @param <T> the registry's element type (e.g. {@code Block})
 * @param <R> the concrete registered type (e.g. a specific {@code Block} subclass)
 */
public interface RegistryObject<T, R extends T> extends Supplier<R> {

    /** The registered value. On NeoForge this resolves after the registration event fires. */
    @Override
    R get();

    /** This object viewed as a {@link Holder} for the registry element type. */
    Holder<T> asHolder();

    /** The resource key of the registered object. */
    ResourceKey<T> getKey();

    /** The id of the registered object. */
    Identifier getId();
}
