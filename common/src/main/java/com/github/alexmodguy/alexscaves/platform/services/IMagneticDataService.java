package com.github.alexmodguy.alexscaves.platform.services;

import com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityData;
import net.minecraft.world.entity.Entity;

/**
 * Loader-agnostic accessor for the per-entity magnetic-movement data used by magnetic blocks/entities.
 *
 * <p>NeoForge stores it in an {@code AttachmentType} (auto-created from a default, copied on death, serialised);
 * Fabric provides an equivalent per-entity store. Common code (e.g. the client-sync packet handler) reaches the
 * data only through this service, never through a loader-specific attachment API.
 */
public interface IMagneticDataService {

    /**
     * The magnetic data attached to {@code entity}, creating and attaching a default instance if none exists.
     * The returned object is the live, mutable stored instance — mutating it updates the entity's data in place.
     */
    MagneticEntityData get(Entity entity);
}
