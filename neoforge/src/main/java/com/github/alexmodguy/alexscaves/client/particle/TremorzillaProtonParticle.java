package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.entity.TremorzillaRenderer;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public class TremorzillaProtonParticle extends ProtonParticle implements ACCustomRenderParticle {

    // 26.2 render: this particle draws CUSTOM GEOMETRY (a trail ribbon + a proton-core billboard) that a
    // single sprite quad cannot represent. In 1.21.1 both were emitted through the removed
    // Particle.render(VertexConsumer, Camera, float) hook + MultiBufferSource; the geometry now flows through
    // ACCustomParticleGroup.AC_CUSTOM -> ac_submitCustomGeometry below. The trail geometry is inherited from
    // AbstractTrailParticle (trailPositions/getTrailPosition/getTrailRot/trailR..A/getTrailHeight/
    // getTrailTexture/sampleCount) and the core billboard from ProtonParticle (rCol/gCol/bCol/getAlpha).

    private static final Identifier CENTER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/tremorzilla_proton.png");
    // Core-billboard tint. In 1.21.1 these were the rCol/gCol/bCol fields inherited from
    // TextureSheetParticle and set via the factories' setColor(...) call. In 26.2 this particle's
    // chain (MagneticOrbitParticle -> AbstractTrailParticle -> Particle) no longer provides them,
    // so they are declared locally and set directly by the factories below.
    protected float rCol = 1.0F;
    protected float gCol = 1.0F;
    protected float bCol = 1.0F;
    private final int tremorzillaId;
    private final float initialXRot;
    private final float initialYRot;

    protected TremorzillaProtonParticle(ClientLevel world, double x, double y, double z, int entityId) {
        super(world, x, y, z, 0, 0, 0);
        this.lifetime = 20;
        orbitOffset = new Vec3(0, 0, 1.0F + random.nextFloat() * 0.2F);
        this.orbitSpeed = 10;
        this.tremorzillaId = entityId;
        setInMouthPos(1.0F);
        this.setPos(this.orbitX, this.orbitY, this.orbitZ);
        this.initialXRot = random.nextFloat() * 180F;
        this.initialYRot = random.nextFloat() * 180F;

    }

    public Identifier getTexture() {
        return CENTER_TEXTURE;
    }

    @Override
    public float getTrailHeight() {
        return 0.5F;
    }


    public void tick() {
        this.setInMouthPos(1.0F);
        super.tick();
        float fadeIn = 0.8F * Mth.clamp(age / (float) this.lifetime * 32.0F, 0.0F, 1.0F);
        float fadeOut = Mth.clamp( 1F - age / (float) this.lifetime * 0.5F, 0.0F, 1.0F);
        this.trailA = fadeIn * fadeOut;
    }

    public float getAlpha() {
        return age < 2 ? 0.0F : 1.0F;
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        // ---- trail ribbon (port of AbstractTrailParticle#render) ----
        double x = Mth.lerp((double) partialTick, this.xo, this.x);
        double y = Mth.lerp((double) partialTick, this.yo, this.y);
        double z = Mth.lerp((double) partialTick, this.zo, this.z);

        PoseStack trailPose = new PoseStack();
        trailPose.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        final Matrix4f trailMatrix = new Matrix4f(trailPose.last().pose());
        final Vec3 drawStart = new Vec3(x, y, z);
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

                vertexconsumer.addVertex(trailMatrix, (float) draw1.x + (float) bottomAngleVec.x, (float) draw1.y + (float) bottomAngleVec.y, (float) draw1.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 1F).setOverlay(NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw2.x + (float) bottomAngleVec.x, (float) draw2.y + (float) bottomAngleVec.y, (float) draw2.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 1F).setOverlay(NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw2.x + (float) topAngleVec.x, (float) draw2.y + (float) topAngleVec.y, (float) draw2.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 0).setOverlay(NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(trailMatrix, (float) draw1.x + (float) topAngleVec.x, (float) draw1.y + (float) topAngleVec.y, (float) draw1.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 0).setOverlay(NO_OVERLAY).setLight(trailLight).setNormal(0.0F, 1.0F, 0.0F);
                samples++;
                drawFrom = sample;
            }
        });

        // ---- proton-core billboard (port of ProtonParticle#render) ----
        float f = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cameraPos.x());
        float f1 = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cameraPos.y());
        float f2 = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cameraPos.z());
        // roll is always 0 for this particle (never set), so the original's roll branch reduced to
        // the plain camera rotation. The roll/oRoll fields do not exist in this 26.2 particle chain.
        Quaternionf quaternion = camera.rotation();
        final Vector3f[] avector3f = new Vector3f[]{new Vector3f(-1.0F, -1.0F, 0.0F), new Vector3f(-1.0F, 1.0F, 0.0F), new Vector3f(1.0F, 1.0F, 0.0F), new Vector3f(1.0F, -1.0F, 0.0F)};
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
        final int coreLight = 240;
        // itemEntityTranslucentCull was removed in 26.2; entityTranslucent is the closest surviving analogue.
        collector.submitCustomGeometry(new PoseStack(), RenderTypes.entityTranslucent(getTexture()), (pose, vertexconsumer) -> {
            Matrix4f matrix4f = pose.pose();
            vertexconsumer.addVertex(matrix4f, avector3f[0].x(), avector3f[0].y(), avector3f[0].z()).setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f8, f6).setOverlay(NO_OVERLAY).setLight(coreLight).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(matrix4f, avector3f[1].x(), avector3f[1].y(), avector3f[1].z()).setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f8, f5).setOverlay(NO_OVERLAY).setLight(coreLight).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(matrix4f, avector3f[2].x(), avector3f[2].y(), avector3f[2].z()).setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f7, f5).setOverlay(NO_OVERLAY).setLight(coreLight).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(matrix4f, avector3f[3].x(), avector3f[3].y(), avector3f[3].z()).setColor(this.rCol, this.gCol, this.bCol, alpha).setUv(f7, f6).setOverlay(NO_OVERLAY).setLight(coreLight).setNormal(0.0F, 1.0F, 0.0F);
        });
    }

    @Override
    public Vec3 getOrbitPosition(float angle) {
        Vec3 center = new Vec3(orbitX, orbitY, orbitZ);
        Vec3 add = orbitOffset.scale(orbitDistance).yRot((float)Math.toRadians(initialYRot)).xRot((float)Math.toRadians(initialXRot));
        float rot = angle * (reverseOrbit ? -orbitSpeed : orbitSpeed) * (float) (Math.PI / 180F);
        switch (orbitAxis) {
            case 0:
                add = add.xRot(rot);
                break;
            case 1:
                add = add.yRot(rot);
                break;
            case 2:
                add = add.zRot(rot);
                break;
        }
        return center.add(add);
    }

    public void setInMouthPos(float partialTick) {
        if (tremorzillaId != -1 && level.getEntity(tremorzillaId) instanceof TremorzillaEntity entity) {
            Vec3 mouthPos = TremorzillaRenderer.getMouthPositionFor(tremorzillaId);
            if (mouthPos != null) {
                Vec3 translate = mouthPos.yRot((float) (Math.PI - entity.yBodyRot * ((float) Math.PI / 180F)));
                Vec3 newOrbit = new Vec3(entity.getX() + translate.x, entity.getY() + translate.y, entity.getZ() + translate.z);
                this.orbitX = newOrbit.x;
                this.orbitY = newOrbit.y;
                this.orbitZ = newOrbit.z;
            }
            if(entity.getBeamProgress(1.0F) <= 0){
                this.remove();
            }
        }
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            TremorzillaProtonParticle particle = new TremorzillaProtonParticle(worldIn, x, y, z, (int)xSpeed);
            particle.rCol = 0F;
            particle.gCol = 1.0F;
            particle.bCol = 0F;
            particle.trailR = 0F;
            particle.trailG = 1.0F;
            particle.trailB = 0F;
            return particle;
        }
    }

    public static class RetroFactory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            TremorzillaProtonParticle particle = new TremorzillaProtonParticle(worldIn, x, y, z, (int)xSpeed);
            particle.rCol = 0.5F;
            particle.gCol = 0.2F;
            particle.bCol = 1.0F;
            particle.trailR = 0.5F;
            particle.trailG = 0.2F;
            particle.trailB = 1.0F;
            return particle;
        }
    }

    public static class TectonicFactory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            TremorzillaProtonParticle particle = new TremorzillaProtonParticle(worldIn, x, y, z, (int)xSpeed);
            particle.rCol = 1.0F;
            particle.gCol = 0.85F;
            particle.bCol = 0.15F;
            particle.trailR = 1.0F;
            particle.trailG = 0.85F;
            particle.trailB = 0.15F;
            return particle;
        }
    }
}
