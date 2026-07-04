package com.github.alexmodguy.alexscaves.citadel.animation;

import net.minecraft.world.entity.Entity;

/**
 * Vendored from Citadel ({@code com.github.alexthe666.citadel.animation.AnimationHandler}) for the
 * Alex's Caves multiloader split (Phase F).
 *
 * <p>Two behavioural changes from the original, both loader-neutral:
 * <ul>
 *   <li>The client sync packet (Citadel's {@code AnimationMessage} via {@code PacketDistributor}) is
 *       stubbed — see TODO(F-network). Server-side animation ticking is unaffected; only the
 *       cross-client visual sync is pending the platform network service (and the render layer, which
 *       is itself still stubbed).</li>
 *   <li>The {@code AnimationEvent} bus posts are dropped: Alex's Caves subscribes to no such events,
 *       so the NeoForge event bus is not needed here.</li>
 * </ul>
 *
 * @author iLexiconn
 * @since 1.0.0
 */
public enum AnimationHandler {
    INSTANCE;

    /**
     * Sets an entity's animation and (on the server) notifies clients of the change.
     */
    public <T extends Entity & IAnimatedEntity> void sendAnimationMessage(T entity, Animation animation) {
        if (entity.level().isClientSide()) {
            return;
        }
        entity.setAnimation(animation);
        // TODO(F-network): sync the changed animation to tracking clients via the platform network
        // service (was Citadel's AnimationMessage / PacketDistributor.sendToAllPlayers).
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
