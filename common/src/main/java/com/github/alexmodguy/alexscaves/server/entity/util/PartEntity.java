package com.github.alexmodguy.alexscaves.server.entity.util;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;

/**
 * Loader-agnostic copy of NeoForge's {@code net.neoforged.neoforge.entity.PartEntity}. NeoForge's class
 * is trivial (a parent-referencing Entity); the actual multipart collision/pick integration lives in the level
 * and is provided per-loader (NeoForge/Fabric mixins) keyed off {@link IMultipartEntity}. This lives in AC (not
 * Citadel) because Citadel provides no multipart support.
 */
public abstract class PartEntity<T extends Entity> extends Entity {
    private final T parent;

    public PartEntity(T parent) {
        super(parent.getType(), parent.level());
        this.parent = parent;
    }

    public T getParent() {
        return parent;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        throw new UnsupportedOperationException();
    }
}
