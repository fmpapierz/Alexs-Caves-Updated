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

    @Override
    public net.minecraft.server.MinecraftServer getCurrentServer() {
        // TODO(F7-fabric): capture the server via ServerLifecycleEvents.SERVER_STARTING/STOPPING into a static
        // holder. Null is safe here: the vendored pathfinding thread-factory handles a null work-queue.
        return null;
    }
}
