package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;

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


    // TODO(26.2-render): NOT convertible to SingleQuadParticle/TextureSheetParticle. This particle is
    // registered via registry.registerSpecial (no SpriteSet), and its TEXTURES are standalone .png files
    // drawn through RenderType.entityTranslucent(location) -- they are NOT stitched into the particle atlas,
    // so there is no TextureAtlasSprite for the base SingleQuadParticle draw. The original also displaced the
    // camera-facing quad by a per-quad screen-space cameraOffsetX/Y plus a sinusoidal shake/bob, which the
    // base quad pipeline (centered on the particle's own position) cannot reproduce. It used the removed
    // Particle.render(VertexConsumer, Camera, float) hook + MultiBufferSource. Camera-offset/shake/lifetime
    // logic is preserved in tick(); re-implement the quad draw as a custom particle render pass (own
    // RenderType for the raw textures) against the new ParticleGroup/ParticleGroupRenderState API.

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.NO_RENDER;
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new VoidBeingEyeParticle(worldIn, x, y, z, (float) xSpeed, (float) ySpeed);
        }
    }
}
