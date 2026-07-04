package com.github.alexmodguy.alexscaves.fabric.network;

import com.github.alexmodguy.alexscaves.platform.services.INetworkService;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Fabric implementation of {@link INetworkService}, backed by Fabric API networking. */
public class FabricNetworkService implements INetworkService {

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        // Isolated so the client-only ClientPlayNetworking class is not loaded on a dedicated server.
        ClientSender.sendToServer(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload) {
        for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            ServerPlayNetworking.send(player, payload);
        }
        if (entity instanceof ServerPlayer self) {
            ServerPlayNetworking.send(self, payload);
        }
    }

    private static final class ClientSender {
        private static void sendToServer(CustomPacketPayload payload) {
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(payload);
        }
    }
}
