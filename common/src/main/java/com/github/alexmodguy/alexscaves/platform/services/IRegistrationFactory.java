package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * Platform service that builds {@link RegistrationProvider}s. Each loader supplies an
 * implementation (NeoForge: {@code DeferredRegister}-backed; Fabric: vanilla-{@code Registry}-backed),
 * resolved through {@link com.github.alexmodguy.alexscaves.platform.Services#REGISTRATION}.
 */
public interface IRegistrationFactory {

    <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modid);
}
