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

public class PurpleWitchMagicParticle extends AbstractTrailParticle {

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

    public int getLightCoords(float partialTicks) {
        return 240;
    }

    // TODO(26.2-render): the center quad + trail were drawn by a custom
    // render(VertexConsumer, Camera, float) override using MultiBufferSource,
    // ACRenderTypes.itemEntityTranslucentCull / RenderType.entityTranslucent, camera.rotation(),
    // Axis.ZP, ARGB.color and the removed Particle.render hook (plus roll/oRoll/rCol fields).
    // Rendering now flows through a ParticleGroup/ParticleGroupRenderState. Target-seeking tick
    // physics and trail color/alpha are preserved below; re-implement the billboard + trail quads
    // against the new particle render API. getTexture()/getTrailTexture() retained for that pass.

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
