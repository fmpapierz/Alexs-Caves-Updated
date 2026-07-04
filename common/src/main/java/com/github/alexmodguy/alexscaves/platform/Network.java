package com.github.alexmodguy.alexscaves.platform;

import com.github.alexmodguy.alexscaves.platform.services.INetworkService;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Convenience entry point for sending Alex's Caves packets loader-agnostically. */
public final class Network {

    private Network() {
    }

    private static INetworkService service() {
        return Services.NETWORK;
    }

    public static void sendToServer(CustomPacketPayload payload) {
        service().sendToServer(payload);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        service().sendToPlayer(player, payload);
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload) {
        service().sendToPlayersTrackingEntityAndSelf(entity, payload);
    }
}
