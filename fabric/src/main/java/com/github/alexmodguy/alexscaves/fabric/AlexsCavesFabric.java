package com.github.alexmodguy.alexscaves.fabric;

import com.github.alexmodguy.alexscaves.platform.Services;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric entrypoint for Alex's Caves.
 *
 * <p>Phase F scaffold. The mod's content still lives in {@code :neoforge} and is being migrated into
 * {@code :common} behind platform services. This initializer currently exercises the platform-service
 * layer (ServiceLoader resolution on Fabric) so the Fabric side is verified end-to-end as services and
 * common code move over; the registration/network/event wiring is added here as each subsystem lands
 * in {@code :common}.
 */
public class AlexsCavesFabric implements ModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("alexscaves");

    @Override
    public void onInitialize() {
        LOGGER.info("Alex's Caves (Fabric) initialising on platform {} ({} environment)",
                Services.PLATFORM.getPlatformName(), Services.PLATFORM.getEnvironmentName());
        // Verify the other platform services resolve on Fabric (ServiceLoader wiring).
        LOGGER.info("Alex's Caves platform services resolved: registration={}, network={}",
                Services.REGISTRATION.getClass().getSimpleName(),
                Services.NETWORK.getClass().getSimpleName());
    }
}
