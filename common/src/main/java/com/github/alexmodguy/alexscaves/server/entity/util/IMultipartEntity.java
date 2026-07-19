package com.github.alexmodguy.alexscaves.server.entity.util;

/**
 * Implemented by entities that own {@link PartEntity} sub-parts. AC's parts are virtual sub-entities of AC's own
 * {@link PartEntity} type (not NeoForge's), so native multipart is deliberately NOT engaged — {@code isMultipart()}
 * is intentionally named to avoid colliding with NeoForge's {@code IEntityExtension#isMultipartEntity()} (which,
 * left engaged, would make NeoForge iterate its own null {@code getParts()} and crash on spawn). Body-part picking
 * is instead provided loader-agnostically by each loader's {@code ProjectileUtilMixin} +
 * {@link MultipartHitHelper}, and interaction is routed through {@code MultipartEntityMessage} (keyed on the parent
 * id). Lives in AC (not Citadel) — Citadel has no multipart support.
 */
public interface IMultipartEntity {
    PartEntity<?>[] getMultiParts();

    default boolean isMultipart() {
        return true;
    }
}
