package com.github.alexmodguy.alexscaves.fabric.attachment;

import com.github.alexmodguy.alexscaves.platform.services.IMagneticDataService;
import com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityData;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Fabric implementation of {@link IMagneticDataService}. Fabric has no direct analogue of NeoForge's serialised,
 * copy-on-death entity attachments, so this keeps a live per-entity store in a weak map (entries are GC'd with the
 * entity). This is enough for the client-side magnetic sync to hold a mutable instance; persistence/death-copy and
 * the server-side magnetic tick will be wired with a Fabric mixin in a later pass.
 */
public class FabricMagneticDataService implements IMagneticDataService {

    private static final Map<Entity, MagneticEntityData> STORE = Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public MagneticEntityData get(Entity entity) {
        return STORE.computeIfAbsent(entity, e -> new MagneticEntityData(0f, 0f, 0f, Direction.DOWN));
    }
}
