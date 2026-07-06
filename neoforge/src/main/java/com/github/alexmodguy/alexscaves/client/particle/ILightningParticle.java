package com.github.alexmodguy.alexscaves.client.particle;

import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import net.minecraft.world.phys.Vec3;

/**
 * Implemented by AC particles that draw a Citadel lightning bolt. The {@link LightningParticleGroup} collects
 * these each frame and submits their bolts through the 26.2 submit pipeline (custom-geometry particles no
 * longer have a {@code render(VertexConsumer, Camera, float)} hook).
 */
public interface ILightningParticle {
    LightningRender ac_getLightningRender();

    /** Lerped world position of the particle (bolt origin). */
    Vec3 ac_getRenderPos(float partialTick);
}
