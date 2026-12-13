package com.github.alexmodguy.alexscaves.server.entity.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Loader-agnostic body-part ray-tracing for AC's multipart mobs.
 *
 * <p>AC's parts are virtual sub-entities of AC's own {@link PartEntity} type (not NeoForge's), so they are not in
 * the level's entity list and NeoForge's native multipart is deliberately not engaged (see {@link IMultipartEntity}
 * — {@code isMultipart()} no longer collides with NeoForge's {@code isMultipartEntity()}). To keep the parts
 * pickable (attack / interact / projectile hits), each loader mixes into
 * {@code ProjectileUtil.getEntityHitResult(Level, Entity, ...)} and calls {@link #includePartHits} so a closer part
 * hit supersedes the vanilla nearest-entity hit. Downstream interaction is handled by AC's own
 * {@code MultipartEntityMessage} (keyed on the parent's id), so no server-side part-id resolution is needed.
 */
public final class MultipartHitHelper {

    /** Extra reach when searching for multipart parents: a parent's body may sit outside the ray box while a part reaches in. */
    private static final double PARENT_SEARCH_MARGIN = 32.0D;

    /**
     * Every multipart parent in one server level, collected once per tick. Searching the level for each projectile
     * instead reads every entity within {@link #PARENT_SEARCH_MARGIN} each time, so the cost grows with the square of
     * the number of projectiles in one place.
     */
    private record Parents(ServerLevel level, int tick, List<Entity> entities) {
    }

    /** Weak so that this field never keeps a closed level in memory. Server thread only. */
    private static WeakReference<Parents> lastParents = new WeakReference<>(null);

    private MultipartHitHelper() {
    }

    private static List<Entity> findParents(Level level, Entity source, AABB area) {
        if (!(level instanceof ServerLevel serverLevel) || !serverLevel.getServer().isSameThread()) {
            return level.getEntities(source, area, e -> e instanceof IMultipartEntity);
        }
        int tick = serverLevel.getServer().getTickCount();
        Parents parents = lastParents.get();
        if (parents == null || parents.level != serverLevel || parents.tick != tick) {
            List<Entity> found = new ArrayList<>();
            for (Entity entity : serverLevel.getAllEntities()) {
                if (entity instanceof IMultipartEntity) {
                    found.add(entity);
                }
            }
            parents = new Parents(serverLevel, tick, found);
            lastParents = new WeakReference<>(parents);
        }
        List<Entity> near = new ArrayList<>(0);
        for (Entity entity : parents.entities) {
            if (entity != source && !entity.isRemoved() && entity.getBoundingBox().intersects(area)) {
                near.add(entity);
            }
        }
        return near;
    }

    /**
     * Returns whichever is closer to {@code from}: the vanilla nearest-entity hit, or the nearest AC multipart part
     * along the {@code from -> to} segment. Never returns a part farther than {@code vanillaHit}.
     */
    public static EntityHitResult includePartHits(Level level, Entity source, Vec3 from, Vec3 to, AABB searchArea,
                                                  Predicate<Entity> matching, float entityMargin, EntityHitResult vanillaHit) {
        double nearest = vanillaHit == null ? Double.MAX_VALUE : from.distanceToSqr(vanillaHit.getLocation());
        EntityHitResult best = vanillaHit;
        AABB parentSearch = searchArea.inflate(PARENT_SEARCH_MARGIN);
        for (Entity parent : findParents(level, source, parentSearch)) {
            PartEntity<?>[] parts = ((IMultipartEntity) parent).getMultiParts();
            if (parts == null) {
                continue;
            }
            for (PartEntity<?> part : parts) {
                if (part == null || part == source || !matching.test(part)) {
                    continue;
                }
                AABB bb = part.getBoundingBox().inflate(entityMargin);
                Optional<Vec3> clip = bb.clip(from, to);
                if (clip.isPresent()) {
                    double dd = from.distanceToSqr(clip.get());
                    if (dd < nearest) {
                        nearest = dd;
                        best = new EntityHitResult(part, clip.get());
                    }
                }
            }
        }
        return best;
    }
}
