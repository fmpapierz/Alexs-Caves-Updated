package com.github.alexmodguy.alexscaves.fabric.network;

import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/**
 * Client-only sink that drains {@link FabricPayloadRegistrar#CLIENT_RECEIVERS} and wires each stashed
 * clientbound (and bidirectional) handler to {@link ClientPlayNetworking}. This is the <em>only</em>
 * class that references {@code ClientPlayNetworking}, so it must be invoked exclusively on the physical
 * client (guard the call with {@code FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT}).
 */
public final class FabricClientPayloadReceivers {

    private FabricClientPayloadReceivers() {
    }

    public static void registerAll() {
        for (FabricPayloadRegistrar.ClientReceiver<?> receiver : FabricPayloadRegistrar.CLIENT_RECEIVERS) {
            register(receiver);
        }
    }

    private static <T extends CustomPacketPayload> void register(FabricPayloadRegistrar.ClientReceiver<T> receiver) {
        ClientPlayNetworking.registerGlobalReceiver(receiver.type(),
                (payload, ctx) -> receiver.handler().accept(payload, clientContext(ctx.player())));
    }

    /** Builds a client-side {@link NetworkContext} for a receiver already running on the client main thread. */
    private static NetworkContext clientContext(Player receiver) {
        return new NetworkContext() {
            @Override
            public Player player() {
                return receiver;
            }

            @Override
            public boolean isClientbound() {
                return true;
            }

            @Override
            public void enqueueWork(Runnable task) {
                // Fabric client play receivers run on the client main thread already.
                task.run();
            }
        };
    }
}
