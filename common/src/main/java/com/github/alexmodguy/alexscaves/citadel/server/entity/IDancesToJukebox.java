package com.github.alexmodguy.alexscaves.citadel.server.entity;

import net.minecraft.core.BlockPos;

/** Vendored Citadel interface for mobs that dance to a nearby jukebox. */
public interface IDancesToJukebox {

    void setDancing(boolean dancing);

    void setJukeboxPos(BlockPos pos);

    default void onClientPlayMusicDisc(int entityId, BlockPos pos, boolean dancing) {
        // TODO(F-network): the client->server DanceJukeboxMessage (ClientPacketDistributor.sendToServer) is
        // dropped for the loader-neutral vendored copy; route via Services.NETWORK when the Citadel messages
        // are migrated to AC payloads. Local state is still set below.
        this.setDancing(dancing);
        if (dancing) {
            this.setJukeboxPos(pos);
        } else {
            this.setJukeboxPos(null);
        }
    }
}
