package com.github.alexmodguy.alexscaves.server.entity.util;

import com.github.alexmodguy.alexscaves.citadel.animation.Animation;
import com.github.alexmodguy.alexscaves.citadel.animation.IAnimatedEntity;
import com.github.alexmodguy.alexscaves.platform.Network;
import com.github.alexmodguy.alexscaves.server.message.ACAnimationMessage;
import net.minecraft.world.entity.Entity;
import org.apache.commons.lang3.ArrayUtils;

/**
 * AC's copy of Citadel's animation driver. Citadel keeps {@code AnimationHandler} NeoForge-only (it is absent
 * from the Fabric jar), so the shared :common entities that tick animations must call this loader-neutral AC
 * copy instead. Behaviour matches Citadel's, minus the NeoForge {@code AnimationEvent} bus posts (AC subscribes
 * to none). Client sync goes through AC's own {@link Network} facade + {@link ACAnimationMessage}, so no
 * Citadel classes are involved.
 *
 * @author iLexiconn
 * @since 1.0.0
 */
public enum ACAnimationHandler {
    INSTANCE;

    /**
     * Sets an entity's animation and (on the server) notifies clients of the change.
     */
    public <T extends Entity & IAnimatedEntity> void sendAnimationMessage(T entity, Animation animation) {
        if (entity.level().isClientSide()) {
            return;
        }
        entity.setAnimation(animation);
        // Only clients tracking the entity can see it animate, so scope the packet to them rather than
        // broadcasting to everyone as Citadel did.
        Network.sendToPlayersTrackingEntityAndSelf(entity,
                new ACAnimationMessage(entity.getId(), ArrayUtils.indexOf(entity.getAnimations(), animation)));
    }

    /**
     * Advances the given entity's current animation by one tick.
     */
    public <T extends Entity & IAnimatedEntity> void updateAnimations(T entity) {
        if (entity.getAnimation() == null) {
            entity.setAnimation(IAnimatedEntity.NO_ANIMATION);
        } else if (entity.getAnimation() != IAnimatedEntity.NO_ANIMATION) {
            if (entity.getAnimationTick() == 0) {
                this.sendAnimationMessage(entity, entity.getAnimation());
            }
            if (entity.getAnimationTick() < entity.getAnimation().getDuration()) {
                entity.setAnimationTick(entity.getAnimationTick() + 1);
            }
            if (entity.getAnimationTick() == entity.getAnimation().getDuration()) {
                entity.setAnimationTick(0);
                entity.setAnimation(IAnimatedEntity.NO_ANIMATION);
            }
        }
    }
}
