package com.github.alexmodguy.alexscaves.citadel.server.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.message.DanceToJukeboxMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/** Vendored Citadel interface for mobs that dance to a nearby jukebox. */
public interface IDancesToJukebox {

    void setDancing(boolean dancing);

    void setJukeboxPos(BlockPos pos);

    /**
     * Called from {@code LivingEntity#setRecordPlayingNearby}, which vanilla only fires on the client
     * ({@code LevelEventHandler#notifyNearbyEntities}). The local state is set right away so the mob starts moving
     * to the beat without a round trip, and the server is told as well — it owns the synched dancing flag that
     * reaches every other player, and the {@code travel} override that roots the mob in place.
     */
    default void onClientPlayMusicDisc(int entityId, BlockPos pos, boolean dancing) {
        if (!(this instanceof Entity entity) || entity.level().isClientSide()) {
            AlexsCaves.sendMSGToServer(new DanceToJukeboxMessage(entityId, dancing, pos));
        }
        this.setDancing(dancing);
        if (dancing) {
            this.setJukeboxPos(pos);
        } else {
            this.setJukeboxPos(null);
        }
    }
}
