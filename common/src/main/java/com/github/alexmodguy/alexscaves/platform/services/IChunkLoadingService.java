package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.resources.Identifier;

/**
 * Platform service that builds {@link ChunkLoadController}s. NeoForge wraps {@code TicketController}
 * (registered via {@code RegisterTicketControllersEvent}); Fabric uses the vanilla forced-chunk API.
 * Resolved through {@link com.github.alexmodguy.alexscaves.platform.Services#CHUNK_LOADING}.
 */
public interface IChunkLoadingService {

    /**
     * @param id                       unique id for this controller
     * @param clearForcedChunksOnLoad  whether all of this controller's forced chunks should be released
     *                                 when a level loads (Alex's Caves' controllers are all transient)
     */
    ChunkLoadController createController(Identifier id, boolean clearForcedChunksOnLoad);
}
