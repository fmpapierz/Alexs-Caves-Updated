package com.github.alexmodguy.alexscaves.client.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;

/**
 * 26.2 render bring-up: carries the source entity (and partial tick) into the render state so
 * Citadel-style models can bridge their existing {@code setupAnim(entity, limbSwing, …)} animation
 * logic without a full per-entity render-state rewrite.
 *
 * <p>Renderers create this from {@code createRenderState()} and fill {@link #acEntity} in
 * {@code extractRenderState}; models read it back in {@code setupAnim(LivingEntityRenderState)}.
 * (Coupling the entity to the render state is a bring-up shortcut — a proper per-entity state can
 * replace it later; multiple same-type entities in view can share pose until then.)
 */
public class ACEntityRenderState extends LivingEntityRenderState {
    public LivingEntity acEntity;
    public float acPartialTick;
}
