package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * AC replacement for Citadel's SyncClientTickRateMessage — pushes the whole
 * {@link com.github.alexmodguy.alexscaves.citadel.server.tick.ServerTickRateTracker} modifier list to every
 * client whenever it changes (a modifier added, expired or removed).
 *
 * <p>Without it the client's {@link com.github.alexmodguy.alexscaves.citadel.client.tick.ClientTickRateTracker}
 * stays empty, so sugar rush's slow motion — the scaled client tick clock, the compensating player speed in
 * {@code PlayerMixin} and the slowed arm swing in {@code ACClientEventHandlers} — never shows up.
 */
public class SyncTickRateMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SyncTickRateMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "tick_rate"));

    public static final StreamCodec<FriendlyByteBuf, SyncTickRateMessage> CODEC =
            StreamCodec.ofMember(SyncTickRateMessage::write, SyncTickRateMessage::read);

    private final CompoundTag compound;

    public SyncTickRateMessage(CompoundTag compound) {
        this.compound = compound;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static SyncTickRateMessage read(FriendlyByteBuf buf) {
        return new SyncTickRateMessage(buf.readNbt());
    }

    public static void write(SyncTickRateMessage message, FriendlyByteBuf buf) {
        buf.writeNbt(message.compound);
    }

    public static void handle(SyncTickRateMessage message, NetworkContext context) {
        if (!context.isClientbound() || message.compound == null) {
            return;
        }
        context.enqueueWork(() -> AlexsCaves.PROXY.handleClientTickRatePacket(message.compound));
    }
}
