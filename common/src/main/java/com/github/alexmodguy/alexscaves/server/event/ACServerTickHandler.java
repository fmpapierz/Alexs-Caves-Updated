package com.github.alexmodguy.alexscaves.server.event;

import com.github.alexmodguy.alexscaves.citadel.server.tick.ServerTickRateTracker;
import net.minecraft.server.MinecraftServer;

/**
 * The loader-agnostic server tick. NeoForge drives this from {@code ServerTickEvent.Post}; Fabric from
 * {@code ServerTickEvents.END_SERVER_TICK}.
 */
public final class ACServerTickHandler {

    private ACServerTickHandler() {
    }

    public static void onServerTick(MinecraftServer server) {
        if (!server.isRunning() || server.isShutdown()) {
            return;
        }
        // Ages the tick-rate modifiers (sugar rush's slow motion) and pushes a SyncTickRateMessage to every client
        // as soon as one expires. Nothing else advances them, so without this the server list never empties and the
        // clients never leave slow motion.
        ServerTickRateTracker.getForServer(server).masterTick();
    }
}
