package com.github.alexmodguy.alexscaves.fabric.data;

import com.github.alexmodguy.alexscaves.platform.services.IEntityDataService;
import com.google.common.collect.MapMaker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Fabric implementation of {@link IEntityDataService} — the analogue of NeoForge's
 * {@code Entity#getPersistentData}, which carries AC's free-form per-entity NBT (totem-possession flags,
 * watcher player data, spelunkery-table tutorial progress).
 *
 * <p>The live tag sits in an identity-keyed weak map. NOT a {@code WeakHashMap}: vanilla
 * {@code Entity.equals/hashCode} are {@code getId()}-based, which would collapse the client and server copies
 * of one entity (identical ids under an integrated server) — and same-id entities in different dimensions —
 * onto a single shared tag; Guava's {@code weakKeys()} compares keys by identity (see
 * {@code FabricMagneticDataService} for the same trap).
 *
 * <p>Persistence across save/load is wired by two Fabric mixins: {@code EntityPersistentDataMixin} writes the
 * tag into entity NBT under {@link #SAVED_TAG_KEY} on {@code Entity#saveWithoutId} and restores it on
 * {@code Entity#load} (players included — both the player save path and the login path go through those
 * methods), and {@code ServerPlayerRestoreFromMixin} carries the {@link #PERSISTED_NBT_TAG} sub-compound
 * across player respawn exactly as NeoForge's {@code ServerPlayer#restoreFrom} patch does.
 */
public class FabricEntityDataService implements IEntityDataService {

    /** NBT key the per-entity tag is saved under — the Fabric parallel of NeoForge's {@code "NeoForgeData"}. */
    public static final String SAVED_TAG_KEY = "AlexsCavesData";

    private static final Map<Entity, CompoundTag> STORE = new MapMaker().weakKeys().makeMap();

    @Override
    public CompoundTag getPersistentData(Entity entity) {
        return STORE.computeIfAbsent(entity, e -> new CompoundTag());
    }

    /** The entity's tag if it exists and holds data, else {@code null}. For the save mixin. */
    @Nullable
    public static CompoundTag getExistingData(Entity entity) {
        CompoundTag tag = STORE.get(entity);
        return tag == null || tag.isEmpty() ? null : tag;
    }

    /** Replaces the entity's tag wholesale. For the load mixin. */
    public static void setPersistentData(Entity entity, CompoundTag tag) {
        STORE.put(entity, tag);
    }
}
