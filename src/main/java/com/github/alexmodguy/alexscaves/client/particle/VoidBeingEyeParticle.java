package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class VoidBeingEyeParticle extends Particle {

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


    // TODO(26.2-render): camera-facing eye quad used MultiBufferSource, RenderType.entityTranslucent and
    // the removed Particle.render(VertexConsumer, Camera, float) hook (plus roll/rCol/alpha fields).
    // Camera-offset/shake/lifetime logic preserved in tick(); re-implement the quad draw against the
    // new ParticleGroup/ParticleGroupRenderState API.

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.NO_RENDER;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new VoidBeingEyeParticle(worldIn, x, y, z, (float) xSpeed, (float) ySpeed);
        }
    }
}
