package com.github.alexmodguy.alexscaves.fabric.network;

import com.github.alexmodguy.alexscaves.platform.services.IPayloadRegistrar;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Adapts Alex's Caves' loader-agnostic {@link IPayloadRegistrar} onto Fabric API networking. Called
 * from mod init via {@link com.github.alexmodguy.alexscaves.server.message.ACNetworkPayloads#register}.
 *
 * <p>Registers each payload's {@link CustomPacketPayload.Type} in the appropriate
 * {@link PayloadTypeRegistry} direction(s) and wires the <em>server</em> receiver here directly
 * (via {@link ServerPlayNetworking}). Client receivers touch {@code ClientPlayNetworking}, which is
 * {@code @Environment(CLIENT)}, so they must never be classloaded on a dedicated server. To keep this
 * class server-safe, clientbound handlers are stashed into {@link #CLIENT_RECEIVERS} (referencing only
 * common types) and drained later by the client-only {@link FabricClientPayloadReceivers} — which is the
 * only place {@code ClientPlayNetworking} is referenced.
 */
public class FabricPayloadRegistrar implements IPayloadRegistrar {

    /**
     * Client-receiver registrations stashed during {@link com.github.alexmodguy.alexscaves.server.message.ACNetworkPayloads#register}.
     * Drained by {@link FabricClientPayloadReceivers#registerAll()} on the client only. Holds only
     * common types/handlers, so populating it on a dedicated server loads no client-side classes.
     */
    public static final List<ClientReceiver<?>> CLIENT_RECEIVERS = new ArrayList<>();

    @Override
    public <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
                                                            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                            BiConsumer<T, NetworkContext> handler) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        CLIENT_RECEIVERS.add(new ClientReceiver<>(type, handler));
    }

    @Override
    public <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
                                                            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                            BiConsumer<T, NetworkContext> handler) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type,
                (payload, ctx) -> handler.accept(payload, serverContext(ctx.player())));
    }

    @Override
    public <T extends CustomPacketPayload> void bidirectional(CustomPacketPayload.Type<T> type,
                                                              StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                              BiConsumer<T, NetworkContext> handler) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type,
                (payload, ctx) -> handler.accept(payload, serverContext(ctx.player())));
        CLIENT_RECEIVERS.add(new ClientReceiver<>(type, handler));
    }

    /** Builds a server-side {@link NetworkContext} for a receiver already running on the server main thread. */
    private static NetworkContext serverContext(ServerPlayer sender) {
        return new NetworkContext() {
            @Override
            public Player player() {
                return sender;
            }

            @Override
            public boolean isClientbound() {
                return false;
            }

            @Override
            public void enqueueWork(Runnable task) {
                // Fabric server receivers run on the server main thread already.
                task.run();
            }
        };
    }

    /**
     * A stashed clientbound receiver: the payload {@link CustomPacketPayload.Type} and the common handler.
     * Deliberately free of any client-side type so it is safe to hold on a dedicated server.
     */
    public record ClientReceiver<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
                                                                BiConsumer<T, NetworkContext> handler) {
    }
}
