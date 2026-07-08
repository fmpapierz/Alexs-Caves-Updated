package com.github.alexmodguy.alexscaves.neoforge.attachment;

import com.github.alexmodguy.alexscaves.platform.services.IMagneticDataService;
import com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityData;
import net.minecraft.world.entity.Entity;

/**
 * NeoForge implementation of {@link IMagneticDataService}, backed by the {@code AttachmentType} in
 * {@link ACAttachmentRegistry}. {@code getData} auto-creates the attachment from its default supplier, so the
 * returned instance is always non-null and live.
 */
public class NeoForgeMagneticDataService implements IMagneticDataService {

    @Override
    public MagneticEntityData get(Entity entity) {
        return entity.getData(ACAttachmentRegistry.MAGNETIC_DATA);
    }
}
