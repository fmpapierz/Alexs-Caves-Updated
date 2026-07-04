package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Loader-agnostic force-loader for chunks owned by an entity or a block position — the multiloader
 * replacement for NeoForge's {@code TicketController}. Created via
 * {@link com.github.alexmodguy.alexscaves.platform.ChunkLoading#createController}.
 */
public interface ChunkLoadController {

    /**
     * Adds or removes a forced-chunk ticket owned by {@code owner}.
     *
     * @param add     {@code true} to force-load, {@code false} to release
     * @param ticking whether the forced chunk should tick
     */
    void forceChunk(ServerLevel level, Entity owner, int chunkX, int chunkZ, boolean add, boolean ticking);

    void forceChunk(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking);
}
