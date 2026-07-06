package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

/**
 * Implemented by AC particles that draw custom 3D geometry (models, ribbons, arcs, billboards) rather than a
 * flat sprite quad. In 1.21.1 these overrode {@code Particle.render(VertexConsumer, Camera, float)} and fed a
 * {@link net.minecraft.client.renderer.MultiBufferSource}; both were removed in 26.2, where geometry is instead
 * handed to a {@link net.minecraft.client.renderer.SubmitNodeCollector} during a {@code ParticleGroup}'s submit
 * pass. {@link ACCustomParticleGroup} collects every particle of type {@code alexscaves:custom_geometry} and calls
 * {@link #ac_submitCustomGeometry} on each — the port of a legacy {@code render} body is then nearly mechanical:
 * build the same camera-relative {@code PoseStack}, and replace each
 * {@code bufferSource.getBuffer(renderType) + model.renderToBuffer(...)} with
 * {@code collector.submitCustomGeometry(pose, renderType, (p, vc) -> model.render(p.pose(), vc, light, overlay, color))}.
 */
public interface ACCustomRenderParticle {

    /**
     * Draw this particle's geometry. Called on the render thread during the particle submit pass.
     *
     * @param collector   the frame's geometry sink; use {@code submitCustomGeometry(pose, renderType, renderer)}
     * @param cameraPos   the interpolated camera world position (subtract to make geometry camera-relative)
     * @param partialTick current frame partial tick
     */
    void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick);
}
