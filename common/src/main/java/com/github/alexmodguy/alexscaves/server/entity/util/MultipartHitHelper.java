package com.github.alexmodguy.alexscaves.server.entity.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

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

    private MultipartHitHelper() {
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
        for (Entity parent : level.getEntities(source, parentSearch, e -> e instanceof IMultipartEntity)) {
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
