package com.github.alexmodguy.alexscaves.neoforge.chunk;

import com.github.alexmodguy.alexscaves.platform.services.ChunkLoadController;
import com.github.alexmodguy.alexscaves.platform.services.IChunkLoadingService;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * NeoForge implementation of {@link IChunkLoadingService}, backed by {@code TicketController}.
 *
 * <p>Controllers are created as static fields on their owning classes, so they are collected here as
 * created and registered together when {@link #registerAll} runs during
 * {@code RegisterTicketControllersEvent}.
 */
public class NeoForgeChunkLoadingService implements IChunkLoadingService {

    private static final List<TicketController> PENDING = new ArrayList<>();

    @Override
    public ChunkLoadController createController(Identifier id, boolean clearForcedChunksOnLoad) {
        TicketController controller = clearForcedChunksOnLoad
                ? new TicketController(id, NeoForgeChunkLoadingService::clearAllOnLoad)
                : new TicketController(id);
        PENDING.add(controller);
        return new NeoForgeChunkLoadController(controller);
    }

    /** Registers every controller created so far. The varargs force class-init of the owning classes. */
    public static void registerAll(RegisterTicketControllersEvent event, Object... touchControllers) {
        for (TicketController controller : PENDING) {
            event.register(controller);
        }
    }

    private static void clearAllOnLoad(ServerLevel level, TicketHelper ticketHelper) {
        // All of Alex's Caves' forced chunks are transient — release them when the level loads.
        ticketHelper.getEntityTickets().keySet().forEach(ticketHelper::removeAllTickets);
        ticketHelper.getBlockTickets().keySet().forEach(ticketHelper::removeAllTickets);
    }

    private record NeoForgeChunkLoadController(TicketController controller) implements ChunkLoadController {

        @Override
        public void forceChunk(ServerLevel level, Entity owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
            controller.forceChunk(level, owner, chunkX, chunkZ, add, ticking);
        }

        @Override
        public void forceChunk(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
            controller.forceChunk(level, owner, chunkX, chunkZ, add, ticking);
        }
    }
}
