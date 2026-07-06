package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 26.2 custom-geometry particle group shared by every AC particle that draws a model / ribbon / arc / billboard
 * ({@link ACCustomRenderParticle}). Registered once via {@code RegisterParticleGroupsEvent} against the
 * {@link #AC_CUSTOM} render type; each such particle returns {@code AC_CUSTOM} from {@code getGroup()}. The group
 * itself is only an orchestrator — the actual GL render type is chosen per-particle inside
 * {@link ACCustomRenderParticle#ac_submitCustomGeometry} (so a rainbow arc, a mushroom-cloud model and a proton
 * billboard can all share this one group while each keeps its own render type).
 */
public class ACCustomParticleGroup extends ParticleGroup<Particle> {

    public static final ParticleRenderType AC_CUSTOM = new ParticleRenderType("alexscaves:custom_geometry", "ACG");

    public ACCustomParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTickTime) {
        Vec3 cameraPos = camera.position();
        List<ACCustomRenderParticle> collected = new ArrayList<>();
        for (Particle particle : this.particles) {
            if (particle instanceof ACCustomRenderParticle custom) {
                collected.add(custom);
            }
        }
        return new State(collected, cameraPos, partialTickTime);
    }

    private record State(List<ACCustomRenderParticle> particles, Vec3 cameraPos, float partialTick)
            implements ParticleGroupRenderState {
        @Override
        public void submit(SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
            for (ACCustomRenderParticle particle : this.particles) {
                particle.ac_submitCustomGeometry(submitNodeCollector, this.cameraPos, this.partialTick);
            }
        }
    }
}
