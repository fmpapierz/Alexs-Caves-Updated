package com.github.alexmodguy.alexscaves.platform;

import com.github.alexmodguy.alexscaves.platform.services.ChunkLoadController;
import net.minecraft.resources.Identifier;

/** Convenience entry point for creating {@link ChunkLoadController}s. */
public final class ChunkLoading {

    private ChunkLoading() {
    }

    public static ChunkLoadController createController(Identifier id, boolean clearForcedChunksOnLoad) {
        return Services.CHUNK_LOADING.createController(id, clearForcedChunksOnLoad);
    }
}
