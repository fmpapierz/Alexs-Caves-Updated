package com.github.alexmodguy.alexscaves.neoforge.network;

import com.github.alexmodguy.alexscaves.platform.services.IPayloadRegistrar;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.function.BiConsumer;

/**
 * Adapts Alex's Caves' loader-agnostic {@link IPayloadRegistrar} onto NeoForge's
 * {@code PayloadRegistrar} (from {@code RegisterPayloadHandlersEvent}), wrapping each handler's
 * {@code IPayloadContext} in a {@link NetworkContext}.
 */
public class NeoForgePayloadRegistrar implements IPayloadRegistrar {

    private final PayloadRegistrar registrar;

    public NeoForgePayloadRegistrar(PayloadRegistrar registrar) {
        this.registrar = registrar;
    }

    @Override
    public <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
                                                            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                            BiConsumer<T, NetworkContext> handler) {
        registrar.playToClient(type, codec, (payload, ctx) -> handler.accept(payload, wrap(ctx)));
    }

    @Override
    public <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
                                                            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                            BiConsumer<T, NetworkContext> handler) {
        registrar.playToServer(type, codec, (payload, ctx) -> handler.accept(payload, wrap(ctx)));
    }

    @Override
    public <T extends CustomPacketPayload> void bidirectional(CustomPacketPayload.Type<T> type,
                                                              StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                              BiConsumer<T, NetworkContext> handler) {
        registrar.playBidirectional(type, codec, (payload, ctx) -> handler.accept(payload, wrap(ctx)));
    }

    private static NetworkContext wrap(IPayloadContext ctx) {
        return new NetworkContext() {
            @Override
            public Player player() {
                return ctx.player();
            }

            @Override
            public boolean isClientbound() {
                return ctx.flow().isClientbound();
            }

            @Override
            public void enqueueWork(Runnable task) {
                ctx.enqueueWork(task);
            }
        };
    }
}
