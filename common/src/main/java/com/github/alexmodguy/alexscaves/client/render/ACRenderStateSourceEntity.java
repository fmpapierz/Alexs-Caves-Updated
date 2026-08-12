package com.github.alexmodguy.alexscaves.client.render;

import net.minecraft.world.entity.Entity;

/**
 * Parallel of {@link ACRenderStateSource} for NON-living entities. Mixed into vanilla
 * {@code EntityRenderState} so a custom {@code EntityRenderer#submit} can reach the source entity (the
 * submit pass only receives the render state, not the entity) to drive its Citadel model's
 * {@code setupAnim(entity, …)} and world-space rendering. The entity is stored by a mixin on
 * {@code EntityRenderer.extractRenderState}, so it is available to every non-living AC renderer.
 */
public interface ACRenderStateSourceEntity {
    Entity ac_getSourceEntityRaw();

    void ac_setSourceEntityRaw(Entity entity);

    /**
     * The partial tick this state was extracted with. Vanilla 26.2 does not carry one — {@code
     * EntityRenderState.partialTick} is a NeoForge patch and does not exist on the Fabric/vanilla classpath,
     * so {@code :common} cannot use it. Read this instead, via {@link ACEntityRenderHelper#partialTick}.
     */
    float ac_getSourcePartialTickRaw();

    void ac_setSourcePartialTickRaw(float partialTick);
}
