package com.github.alexmodguy.alexscaves.server.entity.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public interface MagneticEntityAccessor {

    float getMagneticDeltaX();

    float getMagneticDeltaY();

    float getMagneticDeltaZ();

    Direction getMagneticAttachmentFace();

    Direction getPrevMagneticAttachmentFace();

    float getAttachmentProgress(float partialTicks);

    void setMagneticDeltaX(float f);

    void setMagneticDeltaY(float f);

    void setMagneticDeltaZ(float f);

    void setMagneticAttachmentFace(Direction dir);

    /**
     * Sends this entity's magnetic state to tracking clients if any setter changed it since the last
     * flush; no-op on the client. Called once at the end of {@code Entity#tick} and once at the end of
     * {@link MagnetUtil#tickMagnetism} (which is the only path FallingBlockEntity gets, since its tick
     * does not call super).
     */
    void flushMagneticSync();

    void postMagnetJump();

    boolean canChangeDirection();

    void stepOnMagnetBlock(BlockPos pos);
}
