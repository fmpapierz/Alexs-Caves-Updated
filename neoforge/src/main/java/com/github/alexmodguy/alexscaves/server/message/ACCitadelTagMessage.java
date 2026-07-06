package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.server.entity.CitadelEntityData;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * AC replacement for Citadel's PropertiesMessage — syncs a per-entity CompoundTag (used by CaveBookProgress for
 * the player's cave-book reading progress). Routed through the loader-neutral {@link NetworkContext} pipeline.
 */
public class ACCitadelTagMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ACCitadelTagMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "citadel_tag"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ACCitadelTagMessage> CODEC =
            StreamCodec.ofMember(ACCitadelTagMessage::write, ACCitadelTagMessage::read);

    private final String propertyID;
    private final CompoundTag compound;
    private final int entityID;

    public ACCitadelTagMessage(String propertyID, CompoundTag compound, int entityID) {
        this.propertyID = propertyID;
        this.compound = compound;
        this.entityID = entityID;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static ACCitadelTagMessage read(RegistryFriendlyByteBuf buf) {
        return new ACCitadelTagMessage(buf.readUtf(), buf.readNbt(), buf.readInt());
    }

    public static void write(ACCitadelTagMessage message, RegistryFriendlyByteBuf buf) {
        buf.writeUtf(message.propertyID);
        buf.writeNbt(message.compound);
        buf.writeInt(message.entityID);
    }

    public static void handle(ACCitadelTagMessage message, NetworkContext context) {
        context.enqueueWork(() -> {
            if (!"CitadelTagUpdate".equals(message.propertyID)) {
                return;
            }
            Player playerSided = context.player();
            if (context.isClientbound()) {
                playerSided = AlexsCaves.PROXY.getClientSidePlayer();
            }
            if (playerSided == null) {
                return;
            }
            Entity target = playerSided.level().getEntity(message.entityID);
            if (target instanceof LivingEntity living) {
                CitadelEntityData.setCitadelTag(living, message.compound);
            }
        });
    }
}
