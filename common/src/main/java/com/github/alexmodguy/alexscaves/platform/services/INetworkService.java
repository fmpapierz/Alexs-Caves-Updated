package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Loader-agnostic packet sending — the multiloader replacement for NeoForge's {@code PacketDistributor}
 * / {@code ClientPacketDistributor}. Resolved via
 * {@link com.github.alexmodguy.alexscaves.platform.Services#NETWORK}.
 */
public interface INetworkService {

    /** Client → server. Only valid to call on the client. */
    void sendToServer(CustomPacketPayload payload);

    /** Server → one player. */
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** Server → every player tracking {@code entity}, including the entity itself if it is a player. */
    void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload);
}
