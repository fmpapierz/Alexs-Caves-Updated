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

    /** Captured by FabricCommonEvents from SERVER_STARTING; cleared on SERVER_STOPPED. */
    private static volatile net.minecraft.server.MinecraftServer currentServer;

    public static void setCurrentServer(net.minecraft.server.MinecraftServer server) {
        currentServer = server;
    }

    @Override
    public net.minecraft.server.MinecraftServer getCurrentServer() {
        return currentServer;
    }
}
