package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import org.joml.Quaternionf;

public class GobthumperParticle extends SingleQuadParticle {

    private float fadeR;
    private float fadeG;
    private float fadeB;

    protected GobthumperParticle(ClientLevel world, double x, double y, double z, TextureAtlasSprite sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0, sprite);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.setSize(6.0F, 6.0F);
        this.setColor(1F, 0.7F, 1F);
        this.lifetime = 20;
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.quadSize = 0.4F;
        this.friction = 1F;
    }

    public void setFadeColor(int i) {
        this.fadeR = (float) ((i & 16711680) >> 16) / 255.0F;
        this.fadeG = (float) ((i & '\uff00') >> 8) / 255.0F;
        this.fadeB = (float) ((i & 255) >> 0) / 255.0F;
    }

    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        float f = ((float) this.age - (float) (this.lifetime / 2)) / (float) this.lifetime;
        float f1 = this.age / (float) this.lifetime;
        float f2 = 1F - 0.1F * f1;
        friction = 1F - 0.65F * f1;
        if (this.age > this.lifetime / 2) {
            this.setAlpha(1.0F - f * 2F);
        }
        this.rCol += (fadeR - this.rCol) * 0.1F;
        this.gCol += (fadeG - this.gCol) * 0.1F;
        this.bCol += (fadeB - this.bCol) * 0.1F;
        this.hasPhysics = this.age > 3;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.move(this.xd, this.yd, this.zd);
            this.xd *= this.friction;
            this.yd *= this.friction;
            this.zd *= this.friction;
        }
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public int getLightCoords(float partialTicks) {
        return 240;
    }

    public float getQuadSize(float scaleFactor) {
        return this.quadSize * Mth.clamp(((float) this.age + scaleFactor) / (float) this.lifetime, 0.0F, 1.0F) * 6.0F;
    }

    // 26.2 render port: the original drew two cross-oriented (X +/- 90deg) world-fixed signal quads
    // via a custom render(VertexConsumer, Camera, float) override that ignored camera facing. That hook
    // was removed in 26.2 (particles extract into QuadParticleRenderState). We reproduce the dual-quad
    // look by overriding extract and adding two quads through the base extractRotatedQuad(state,
    // rotation, x, y, z, partialTick) overload with the two fixed X rotations.
    @Override
    public void extract(QuadParticleRenderState particleTypeRenderState, Camera camera, float partialTickTime) {
        net.minecraft.world.phys.Vec3 pos = camera.position();
        float x = (float) (Mth.lerp(partialTickTime, this.xo, this.x) - pos.x());
        float y = (float) (Mth.lerp(partialTickTime, this.yo, this.y) - pos.y());
        float z = (float) (Mth.lerp(partialTickTime, this.zo, this.z) - pos.z());
        this.extractRotatedQuad(particleTypeRenderState, new Quaternionf().rotateX((float) (-Math.PI * 0.5F)), x, y, z, partialTickTime);
        this.extractRotatedQuad(particleTypeRenderState, new Quaternionf().rotateX((float) (Math.PI * 0.5F)), x, y, z, partialTickTime);
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Factory(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            GobthumperParticle particle = new GobthumperParticle(worldIn, x, y, z, spriteSet.get(random));
            int gumwormColor;
            if (xSpeed == 0) {
                gumwormColor = 0X5AEDCB;
            } else if (xSpeed == 1) {
                gumwormColor = 0XFFCF54;
            } else {
                gumwormColor = 0XB23EF4;
            }
            particle.setFadeColor(gumwormColor);
            return particle;
        }
    }
}
