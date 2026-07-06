package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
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

public class VoidBeingEyeParticle extends Particle implements ACCustomRenderParticle {

    private static final Identifier[] TEXTURES = new Identifier[]{
            Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/void_eye_0.png"),
            Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/void_eye_1.png"),
            Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/void_eye_2.png")
    };

    private int textureIndex = 0;
    private float prevCameraOffsetX = 0;
    private float prevCameraOffsetY = 0;
    private float cameraOffsetX = 0;
    private float cameraOffsetY = 0;
    private float animationOffset = 0;

    public VoidBeingEyeParticle(ClientLevel world, double x, double y, double z, float cameraOffsetX, float cameraOffsetY) {
        super(world, x, y, z);
        textureIndex = random.nextInt(2);
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.animationOffset = (float) (random.nextFloat() * Math.PI);
        this.lifetime = 300;
        this.gravity = 0.0F;
        this.prevCameraOffsetX = cameraOffsetX;
        this.prevCameraOffsetY = cameraOffsetY;
        this.cameraOffsetX = cameraOffsetX;
        this.cameraOffsetY = cameraOffsetY;
    }

    public void tick() {
        super.tick();
        this.prevCameraOffsetX = cameraOffsetX;
        this.prevCameraOffsetY = cameraOffsetY;
        if (age > 200) {
            float offsetX = (0 - cameraOffsetX) / (float) (lifetime - 200);
            float offsetY = (-5 - cameraOffsetY) / (float) (lifetime - 200);
            this.cameraOffsetX += offsetX;
            this.cameraOffsetY += offsetY;
        }
        if (age > lifetime - 20) {
            this.cameraOffsetY += -0.25F;
        }

    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        // 26.2: Particle no longer carries rCol/gCol/bCol/alpha/roll fields (they moved to SingleQuadParticle),
        // so alpha is a local and the color is the original's default white (1,1,1). This particle never sets
        // roll, so the original's roll!=0 billboard-rotation branch was dead and is dropped.
        final float alphaFinal = VoidBeingCloudParticle.getAlphaFromAge(age, lifetime);
        float f = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cameraPos.x());
        float f1 = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cameraPos.y());
        float f2 = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cameraPos.z());
        final Quaternionf rotation = new Quaternionf(Minecraft.getInstance().gameRenderer.mainCamera().rotation());

        Vector3f[] avector3f = new Vector3f[]{new Vector3f(-1.0F, -1.0F, -0.05F), new Vector3f(-1.0F, 1.0F, -0.05F), new Vector3f(1.0F, 1.0F, -0.05F), new Vector3f(1.0F, -1.0F, -0.05F)};
        float f4 = 0.5F;
        float offsetX = prevCameraOffsetX + (cameraOffsetX - prevCameraOffsetX) * partialTick;
        float offsetY = prevCameraOffsetY + (cameraOffsetY - prevCameraOffsetY) * partialTick;
        float shakeX = 0.0F;
        float shakeY = 0.0F;
        if (age > 200) {
            shakeX = 0.3F * (float) Math.sin((age + partialTick + 3 * animationOffset) * 0.54F);
            shakeY = 0.3F * (float) -Math.sin((age + partialTick + 3 * animationOffset) * 0.54F + 2);
        }
        for (int i = 0; i < 4; ++i) {
            Vector3f vector3f = avector3f[i].add(offsetX + shakeX, offsetY + shakeY + 0.2F * (float) Math.sin((age + partialTick + animationOffset) * 0.1F), 0);
            vector3f.rotate(rotation);
            vector3f.mul(f4);
            vector3f.add(f, f1, f2);
        }
        final float f7 = 0;
        final float f8 = 1;
        final float f5 = 0;
        final float f6 = 1;
        final int j = 240;
        final float rColFinal = 1.0F;
        final float gColFinal = 1.0F;
        final float bColFinal = 1.0F;
        PoseStack posestack = new PoseStack();
        // 26.2: original used ForgeRenderTypes.getUnlitTranslucent(...); the port's house substitute for that
        // Forge helper is RenderTypes.entityTranslucent(...) (see BigSplashParticle / VoidBeingTendrilParticle),
        // not the emissive variant. Light is already forced to 240 via setLight below.
        collector.submitCustomGeometry(posestack, RenderTypes.entityTranslucent(TEXTURES[textureIndex]), (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            vertexConsumer.addVertex(matrix4f, avector3f[0].x(), avector3f[0].y(), avector3f[0].z()).setColor(rColFinal, gColFinal, bColFinal, alphaFinal).setUv(f8, f6).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, -1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, avector3f[1].x(), avector3f[1].y(), avector3f[1].z()).setColor(rColFinal, gColFinal, bColFinal, alphaFinal).setUv(f8, f5).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, -1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, avector3f[2].x(), avector3f[2].y(), avector3f[2].z()).setColor(rColFinal, gColFinal, bColFinal, alphaFinal).setUv(f7, f5).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, -1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, avector3f[3].x(), avector3f[3].y(), avector3f[3].z()).setColor(rColFinal, gColFinal, bColFinal, alphaFinal).setUv(f7, f6).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(0.0F, -1.0F, 0.0F);
        });
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new VoidBeingEyeParticle(worldIn, x, y, z, (float) xSpeed, (float) ySpeed);
        }
    }
}
