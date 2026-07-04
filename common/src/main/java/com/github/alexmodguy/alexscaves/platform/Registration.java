package com.github.alexmodguy.alexscaves.platform;

import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * Entry point for creating {@link RegistrationProvider}s. Registry classes declare, for example:
 * <pre>{@code
 * public static final RegistrationProvider<SoundEvent> DEF_REG =
 *         Registration.create(Registries.SOUND_EVENT, AlexsCaves.MODID);
 * }</pre>
 */
public final class Registration {

    private Registration() {
    }

    public static <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        return Services.REGISTRATION.create(registryKey, modid);
    }
}
