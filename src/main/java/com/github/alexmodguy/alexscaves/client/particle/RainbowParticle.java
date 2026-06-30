package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Optional;

public class RainbowParticle extends Particle {
    public static final ParticleLimit PARTICLE_GROUP = new ParticleLimit(100);
    // TODO(26.2-render): RAINBOW_RENDER_TYPE used ACRenderTypes.getRainbow(Identifier) for the old
    // render(VertexConsumer, Camera, float) path; re-create against the new particle render API.
    private static final Identifier RAINBOW_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/rainbow.png");
    public int rainbowVecCount = 64;
    public int fadeSpeed = 15;
    public int fillSpeed = 40;
    public Vec3 origin;

    public Vec3 target;

    public double totalDistance;

    public double angle;

    protected Vec3[] bakedRainbowVecs;
    public float alphaProgression;
    private float prevAlphaProgression;

    // 26.2: Particle no longer exposes an 'alpha' field (render hook removed); keep our own.
    protected float alpha = 1.0F;
    private float prevAlpha;

    public RainbowParticle(ClientLevel world, double x, double y, double z, double xd, double yd, double zd) {
        super(world, x, y, z, 0, 0, 0);
        this.origin = new Vec3(x, y, z);
        this.target = new Vec3(xd, yd, zd);
        this.totalDistance = origin.distanceTo(target);
        rainbowVecCount = 64;
        bakedRainbowVecs = new Vec3[rainbowVecCount];
        rebakeRainbowVecs(totalDistance);
        this.lifetime = (int) (fillSpeed + this.totalDistance * 4);
        this.gravity = 0;
        this.setSize(3.0F, 3.0F);
    }

    protected void rebakeRainbowVecs(double totalDistance) {
        Vec3 rotateZero = new Vec3(totalDistance, 0, 0);
        for (int i = 0; i < rainbowVecCount; i++) {
            float lifeAt = i / (float) rainbowVecCount;
            float ageJump = (float) Math.sin(lifeAt * Math.PI);
            bakedRainbowVecs[i] = rotateZero.scale(lifeAt).add(0, ageJump * Math.max(totalDistance, 1F), 0);
        }
        Vec3 vecForAngle = target.subtract(origin);
        this.angle = Math.atan2(vecForAngle.x, vecForAngle.z);
    }

    public boolean shouldCull() {
        return false;
    }

    // TODO(26.2-render): the rainbow arc was drawn by a custom render(VertexConsumer, Camera, float)
    // override using MultiBufferSource + ACRenderTypes.getRainbow and the removed Particle.render hook.
    // Rendering now flows through a ParticleGroup/ParticleGroupRenderState registered with the
    // ParticleEngine. Geometry baking (bakedRainbowVecs), angle/alpha progression and lifetime are
    // preserved below; re-implement the quad strip against the new particle render API.

    public void scaleRainbow(float partialTick, PoseStack posestack) {
    }

    protected float getRainbowWidth() {
        return 0.5F;
    }

    protected float processAngle(float angle, float partialTick, PoseStack posestack) {
        return angle;
    }

    private float calcAlphaForVertex(int vertIndex, float alphaIn) {
        return Mth.clamp(alphaIn - vertIndex, 0, 1F);
    }

    @Override
    public ParticleRenderType getGroup() {
        // TODO(26.2-render): custom rainbow render group removed; suppress draw until reimplemented.
        return ParticleRenderType.NO_RENDER;
    }

    public void tick() {
        super.tick();
        this.prevAlpha = alpha;
        this.prevAlphaProgression = alphaProgression;
        int left = lifetime - age;
        if (left <= fadeSpeed) {
            this.alpha = left / (float) fadeSpeed;
        } else {
            float ageClamp = Mth.clamp(age / ((float) lifetime - fillSpeed), 0, 1F);
            this.alphaProgression = ageClamp * rainbowVecCount;
        }

    }

    @Override
    public Optional<ParticleLimit> getParticleLimit() {
        return Optional.of(PARTICLE_GROUP);
    }

    @OnlyIn(Dist.CLIENT)
    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Factory() {
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new RainbowParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed);
        }
    }
}
