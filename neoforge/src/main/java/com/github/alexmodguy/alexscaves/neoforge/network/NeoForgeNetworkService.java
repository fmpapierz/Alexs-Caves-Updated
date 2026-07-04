package com.github.alexmodguy.alexscaves.neoforge.network;

import com.github.alexmodguy.alexscaves.platform.services.INetworkService;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** NeoForge implementation of {@link INetworkService}, backed by {@code PacketDistributor}. */
public class NeoForgeNetworkService implements INetworkService {

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        // 26.2: client -> server send moved to the client-only ClientPacketDistributor; isolate it so the
        // class is not loaded on a dedicated server.
        ClientSender.sendToServer(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, payload);
    }

    private static final class ClientSender {
        private static void sendToServer(CustomPacketPayload payload) {
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
        }
    }
}
