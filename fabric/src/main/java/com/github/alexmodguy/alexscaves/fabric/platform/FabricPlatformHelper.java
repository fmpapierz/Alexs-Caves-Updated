package com.github.alexmodguy.alexscaves.fabric.platform;

import com.github.alexmodguy.alexscaves.platform.services.IPlatformHelper;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric implementation of {@link IPlatformHelper}. */
public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }
}
