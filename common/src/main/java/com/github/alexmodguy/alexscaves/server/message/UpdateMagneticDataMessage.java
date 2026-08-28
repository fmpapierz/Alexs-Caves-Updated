package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityData;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;

/**
 * Message to sync magnetic entity data from server to client.
 * This replaces the automatic SynchedEntityData sync from 1.20.
 */
public class UpdateMagneticDataMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UpdateMagneticDataMessage> TYPE =
        new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "update_magnetic_data"));

    public static final StreamCodec<FriendlyByteBuf, UpdateMagneticDataMessage> CODEC =
        StreamCodec.ofMember(UpdateMagneticDataMessage::write, UpdateMagneticDataMessage::read);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private final int entityId;
    private final float deltaX;
    private final float deltaY;
    private final float deltaZ;
    private final Direction attachmentDirection;

    public UpdateMagneticDataMessage(int entityId, float deltaX, float deltaY, float deltaZ, Direction attachmentDirection) {
        this.entityId = entityId;
        this.deltaX = deltaX;
        this.deltaY = deltaY;
        this.deltaZ = deltaZ;
        this.attachmentDirection = attachmentDirection;
    }

    public UpdateMagneticDataMessage(Entity entity, MagneticEntityData data) {
        this(entity.getId(), data.getDeltaX(), data.getDeltaY(), data.getDeltaZ(), data.getAttachmentDirection());
    }

    public static UpdateMagneticDataMessage read(FriendlyByteBuf buf) {
        int entityId = buf.readInt();
        float deltaX = buf.readFloat();
        float deltaY = buf.readFloat();
        float deltaZ = buf.readFloat();
        Direction dir = buf.readEnum(Direction.class);
        return new UpdateMagneticDataMessage(entityId, deltaX, deltaY, deltaZ, dir);
    }

    public static void write(UpdateMagneticDataMessage message, FriendlyByteBuf buf) {
        buf.writeInt(message.entityId);
        buf.writeFloat(message.deltaX);
        buf.writeFloat(message.deltaY);
        buf.writeFloat(message.deltaZ);
        buf.writeEnum(message.attachmentDirection);
    }

    public static void handle(UpdateMagneticDataMessage message, NetworkContext context) {
        // This packet is sent from server to client
        if (!context.isClientbound()) {
            return;
        }
        Player player = AlexsCaves.PROXY.getClientSidePlayer();
        if (player != null) {
            Entity entity = player.level().getEntity(message.entityId);
            // Write through the duck (:common EntityMagnetismMixin), not Services.MAGNETIC_DATA: the magnetic
            // state now lives in mixin fields on the entity itself, which is where every reader looks. On Fabric
            // the service was a WeakHashMap keyed by an id-based equals, so the client copy and the server copy
            // of the same entity shared one record; on NeoForge the attachment auto-created a serialised NBT tag
            // for every entity that was merely asked about magnetism.
            if (entity instanceof com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityAccessor magnetic) {
                magnetic.setMagneticDeltaX(message.deltaX);
                magnetic.setMagneticDeltaY(message.deltaY);
                magnetic.setMagneticDeltaZ(message.deltaZ);
                Direction oldFace = magnetic.getMagneticAttachmentFace();
                magnetic.setMagneticAttachmentFace(message.attachmentDirection);
                if (oldFace != magnetic.getMagneticAttachmentFace()) {
                    // The attachment-face-dependent eye height is written at the tail of refreshDimensions
                    // (EntityMagnetismMixin), and this is normally the first place the client hears about a new
                    // face: MagnetUtil.tickMagnetism only refreshes when IT is the one changing the face, which
                    // on the client it no longer is once this packet has landed. Without the refresh a
                    // ceiling-attached entity kept its floor-standing eye height client-side.
                    entity.refreshDimensions();
                }
            }
        }
    }
}
