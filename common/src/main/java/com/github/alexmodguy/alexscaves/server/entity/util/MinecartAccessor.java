package com.github.alexmodguy.alexscaves.server.entity.util;

public interface MinecartAccessor {

    boolean isOnMagLevRail();

    /**
     * Smoothed 0..1 blend of how far the cart has risen onto a MagLev rail, for the renderer to lift the model
     * off the track. Defaulted so Fabric -- where no mixin implements this duck yet -- reads a safe zero rather
     * than needing its own implementation.
     */
    default float getMagLevProgress(float partialTicks) {
        return 0.0F;
    }
}
