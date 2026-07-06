package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ProtonParticle extends MagneticOrbitParticle implements ACCustomRenderParticle {
// 26.2: rCol/gCol/bCol (billboard tint) moved Particle -> SingleQuadParticle; this class extends Particle, re-declare (white default as in 1.21.1).
    protected float rCol = 1.0F, gCol = 1.0F, bCol = 1.0F;

    private static final Identifier CENTER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/proton_core.png");
    private static final Identifier PROTON_TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/teletor_trail.png");

    protected ProtonParticle(ClientLevel world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        super(world, x, y, z, xSpeed, ySpeed, zSpeed);
        this.orbitAxis = random.nextInt(3);
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.orbitOffset = new Vec3(0, 0, 0);
        this.orbitDistance = 1;
        this.orbitSpeed = 4;
        this.hasPhysics = false;
        this.lifetime = 30 + this.random.nextInt(20);
    }

    public int getLightCoords(float partialTicks) {
        return 240;
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    // 26.2 render: port of the 1.21.1 render(VertexConsumer, Camera, float). The original chained
    // super.render(...) FIRST (AbstractTrailParticle's trail ribbon) and then drew the camera-facing
    // "proton core" billboard. Particle.render + MultiBufferSource were removed in 26.2, so BOTH the
    // inherited trail ribbon and the core billboard are emitted here through the AC_CUSTOM group. This
    // mirrors the sibling TremorzillaProtonParticle (which extends this class and ports both passes).
    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        // ---- trail ribbon (port of super.render(...) -> AbstractTrailParticle#render) ----
        double tx = Mth.lerp((double) partialTick, this.xo, this.x);
        double ty = Mth.lerp((double) partialTick, this.yo, this.y);
        double tz = Mth.lerp((double) partialTick, this.zo, this.z);

        PoseStack trailPose = new PoseStack();
        trailPose.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        final Matrix4f trailMatrix = new Matrix4f(trailPose.last().pose());
        final Vec3 drawStart = new Vec3(tx, ty, tz);
        final float zRot = getTrailRot(camera);
        final Vec3 topAngleVec = new Vec3(0, getTrailHeight() / 2F, 0).zRot(zRot);
        final Vec3 bottomAngleVec = new Vec3(0, getTrailHeight() / -2F, 0).zRot(zRot);
        final int trailLight = getLightCoords(partialTick);
        collector.submitCustomGeometry(trailPose, RenderTypes.entityTranslucent(getTrailTexture()), (pose, vertexconsumer) -> {
            int samples = 0;
            Vec3 drawFrom = drawStart;
            while (samples < sampleCount()) {
                Vec3 sample = getTrailPosition(samples * sampleStep(), partialTick);
                float u1 = samples / (float) sampleCount();
                float u2 = u1 + 1 / (float) sampleCount();

                Vec3 draw1 = drawFrom;
                Vec3 draw2 = sample;

                vertexconsumer.addVertex(trailMatrix, (float) draw1.x + (float) bottomAngleVec.x, (float) draw1.y + (float) bottomAngleVec.y, (float) draw1.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw2.x + (float) bottomAngleVec.x, (float) draw2.y + (float) bottomAngleVec.y, (float) draw2.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw2.x + (float) topAngleVec.x, (float) draw2.y + (float) topAngleVec.y, (float) draw2.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw1.x + (float) topAngleVec.x, (float) draw1.y + (float) topAngleVec.y, (float) draw1.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                samples++;
                drawFrom = sample;
            }
        });

        // ---- proton-core billboard (port of ProtonParticle#render) ----
        float f = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cameraPos.x());
        float f1 = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cameraPos.y());
        float f2 = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cameraPos.z());
        // roll is always 0 for this particle (never set), so the original's roll branch reduced to
        // the plain camera rotation.
        Quaternionf quaternion = camera.rotation();

        final Vector3f[] avector3f = new Vector3f[]{new Vector3f(-1.0F, -1.0F, 0.0F),
                new Vector3f(-1.0F, 1.0F, 0.0F), new Vector3f(1.0F, 1.0F, 0.0F),
                new Vector3f(1.0F, -1.0F, 0.0F)};
        float f4 = 0.3F;

        for (int i = 0; i < 4; ++i) {
            Vector3f vector3f = avector3f[i];
            vector3f.rotate(quaternion);
            vector3f.mul(f4);
            vector3f.add(f, f1, f2);
        }

        final float f7 = 0;
        final float f8 = 1;
        final float f5 = 0;
        final float f6 = 1;
        final float alpha = this.getAlpha();
        final int j = 240;
        collector.submitCustomGeometry(new PoseStack(), RenderTypes.entityTranslucent(getTexture()), (poseEntry, vertexconsumer) -> {
            Matrix4f matrix4f = poseEntry.pose();
            vertexconsumer.addVertex(matrix4f, avector3f[0].x(), avector3f[0].y(), avector3f[0].z())
                    .setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f8, f6)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(matrix4f, avector3f[1].x(), avector3f[1].y(), avector3f[1].z())
                    .setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f8, f5)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(matrix4f, avector3f[2].x(), avector3f[2].y(), avector3f[2].z())
                    .setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f7, f5)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(matrix4f, avector3f[3].x(), avector3f[3].y(), avector3f[3].z())
                    .setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f7, f6)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, 1.0F, 0.0F);
        });
    }

    public float getAlpha() {
        return Mth.clamp( 1F - age / (float) this.lifetime, 0.0F, 1.0F);
    }

    public Identifier getTexture() {
        return CENTER_TEXTURE;
    }

    public void tick() {
        this.xd *= 0.9;
        this.yd *= 0.9;
        this.zd *= 0.9;
        super.tick();
        float fadeIn = 0.8F * Mth.clamp(age / (float) this.lifetime * 32.0F, 0.0F, 1.0F);
        float fadeOut = Mth.clamp( 1F - age / (float) this.lifetime, 0.0F, 1.0F);
        this.trailA = fadeIn * fadeOut;
    }

    @Override
    public Vec3 getOrbitPosition(float angle) {
        Vec3 center = new Vec3(orbitX, orbitY, orbitZ);
        float f = reverseOrbit ? -1 : 1;
        Vec3 add = Vec3.ZERO;
        float rot = angle * 3 * orbitSpeed * (float) (Math.PI / 180F);
        switch (orbitAxis) {
            case 0:
                add = new Vec3(0, orbitDistance * 0.5F, orbitDistance * 0.5F).xRot(rot * f);
                break;
            case 1:
                add = new Vec3(orbitDistance * 0.5F, 0, orbitDistance * 0.5F).yRot(rot * f);
                break;
            case 2:
                add = new Vec3(orbitDistance * 0.5F, orbitDistance * 0.5F, 0).zRot(rot * f);
                break;
        }
        return center.add(add);
    }

    @Override
    public float getTrailHeight() {
        return 0.2F;
    }

    @Override
    public Identifier getTrailTexture() {
        return PROTON_TRAIL_TEXTURE;
    }

    @Override
    public int sampleCount() {
        return Math.min(10, lifetime - age);
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            ProtonParticle particle = new ProtonParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.trailR = 0F;
            particle.trailG = 1.0F;
            particle.trailB = 0F;
            return particle;
        }
    }
}
