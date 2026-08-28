package com.github.alexmodguy.alexscaves.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public abstract class AbstractTrailParticle extends Particle implements ACCustomRenderParticle {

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
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        submitTrail(collector, cameraPos, partialTick);
    }

    /**
     * Submits the trail ribbon (the 26.2 port of the 1.21.1 {@code render(VertexConsumer, Camera, float)}
     * body). Subclasses that draw extra geometry (a center billboard, etc.) override
     * {@link #ac_submitCustomGeometry} and call this for the trail part.
     * The old {@code ACRenderTypes.itemEntityTranslucentCull(getTrailTexture())} render type was removed
     * in 26.2 — {@code RenderTypes.entityTranslucent(getTrailTexture())} substitutes for it.
     */
    protected void submitTrail(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        if (trailPointer <= -1) {
            return;
        }
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        int light = getLightCoords(partialTick);
        double tx = Mth.lerp((double) partialTick, this.xo, this.x);
        double ty = Mth.lerp((double) partialTick, this.yo, this.y);
        double tz = Mth.lerp((double) partialTick, this.zo, this.z);
        PoseStack trailPose = new PoseStack();
        trailPose.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        Matrix4f trailMatrix = new Matrix4f(trailPose.last().pose());
        Vec3 drawStart = new Vec3(tx, ty, tz);
        float zRot = getTrailRot(camera);
        Vec3 topAngleVec = new Vec3(0, getTrailHeight() / 2F, 0).zRot(zRot);
        Vec3 bottomAngleVec = new Vec3(0, getTrailHeight() / -2F, 0).zRot(zRot);
        float r = this.trailR;
        float g = this.trailG;
        float b = this.trailB;
        float a = this.trailA;
        collector.submitCustomGeometry(trailPose, RenderTypes.entityTranslucent(getTrailTexture()), (pose, vertexconsumer) -> {
            int samples = 0;
            Vec3 drawFrom = drawStart;
            while (samples < sampleCount()) {
                Vec3 sample = getTrailPosition(samples * sampleStep(), partialTick);
                float u1 = samples / (float) sampleCount();
                float u2 = u1 + 1 / (float) sampleCount();

                Vec3 draw1 = drawFrom;
                Vec3 draw2 = sample;

                vertexconsumer.addVertex(trailMatrix, (float) draw1.x + (float) bottomAngleVec.x, (float) draw1.y + (float) bottomAngleVec.y, (float) draw1.z + (float) bottomAngleVec.z).setColor(r, g, b, a).setUv(u1, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw2.x + (float) bottomAngleVec.x, (float) draw2.y + (float) bottomAngleVec.y, (float) draw2.z + (float) bottomAngleVec.z).setColor(r, g, b, a).setUv(u2, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw2.x + (float) topAngleVec.x, (float) draw2.y + (float) topAngleVec.y, (float) draw2.z + (float) topAngleVec.z).setColor(r, g, b, a).setUv(u2, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw1.x + (float) topAngleVec.x, (float) draw1.y + (float) topAngleVec.y, (float) draw1.z + (float) topAngleVec.z).setColor(r, g, b, a).setUv(u1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
                samples++;
                drawFrom = sample;
            }
        });
    }
}
