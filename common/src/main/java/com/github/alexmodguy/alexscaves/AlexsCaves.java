package com.github.alexmodguy.alexscaves;

import com.github.alexmodguy.alexscaves.client.config.ACClientConfig;
import com.github.alexmodguy.alexscaves.platform.ChunkLoading;
import com.github.alexmodguy.alexscaves.platform.Network;
import com.github.alexmodguy.alexscaves.platform.Services;
import com.github.alexmodguy.alexscaves.platform.services.ChunkLoadController;
import com.github.alexmodguy.alexscaves.server.CommonProxy;
import com.github.alexmodguy.alexscaves.server.config.ACServerConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Loader-agnostic core of Alex's Caves — the constants, config/proxy handles, and message helpers shared by
 * every loader. The loader-specific bootstraps ({@code AlexsCavesNeoForge} @Mod, {@code AlexsCavesFabric}
 * ModInitializer) populate {@link #PROXY}, {@link #COMMON_CONFIG} and {@link #CLIENT_CONFIG}, then trigger
 * content registration (the vanilla-registry-backed registries register through the platform
 * {@link com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider}).
 */
public class AlexsCaves {

    public static final String MODID = "alexscaves";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final String VERSION = "1.0.0";

    /** Set by the loader bootstrap. On a dedicated server this is a base {@link CommonProxy}. */
    public static CommonProxy PROXY;
    /** Set by the loader bootstrap after building the config for its platform. */
    public static ACServerConfig COMMON_CONFIG;
    public static ACClientConfig CLIENT_CONFIG;

    public static final List<String> MOD_GENERATION_CONFLICTS = new ArrayList<>();

    public static final ChunkLoadController TICKET_CONTROLLER =
            ChunkLoading.createController(Identifier.fromNamespaceAndPath(MODID, "default"), true);

    public static <MSG extends CustomPacketPayload> void sendMSGToServer(MSG message) {
        Network.sendToServer(message);
    }

    public static <MSG extends CustomPacketPayload> void sendMSGToAll(MSG message) {
        MinecraftServer server = Services.PLATFORM.getCurrentServer();
        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                sendNonLocal(message, player);
            }
        }
    }

    public static <MSG extends CustomPacketPayload> void sendNonLocal(MSG msg, ServerPlayer player) {
        Network.sendToPlayer(player, msg);
    }
}
