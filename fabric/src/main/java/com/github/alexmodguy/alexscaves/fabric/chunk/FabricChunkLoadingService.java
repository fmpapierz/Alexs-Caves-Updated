package com.github.alexmodguy.alexscaves.fabric.chunk;

import com.github.alexmodguy.alexscaves.platform.services.ChunkLoadController;
import com.github.alexmodguy.alexscaves.platform.services.IChunkLoadingService;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Fabric implementation of {@link IChunkLoadingService}. Fabric has no owner-scoped ticket controller,
 * so this uses the vanilla {@link ServerLevel#setChunkForced} API keyed only by chunk position.
 *
 * <p>TODO(F7-chunk): the {@code owner}, {@code ticking} and transient-on-load semantics of NeoForge's
 * {@code TicketController} are not yet reproduced (vanilla forced chunks are per-position and
 * persistent). Refine with per-owner region tickets once Fabric content is running and this can be
 * exercised.
 */
public class FabricChunkLoadingService implements IChunkLoadingService {

    @Override
    public ChunkLoadController createController(Identifier id, boolean clearForcedChunksOnLoad) {
        return new FabricChunkLoadController();
    }

    private static final class FabricChunkLoadController implements ChunkLoadController {

        @Override
        public void forceChunk(ServerLevel level, Entity owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
            level.setChunkForced(chunkX, chunkZ, add);
        }

        @Override
        public void forceChunk(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
            level.setChunkForced(chunkX, chunkZ, add);
        }
    }
}
