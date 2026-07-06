package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractTrailParticle extends Particle {

    protected Vec3[] trailPositions = new Vec3[64];
    private int trailPointer = -1;

    protected float trailR = 1.0F;
    protected float trailG = 1.0F;
    protected float trailB = 1.0F;

    protected float trailA = 1.0F;

    public AbstractTrailParticle(ClientLevel world, double x, double y, double z, double xd, double yd, double zd) {
        super(world, x, y, z);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
    }

    public void tick() {
        tickTrail();
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.xd *= 0.99;
        this.yd *= 0.99;
        this.zd *= 0.99;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.move(this.xd, this.yd, this.zd);
            this.yd -= (double) this.gravity;
        }
    }

    public void tickTrail() {

        Vec3 currentPosition = new Vec3(this.x, this.y, this.z);
        if (trailPointer == -1) {
            for (int i = 0; i < trailPositions.length; i++) {
                trailPositions[i] = currentPosition;
            }
        }
        if (++this.trailPointer == this.trailPositions.length) {
            this.trailPointer = 0;
        }
        this.trailPositions[this.trailPointer] = currentPosition;
    }

    public float getTrailRot(Camera camera) {
        return -0.017453292F * camera.xRot();
    }

    public abstract float getTrailHeight();

    public abstract Identifier getTrailTexture();

    public int sampleCount() {
        return 20;
    }

    public int sampleStep() {
        return 1;
    }


    public Vec3 getTrailPosition(int pointer, float partialTick) {
        if (this.removed) {
            partialTick = 1.0F;
        }
        int i = this.trailPointer - pointer & 63;
        int j = this.trailPointer - pointer - 1 & 63;
        Vec3 d0 = this.trailPositions[j];
        Vec3 di = this.trailPositions[i];
        // 26.2: a freshly-spawned particle is rendered once BEFORE its first tick (the engine adds it to
        // the group after tickParticles() has already run), so trailPositions[] can still hold nulls. Fall
        // back to the current position so the trail collapses to a point for that first frame instead of NPEing.
        if (d0 == null || di == null) {
            return new Vec3(this.x, this.y, this.z);
        }
        Vec3 d1 = di.subtract(d0);
        return d0.add(d1.scale(partialTick));
    }

    @Override
    public ParticleRenderType getGroup() {
        // 26.2: custom trail rendering requires a dedicated ParticleGroup/ParticleGroupRenderState
        // registered with the ParticleEngine (the old render(VertexConsumer, Camera, float) hook
        // and MultiBufferSource were removed). Until that infra exists, suppress rendering rather
        // than crash; tick/trail logic is preserved. See crossCutting note.
        return ParticleRenderType.NO_RENDER;
    }
}
