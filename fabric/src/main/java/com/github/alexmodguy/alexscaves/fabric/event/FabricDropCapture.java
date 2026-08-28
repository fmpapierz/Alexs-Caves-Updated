package com.github.alexmodguy.alexscaves.fabric.event;

import com.google.common.collect.MapMaker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Fabric drop capture — the analogue of NeoForge's {@code Entity#captureDrops} patch. While a capture is
 * active for an entity, {@code EntityDropCaptureMixin} diverts every {@link ItemEntity} the entity spawns
 * through {@code Entity#spawnAtLocation} into the capture list instead of adding it to the level.
 * {@code GumWormEntity.dropAllDeathLoot} uses this (via {@code Services.EVENT_HOOKS}) to float its death loot
 * to the surface.
 *
 * <p>Captures are begun and ended within one server-thread call ({@code dropAllDeathLoot}); the map is
 * identity-keyed and weak so an entity removed mid-capture can never pin itself.
 */
public final class FabricDropCapture {

    private static final Map<LivingEntity, List<ItemEntity>> ACTIVE = new MapMaker().weakKeys().makeMap();

    private FabricDropCapture() {
    }

    /** Starts (or restarts) capturing {@code entity}'s spawned drops. */
    public static void begin(LivingEntity entity) {
        ACTIVE.put(entity, new ArrayList<>());
    }

    /** Stops capturing and returns everything diverted since {@link #begin}. */
    public static Collection<ItemEntity> end(LivingEntity entity) {
        List<ItemEntity> captured = ACTIVE.remove(entity);
        return captured == null ? List.of() : captured;
    }

    /** The active capture list for {@code entity}, or {@code null} when it is not capturing. */
    @Nullable
    public static List<ItemEntity> getActiveCapture(Entity entity) {
        return entity instanceof LivingEntity living ? ACTIVE.get(living) : null;
    }
}
