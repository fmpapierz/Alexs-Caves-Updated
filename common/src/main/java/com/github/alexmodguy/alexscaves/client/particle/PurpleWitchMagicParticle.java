package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class PurpleWitchMagicParticle extends AbstractTrailParticle {
// 26.2: rCol/gCol/bCol (billboard tint) moved Particle -> SingleQuadParticle; this class extends Particle, re-declare (white default as in 1.21.1).
    protected float rCol = 1.0F, gCol = 1.0F, bCol = 1.0F;
    protected float roll, oRoll;

    private static final Identifier CENTER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/purple_witch_magic.png");
    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/trail.png");

    private final double xTarget;
    private final double yTarget;
    private final double zTarget;

    protected PurpleWitchMagicParticle(ClientLevel world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        super(world, x, y, z, xSpeed, ySpeed, zSpeed);
        this.hasPhysics = false;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.xTarget = xSpeed;
        this.yTarget = ySpeed;
        this.zTarget = zSpeed;
        this.lifetime = 100 + this.random.nextInt(20);
    }

    @Override
    public int getLightCoords(float partialTicks) {
        return 240;
    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        int light = getLightCoords(partialTick);

        // ---- trail ribbon: shared AbstractTrailParticle draw ----
        submitTrail(collector, cameraPos, partialTick);

        // ---- center billboard quad (ported from this class' own render in 1.21.1) ----
        // was ACRenderTypes.itemEntityTranslucentCull(getTexture()) (helper removed in 26.2) ->
        // substitute RenderType.entityTranslucent(getTexture()).
        float f = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cameraPos.x());
        float f1 = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cameraPos.y());
        float f2 = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cameraPos.z());
        Quaternionf quaternion;
        if (this.roll == 0.0F) {
            quaternion = camera.rotation();
        } else {
            quaternion = new Quaternionf(camera.rotation());
            float f3 = Mth.lerp(partialTick, this.oRoll, this.roll);
            quaternion.rotateZ(f3);
        }
        Vector3f[] avector3f = new Vector3f[]{new Vector3f(-1.0F, -1.0F, 0.0F), new Vector3f(-1.0F, 1.0F, 0.0F), new Vector3f(1.0F, 1.0F, 0.0F), new Vector3f(1.0F, -1.0F, 0.0F)};
        float f4 = 0.3F;
        for (int i = 0; i < 4; ++i) {
            Vector3f vector3f = avector3f[i];
            vector3f.rotate(quaternion);
            vector3f.mul(f4);
            vector3f.add(f, f1, f2);
        }
        float f7 = 0;
        float f8 = 1;
        float f5 = 0;
        float f6 = 1;
        float alpha = this.getAlpha();
        float r = this.rCol;
        float g = this.gCol;
        float b = this.bCol;
        Matrix4f centerMatrix = new Matrix4f();
        collector.submitCustomGeometry(new PoseStack(), RenderTypes.entityTranslucent(getTexture()), (pose, vertexconsumer) -> {
            vertexconsumer.addVertex(centerMatrix, avector3f[0].x(), avector3f[0].y(), avector3f[0].z()).setColor(r, g, b, alpha).setUv(f8, f6).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(centerMatrix, avector3f[1].x(), avector3f[1].y(), avector3f[1].z()).setColor(r, g, b, alpha).setUv(f8, f5).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(centerMatrix, avector3f[2].x(), avector3f[2].y(), avector3f[2].z()).setColor(r, g, b, alpha).setUv(f7, f5).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
            vertexconsumer.addVertex(centerMatrix, avector3f[3].x(), avector3f[3].y(), avector3f[3].z()).setColor(r, g, b, alpha).setUv(f7, f6).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
        });
    }

    public float getAlpha() {
        return Mth.clamp( 1F - age / (float) this.lifetime, 0.0F, 1.0F);
    }

    public Identifier getTexture() {
        return CENTER_TEXTURE;
    }

    public void tick() {
        super.tick();
        Vec3 travelVec = new Vec3(xTarget - this.x, yTarget - this.y, zTarget - this.z);
        if(travelVec.length() > 1.0F){
            travelVec = travelVec.normalize();
            this.xd = this.xd * 0.5F + travelVec.x * 0.15F + random.nextGaussian() * 0.05F;
            this.yd = this.yd * 0.5F +  travelVec.y * 0.15F + random.nextGaussian() * 0.05F;
            this.zd = this.zd * 0.5F + travelVec.z * 0.15F + random.nextGaussian() * 0.05F;
        }else{
            this.xd *= 0.4;
            this.yd *= 0.4;
            this.zd *= 0.4;
            this.age = Math.min(this.age + 3, this.lifetime);
        }
        float fadeIn = 0.8F * Mth.clamp(age / (float) this.lifetime * 32.0F, 0.0F, 1.0F);
        float fadeOut = Mth.clamp( 1F - age / (float) this.lifetime, 0.0F, 1.0F);
        this.trailA = fadeIn * fadeOut;
    }

    @Override
    public float getTrailHeight() {
        return 0.15F;
    }

    @Override
    public Identifier getTrailTexture() {
        return TRAIL_TEXTURE;
    }

    @Override
    public int sampleCount() {
        return 5;
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            PurpleWitchMagicParticle particle = new PurpleWitchMagicParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.trailR = 1.0F;
            particle.trailG = 0.0F;
            particle.trailB = 1.0F;
            return particle;
        }
    }
}
