package com.github.alexmodguy.alexscaves.client.render;

import net.minecraft.world.entity.LivingEntity;

/**
 * Duck interface mixed into vanilla {@code LivingEntityRenderState} so Citadel-style models can reach
 * the source entity from {@code setupAnim(LivingEntityRenderState)} and reuse their existing
 * {@code setupAnim(entity, limbSwing, …)} animation logic. The entity is stored by a mixin on
 * {@code LivingEntityRenderer.extractRenderState}, so no per-renderer changes are needed.
 */
public interface ACRenderStateSource {
    LivingEntity ac_getSourceEntity();

    void ac_setSourceEntity(LivingEntity entity);

    /** Extract-time partial tick for this state, captured alongside the source entity. */
    float ac_getSourcePartialTick();

    void ac_setSourcePartialTick(float partialTick);
}
