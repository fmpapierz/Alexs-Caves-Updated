package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.entity.living.SauropodBaseEntity;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StunStarParticle extends AbstractTrailParticle {

    private static final Identifier CENTER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/stun_star.png");
    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/teletor_trail.png");

    private final int entityId;

    private final float offset;
    private boolean reverseOrbit;

    protected StunStarParticle(ClientLevel world, double x, double y, double z, int entityId, float offset) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        this.xd = 0;
        this.yd = 0;
        this.offset = offset;
        this.zd = 0;
        // TODO(26.2-render): alpha field removed from Particle base (was SingleQuadParticle); reapply via render state.
        this.entityId = entityId;
        this.hasPhysics = false;
        this.reverseOrbit = random.nextBoolean();
        this.lifetime = 30 + this.random.nextInt(5);
        Vec3 vec3 = getOrbitPos();
        this.setPos(vec3.x, vec3.y, vec3.z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    @Override
    public int getLightCoords(float partialTicks) {
        return 240;
    }

    // TODO(26.2-render): custom center-quad + trail draw used MultiBufferSource, RenderType.entityTranslucent
    // and the removed Particle.render(VertexConsumer, Camera, float) hook (plus the old roll/rCol/alpha fields).
    // Rendering now goes through ParticleGroup/ParticleGroupRenderState. Orbit/lifetime logic preserved below;
    // re-implement the star + trail quads against the new particle render API.

    public void tick() {
        this.xd *= 0.9;
        this.yd *= 0.9;
        this.zd *= 0.9;
        // TODO(26.2-render): roll/oRoll fields removed from Particle base (render hook gone);
        // re-apply the spin (Math.PI * sin(age*0.6) * 0.3) via the new particle render state.
        super.tick();
        this.trailA = 0.2F * Mth.clamp(age / (float) this.lifetime * 32.0F, 0.0F, 1.0F);
        if (entityId != -1) {
            Vec3 orbit = getOrbitPos();
            this.setPos(orbit.x, orbit.y, orbit.z);
            Entity entity = level.getEntity(entityId);
            if (entity instanceof LivingEntity living && !living.hasEffect(ACEffectRegistry.STUNNED)) {
                this.remove();
            }
        }
    }

    public Vec3 getOrbitPos() {
        Entity entity = level.getEntity(entityId);
        if (entity != null) {
            float angle = this.age * 10 + offset;
            Vec3 eyes;
            Vec3 orbitOffset;
            if(entity instanceof SauropodBaseEntity sauropod){
                eyes = sauropod.headPart.position().add(0, 1, 0);
                orbitOffset = new Vec3(0, 0, 1.9F).yRot(angle * (reverseOrbit ? -1 : 1) * (float) (Math.PI / 180F));
            }else{
                eyes = entity.getEyePosition().add(entity.getViewVector(0.0F).scale(entity.getBbWidth() * 0.85F)).add(0, 0.5 + 0.12 * entity.getBbHeight(), 0);
                orbitOffset = new Vec3(0, 0, entity.getBbWidth() * 0.5F + 0.2F).yRot(angle * (reverseOrbit ? -1 : 1) * (float) (Math.PI / 180F));
            }
            return eyes.add(orbitOffset);
        }
        return Vec3.ZERO;
    }

    @Override
    public float getTrailHeight() {
        return 0.4F;
    }

    @Override
    public Identifier getTrailTexture() {
        return TRAIL_TEXTURE;
    }


    @Override
    public int sampleCount() {
        return Math.min(10, lifetime - age);
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            StunStarParticle particle = new StunStarParticle(worldIn, x, y, z, (int) xSpeed, (float) ySpeed);
            particle.trailR = 1.0F;
            particle.trailG = 1.0F;
            particle.trailB = 1.0F;
            return particle;
        }
    }
}
