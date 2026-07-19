package com.github.alexmodguy.alexscaves.platform;

import com.github.alexmodguy.alexscaves.platform.services.IChunkLoadingService;
import com.github.alexmodguy.alexscaves.platform.services.IEntityDataSerializerService;
import com.github.alexmodguy.alexscaves.platform.services.IEntityDataService;
import com.github.alexmodguy.alexscaves.platform.services.IEventHooks;
import com.github.alexmodguy.alexscaves.platform.services.IItemAbilityService;
import com.github.alexmodguy.alexscaves.platform.services.IMagneticDataService;
import com.github.alexmodguy.alexscaves.platform.services.INetworkService;
import com.github.alexmodguy.alexscaves.platform.services.IPlatformHelper;
import com.github.alexmodguy.alexscaves.platform.services.IRegistrationFactory;

import java.util.ServiceLoader;

/**
 * Central access point for Alex's Caves' loader-specific platform services.
 *
 * <p>Common code calls e.g. {@code Services.PLATFORM.isModLoaded("citadel")} and the correct
 * per-loader implementation is resolved once at class-load through {@link ServiceLoader}. Each
 * loader module ships a {@code META-INF/services/<interface>} file naming its implementation.
 */
public final class Services {

    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final IRegistrationFactory REGISTRATION = load(IRegistrationFactory.class);
    public static final INetworkService NETWORK = load(INetworkService.class);
    public static final IChunkLoadingService CHUNK_LOADING = load(IChunkLoadingService.class);
    public static final IItemAbilityService ITEM_ABILITY = load(IItemAbilityService.class);
    public static final IMagneticDataService MAGNETIC_DATA = load(IMagneticDataService.class);
    public static final IEventHooks EVENT_HOOKS = load(IEventHooks.class);
    public static final IEntityDataService ENTITY_DATA = load(IEntityDataService.class);
    public static final IEntityDataSerializerService ENTITY_DATA_SERIALIZERS = load(IEntityDataSerializerService.class);

    private Services() {
    }

    /**
     * Loads the single registered implementation of the given service interface.
     *
     * @throws NullPointerException if no implementation is registered for {@code clazz}
     */
    public static <T> T load(Class<T> clazz) {
        final T loadedService = ServiceLoader.load(clazz)
                .findFirst()
                .orElseThrow(() -> new NullPointerException(
                        "Failed to load Alex's Caves platform service for " + clazz.getName()));
        return loadedService;
    }
}
