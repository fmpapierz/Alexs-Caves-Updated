package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.server.entity.IDancesToJukebox;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * AC replacement for Citadel's DanceJukeboxMessage. Only the client is told that a jukebox started or stopped
 * playing near a mob ({@code LevelEventHandler#notifyNearbyEntities} → {@code LivingEntity#setRecordPlayingNearby}),
 * so the client forwards that to the server: the dancing flag lives in synched entity data, and only the server
 * copy replicates to every other player and stops the mob's movement in {@code travel}.
 *
 * @see IDancesToJukebox#onClientPlayMusicDisc(int, BlockPos, boolean)
 */
public class DanceToJukeboxMessage implements CustomPacketPayload {

    /** The mob must be within this many blocks of the jukebox — the same radius its tick uses to stop dancing. */
    private static final double DANCE_RANGE = 15.0D;
    /**
     * How far the sender may be from the jukebox. Jukebox level events only reach players within 64 blocks, so
     * anything further away is a client that could not have heard the disc.
     */
    private static final double SENDER_RANGE = 64.0D;

    public static final CustomPacketPayload.Type<DanceToJukeboxMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "dance_to_jukebox"));

    public static final StreamCodec<FriendlyByteBuf, DanceToJukeboxMessage> CODEC =
            StreamCodec.ofMember(DanceToJukeboxMessage::write, DanceToJukeboxMessage::read);

    private final int entityId;
    private final boolean dancing;
    private final BlockPos jukeboxPos;

    public DanceToJukeboxMessage(int entityId, boolean dancing, BlockPos jukeboxPos) {
        this.entityId = entityId;
        this.dancing = dancing;
        this.jukeboxPos = jukeboxPos;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static DanceToJukeboxMessage read(FriendlyByteBuf buf) {
        return new DanceToJukeboxMessage(buf.readInt(), buf.readBoolean(), buf.readBlockPos());
    }

    public static void write(DanceToJukeboxMessage message, FriendlyByteBuf buf) {
        buf.writeInt(message.entityId);
        buf.writeBoolean(message.dancing);
        buf.writeBlockPos(message.jukeboxPos);
    }

    public static void handle(DanceToJukeboxMessage message, NetworkContext context) {
        if (context.isClientbound()) {
            return;
        }
        context.enqueueWork(() -> {
            Player sender = context.player();
            if (sender == null) {
                return;
            }
            Level level = sender.level();
            if (!sender.blockPosition().closerThan(message.jukeboxPos, SENDER_RANGE)) {
                return;
            }
            Entity target = level.getEntity(message.entityId);
            if (!(target instanceof IDancesToJukebox dancer)) {
                return;
            }
            if (message.dancing) {
                if (!level.hasChunkAt(message.jukeboxPos)
                        || !level.getBlockState(message.jukeboxPos).is(Blocks.JUKEBOX)
                        || !message.jukeboxPos.closerToCenterThan(target.position(), DANCE_RANGE)) {
                    return;
                }
                dancer.setDancing(true);
                dancer.setJukeboxPos(message.jukeboxPos);
            } else {
                dancer.setDancing(false);
                dancer.setJukeboxPos(null);
            }
        });
    }
}
