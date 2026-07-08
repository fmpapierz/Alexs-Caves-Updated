package com.github.alexmodguy.alexscaves.citadel.entity;

/**
 * Implemented by entities that own {@link PartEntity} sub-parts. The loader modules bridge this to their native
 * multipart handling: NeoForge maps it onto IEntityExtension#getParts()/isMultipartEntity via a mixin; Fabric
 * provides a mixin-based collision/pick implementation.
 */
public interface IMultipartEntity {
    PartEntity<?>[] getMultiParts();

    default boolean isMultipartEntity() {
        return true;
    }
}
