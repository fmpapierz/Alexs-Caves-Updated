package com.github.alexmodguy.alexscaves;

import com.github.alexmodguy.alexscaves.client.config.ACClientConfig;
import com.github.alexmodguy.alexscaves.platform.ChunkLoading;
import com.github.alexmodguy.alexscaves.platform.Network;
import com.github.alexmodguy.alexscaves.platform.Services;
import com.github.alexmodguy.alexscaves.platform.services.ChunkLoadController;
import com.github.alexmodguy.alexscaves.server.CommonProxy;
import com.github.alexmodguy.alexscaves.server.config.ACServerConfig;
import com.github.alexmodguy.alexscaves.server.misc.WebHelper;
import com.mojang.logging.LogUtils;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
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

    /**
     * Populates {@link #MOD_GENERATION_CONFLICTS} with the worldgen-incompatible mod ids (fetched from the
     * upstream repository, with the bundled {@code warning/mod_generation_conflicts.txt} as fallback). Called
     * once per launch by each loader's bootstrap ({@code AlexsCavesNeoForge.commonSetup},
     * {@code AlexsCavesFabric.onInitialize}); the login handlers then warn joining players when one of the
     * listed mods is installed.
     */
    public static void readModIncompatibilities() {
        BufferedReader urlContents = WebHelper.getURLContents(
                "https://raw.githubusercontent.com/AlexModGuy/AlexsCaves/main/src/main/resources/assets/alexscaves/warning/mod_generation_conflicts.txt",
                "assets/alexscaves/warning/mod_generation_conflicts.txt");
        if (urlContents != null) {
            try {
                String line;
                while ((line = urlContents.readLine()) != null) {
                    MOD_GENERATION_CONFLICTS.add(line);
                }
            } catch (IOException e) {
                LOGGER.warn("Failed to load mod conflicts");
            }
        } else {
            LOGGER.warn("Failed to load mod conflicts");
        }
    }
}
