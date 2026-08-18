package com.github.alexmodguy.alexscaves.fabric.attachment;

import com.github.alexmodguy.alexscaves.platform.services.IMagneticDataService;
import com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityData;
import com.google.common.collect.MapMaker;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;

import java.util.Map;

/**
 * Fabric implementation of {@link IMagneticDataService}. Fabric has no direct analogue of NeoForge's serialised,
 * copy-on-death entity attachments, so this keeps a live per-entity store in a weak map (entries are GC'd with the
 * entity).
 *
 * <p>NOTHING ON THE MAGNETISM PATH USES THIS ANY MORE. The per-entity magnetic state (delta + attachment face) now
 * lives in mixin fields on the entity itself, via the {@code :common} {@code EntityMagnetismMixin}, which is what
 * both the tick and the {@code UpdateMagneticDataMessage} handler read and write — the same shape 1.21.1 had with
 * SynchedEntityData: per-entity, synced, not persisted. This class survives only because
 * {@code Services.MAGNETIC_DATA} still exists; it is kept correct rather than left as a trap.
 */
public class FabricMagneticDataService implements IMagneticDataService {

    // NOT WeakHashMap: vanilla Entity.equals/hashCode are getId()-based (Entity.java:421-428 in the 26.2 sources
    // jar), so a WeakHashMap collapses the client copy and the server copy of the same entity (identical ids under
    // an integrated server) — and same-id entities in different dimensions — onto ONE shared record. Guava's
    // weakKeys() map compares keys by IDENTITY, which is what "per entity object" actually means here.
    private static final Map<Entity, MagneticEntityData> STORE = new MapMaker().weakKeys().makeMap();

    @Override
    public MagneticEntityData get(Entity entity) {
        return STORE.computeIfAbsent(entity, e -> new MagneticEntityData(0f, 0f, 0f, Direction.DOWN));
    }
}
