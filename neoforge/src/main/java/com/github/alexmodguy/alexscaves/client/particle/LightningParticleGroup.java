package com.github.alexmodguy.alexscaves.client.particle;

import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 26.2 custom-geometry particle group for AC's lightning-bolt particles (Tesla bulb, quarry border, resistor
 * shield, magnet). Registered via {@code RegisterParticleGroupsEvent}; each {@link ILightningParticle}'s bolt
 * is submitted through {@link LightningRender#submit} with the vanilla lightning render type.
 */
public class LightningParticleGroup extends ParticleGroup<Particle> {

    public static final ParticleRenderType LIGHTNING = new ParticleRenderType("alexscaves:lightning", "ACL");

    public LightningParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTickTime) {
        Vec3 camPos = camera.position();
        List<Entry> entries = new ArrayList<>();
        for (Particle particle : this.particles) {
            if (particle instanceof ILightningParticle lightning) {
                Vec3 pos = lightning.ac_getRenderPos(partialTickTime);
                PoseStack poseStack = new PoseStack();
                poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
                entries.add(new Entry(poseStack, lightning.ac_getLightningRender()));
            }
        }
        return new State(entries, partialTickTime);
    }

    private record Entry(PoseStack poseStack, LightningRender render) {
    }

    private record State(List<Entry> entries, float partialTick) implements ParticleGroupRenderState {
        @Override
        public void submit(SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
            for (Entry entry : this.entries) {
                entry.render().submit(this.partialTick, entry.poseStack(), submitNodeCollector);
            }
        }
    }
}
