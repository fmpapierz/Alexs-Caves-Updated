package com.github.alexmodguy.alexscaves.neoforge.platform;

import com.github.alexmodguy.alexscaves.platform.services.IPlatformHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;

/** NeoForge implementation of {@link IPlatformHelper}. */
public class NeoForgePlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "NeoForge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        // 26.2: FMLLoader is instance-based; the running loader is FMLLoader.getCurrent().
        return !FMLLoader.getCurrent().isProduction();
    }

    @Override
    public net.minecraft.server.MinecraftServer getCurrentServer() {
        return net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
    }
}
