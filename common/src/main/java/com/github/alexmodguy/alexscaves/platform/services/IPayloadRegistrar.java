package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.function.BiConsumer;

/**
 * A loader-agnostic payload registration sink. Each loader supplies an implementation and drives
 * {@link com.github.alexmodguy.alexscaves.server.message.ACNetworkPayloads#register} at the point in
 * its lifecycle where custom packets may be registered (NeoForge: {@code RegisterPayloadHandlersEvent};
 * Fabric: mod init via {@code PayloadTypeRegistry} + {@code *PlayNetworking} receivers).
 *
 * <p>Handlers receive a {@link NetworkContext}; the implementation is responsible for invoking them on
 * the correct side.
 */
public interface IPayloadRegistrar {

    <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
                                                     StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                     BiConsumer<T, NetworkContext> handler);

    <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
                                                     StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                     BiConsumer<T, NetworkContext> handler);

    <T extends CustomPacketPayload> void bidirectional(CustomPacketPayload.Type<T> type,
                                                       StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                       BiConsumer<T, NetworkContext> handler);
}
