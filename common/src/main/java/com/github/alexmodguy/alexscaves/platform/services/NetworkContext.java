package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.world.entity.player.Player;

/**
 * Loader-agnostic context handed to a payload handler — the multiloader replacement for NeoForge's
 * {@code IPayloadContext}. Alex's Caves' packet handlers only need these three operations.
 */
public interface NetworkContext {

    /** The player associated with this packet (the receiver on the client, the sender on the server). */
    Player player();

    /** Whether the packet is travelling server → client. */
    boolean isClientbound();

    /** Runs {@code task} on the receiving side's main thread. */
    void enqueueWork(Runnable task);
}
