package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class ProtonParticle extends MagneticOrbitParticle {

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

    // TODO(26.2-render): DEFERRED — needs the new custom particle render pipeline; a single quad
    // cannot represent this particle. The original drew TWO things:
    //   (1) the inherited multi-segment TRAIL tendril (AbstractTrailParticle geometry — not a quad), and
    //   (2) a camera-facing "proton core" BILLBOARD quad (ACRenderTypes.itemEntityTranslucentCull),
    // both via a custom render(VertexConsumer, Camera, float) override feeding a MultiBufferSource.
    // In 26.2 that per-particle render hook and MultiBufferSource are gone: quad particles now must
    // extend SingleQuadParticle and only implement getLayer() (the engine draws the quad via
    // QuadParticleRenderState / ParticleRenderType.SINGLE_QUADS). This class cannot take that route:
    // it is welded to the AbstractTrailParticle -> MagneticOrbitParticle chain (which returns
    // NO_RENDER) for its orbit tick + trail fields, and TremorzillaProtonParticle extends it and
    // depends on those fields, so its superclass cannot be swapped to SingleQuadParticle.
    // To re-enable: (a) restore the trail through a dedicated ParticleGroup/ParticleGroupRenderState
    // registered with the ParticleEngine (see AbstractTrailParticle#getGroup note), and (b) draw the
    // core as its own SingleQuadParticle-style quad on SingleQuadParticle.Layer.TRANSLUCENT
    // (or .bySprite(core sprite)) using rCol/gCol/bCol + getAlpha() over lifetime.
    // Tick / orbit / trail-alpha logic below is fully preserved.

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
