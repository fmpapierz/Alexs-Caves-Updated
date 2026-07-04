package com.github.alexmodguy.alexscaves.fabric;

import net.fabricmc.api.ModInitializer;

/**
 * Fabric entrypoint for Alex's Caves.
 *
 * <p>Phase F scaffold placeholder. The mod's actual content still lives in the {@code :neoforge}
 * module; it is being migrated into {@code :common} behind ServiceLoader platform services, at
 * which point this initializer will bootstrap the common bus/registries on the Fabric side.
 */
public class AlexsCavesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // No-op until common code is wired up behind platform services (Phase F).
    }
}
