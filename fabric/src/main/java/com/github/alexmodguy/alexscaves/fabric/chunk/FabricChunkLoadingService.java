package com.github.alexmodguy.alexscaves.fabric.chunk;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.services.ChunkLoadController;
import com.github.alexmodguy.alexscaves.platform.services.IChunkLoadingService;
import com.google.common.collect.MapMaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Fabric implementation of {@link IChunkLoadingService}, reproducing NeoForge's {@code TicketController}
 * semantics with vanilla 26.2 tickets:
 *
 * <ul>
 *   <li><b>Per-owner tracking:</b> each controller refcounts forced positions per owner (entity UUID or block
 *       position), so one vanilla ticket backs any number of owners and the chunk is only released once the
 *       LAST owner lets go — two beholder eyes forcing the same chunk no longer release it when either
 *       finishes.</li>
 *   <li><b>Ticking:</b> tickets sit at {@link ChunkMap#FORCED_TICKET_LEVEL} (entity ticking) with the
 *       {@code FLAG_SIMULATION} ticket flag — the same level and flags NeoForge's controller tickets use for
 *       both the {@code ticking} and non-ticking flavors, so forced chunks genuinely tick. (NeoForge's
 *       {@code ticking} flag additionally forces natural spawning, which vanilla tickets cannot express; the
 *       flavor is still tracked so add/release pairs must match, as they must on NeoForge.)</li>
 *   <li><b>Transient-on-load:</b> the AC ticket type is registered WITHOUT {@code FLAG_PERSIST}, so AC tickets
 *       are never written to the {@code chunk_tickets} saved data — a crash mid nuke / beholder-eye flight /
 *       occult-gem / remote-detonator countdown cannot leave chunks permanently force-loaded. This matches
 *       upstream 1.20.1, whose ForgeChunkManager callback ({@code ACWorldData.clearLoadedChunksCallback})
 *       discarded ALL of AC's forced chunks on level load, so {@code clearForcedChunksOnLoad} holds for every
 *       controller.</li>
 * </ul>
 */
public class FabricChunkLoadingService implements IChunkLoadingService {

    /** Radius that maps to {@link ChunkMap#FORCED_TICKET_LEVEL} through {@code addTicketWithRadius}. */
    private static final int FORCED_TICKET_RADIUS = ChunkLevel.byStatus(FullChunkStatus.FULL) - ChunkMap.FORCED_TICKET_LEVEL;

    private static TicketType ticketType;

    /**
     * Registers AC's transient forced-chunk ticket type (no {@code FLAG_PERSIST}, no timeout). Called once
     * from {@code AlexsCavesFabric.onInitialize}, while the registries are still writable.
     */
    public static void registerTicketType() {
        if (ticketType == null) {
            ticketType = Registry.register(BuiltInRegistries.TICKET_TYPE,
                    Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "forced"),
                    new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));
        }
    }

    @Override
    public ChunkLoadController createController(Identifier id, boolean clearForcedChunksOnLoad) {
        // Every AC ticket is transient (see the class doc), so clearForcedChunksOnLoad needs no extra work.
        return new FabricChunkLoadController();
    }

    private static final class FabricChunkLoadController implements ChunkLoadController {

        /**
         * Owner bookkeeping, per level: packed chunk pos -> the owners currently holding that chunk. Weak
         * identity keys on the level, so a stopped server's levels drop their bookkeeping along with their
         * (equally transient) tickets. Only ever touched on the server thread, like the vanilla ticket APIs
         * it guards.
         */
        private final Map<ServerLevel, Map<Long, Set<OwnerTicket>>> forced = new MapMaker().weakKeys().makeMap();

        /** One owner's hold on one chunk. The ticking flavor is part of the identity, as on NeoForge. */
        private record OwnerTicket(Object owner, boolean ticking) {
        }

        @Override
        public void forceChunk(ServerLevel level, Entity owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
            forceChunk(level, (Object) owner.getUUID(), chunkX, chunkZ, add, ticking);
        }

        @Override
        public void forceChunk(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
            forceChunk(level, (Object) owner.immutable(), chunkX, chunkZ, add, ticking);
        }

        private void forceChunk(ServerLevel level, Object ownerKey, int chunkX, int chunkZ, boolean add, boolean ticking) {
            if (ticketType == null) {
                throw new IllegalStateException("Alex's Caves chunk-loading ticket type was never registered");
            }
            ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
            long packedPos = chunkPos.pack();
            Map<Long, Set<OwnerTicket>> byChunk = forced.computeIfAbsent(level, l -> new HashMap<>());
            OwnerTicket ownerTicket = new OwnerTicket(ownerKey, ticking);
            if (add) {
                Set<OwnerTicket> owners = byChunk.computeIfAbsent(packedPos, c -> new HashSet<>());
                if (owners.isEmpty()) {
                    level.getChunkSource().addTicketWithRadius(ticketType, chunkPos, FORCED_TICKET_RADIUS);
                }
                owners.add(ownerTicket);
            } else {
                Set<OwnerTicket> owners = byChunk.get(packedPos);
                if (owners != null && owners.remove(ownerTicket) && owners.isEmpty()) {
                    byChunk.remove(packedPos);
                    level.getChunkSource().removeTicketWithRadius(ticketType, chunkPos, FORCED_TICKET_RADIUS);
                }
            }
        }
    }
}
