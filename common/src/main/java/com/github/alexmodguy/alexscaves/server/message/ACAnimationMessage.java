package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.animation.Animation;
import com.github.alexmodguy.alexscaves.citadel.animation.IAnimatedEntity;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * AC replacement for Citadel's {@code AnimationMessage} — tells tracking clients which animation an
 * {@link IAnimatedEntity} just started, so the client plays the same one the server picked.
 *
 * <p>The animation is identified by its index into the entity's own {@link IAnimatedEntity#getAnimations()}
 * array rather than by a registry id: the array is a per-entity-class constant, so both sides agree on it.
 * An index of {@code -1} means {@link IAnimatedEntity#NO_ANIMATION}.
 */
public class ACAnimationMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ACAnimationMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "animation"));

    public static final StreamCodec<FriendlyByteBuf, ACAnimationMessage> CODEC =
            StreamCodec.ofMember(ACAnimationMessage::write, ACAnimationMessage::read);

    private final int entityID;
    private final int animationIndex;

    public ACAnimationMessage(int entityID, int animationIndex) {
        this.entityID = entityID;
        this.animationIndex = animationIndex;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static ACAnimationMessage read(FriendlyByteBuf buf) {
        return new ACAnimationMessage(buf.readInt(), buf.readInt());
    }

    public static void write(ACAnimationMessage message, FriendlyByteBuf buf) {
        buf.writeInt(message.entityID);
        buf.writeInt(message.animationIndex);
    }

    public static void handle(ACAnimationMessage message, NetworkContext context) {
        // Server -> client only; the server is authoritative over which animation is playing.
        if (!context.isClientbound()) {
            return;
        }
        context.enqueueWork(() -> {
            Player clientPlayer = AlexsCaves.PROXY.getClientSidePlayer();
            if (clientPlayer == null) {
                return;
            }
            Entity entity = clientPlayer.level().getEntity(message.entityID);
            if (!(entity instanceof IAnimatedEntity animated)) {
                return;
            }
            Animation[] animations = animated.getAnimations();
            if (message.animationIndex < 0 || animations == null || message.animationIndex >= animations.length) {
                animated.setAnimation(IAnimatedEntity.NO_ANIMATION);
            } else {
                animated.setAnimation(animations[message.animationIndex]);
            }
            animated.setAnimationTick(0);
        });
    }
}
