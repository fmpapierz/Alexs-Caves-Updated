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

// TODO(26.2-render): DEFERRED — cannot be ported to a single quad within this file alone.
// The original StunStarParticle drew TWO things through the removed
// Particle.render(VertexConsumer, Camera, float) hook (+ MultiBufferSource):
//   (1) a camera-facing "stun star" BILLBOARD quad (RenderType.entityTranslucent(stun_star.png))
//       with a Z-axis spin (roll = PI * sin(age*0.6) * 0.3), and
//   (2) the inherited multi-segment TRAIL tendril (AbstractTrailParticle geometry — not a quad;
//       teletor_trail.png).
//
// In 26.2 the per-particle render hook and MultiBufferSource are gone. The center star (1) IS a
// pure rotated, camera-facing single quad, so it maps cleanly onto SingleQuadParticle
// (getLayer() -> SingleQuadParticle.Layer.TRANSLUCENT or .bySprite(sprite); the engine draws it
// from pos/quadSize/roll/rCol-gCol-bCol/alpha via QuadParticleRenderState). BUT SingleQuadParticle
// requires a TextureAtlasSprite, and this particle is registered with RegisterParticleProvidersEvent
// .registerSpecial (ClientProxy#setupParticles, ACParticleRegistry.STUN_STAR) which supplies NO
// SpriteSet. ParticleResources keeps its spriteSets map private with no by-id accessor, so a
// registerSpecial factory has no compile-safe way to obtain the stun_star sprite. (Same structural
// blocker deferred ProtonParticle.)
//
// TO RE-ENABLE (needs an edit OUTSIDE this file):
//   (a) In ClientProxy#setupParticles change
//         registry.registerSpecial(ACParticleRegistry.STUN_STAR.get(), new StunStarParticle.Factory());
//       to
//         registry.registerSpriteSet(ACParticleRegistry.STUN_STAR.get(), StunStarParticle.Factory::new);
//       (stun_star.json already exists under assets/alexscaves/particles/, so the sprite is baked
//       into the particle atlas; empty "{}" defaults the sprite to alexscaves:stun_star.)
//   (b) Convert this class to `extends SingleQuadParticle`, take a SpriteSet in the ctor
//       (super(world, x, y, z, 0, 0, 0, spriteSet.first())), implement
//       `protected SingleQuadParticle.Layer getLayer() { return SingleQuadParticle.Layer.TRANSLUCENT; }`,
//       and move the spin into tick() via `this.oRoll = this.roll; this.roll = (float)(Math.PI *
//       Math.sin(age * 0.6F) * 0.3F);` (the base already lerps oRoll->roll about the camera Z axis).
//       Keep the orbit/lifetime/remove-on-unstunned logic below verbatim.
//   (c) The (2) trail tendril still cannot be a single quad; drop it or restore it via a dedicated
//       ParticleGroup/ParticleGroupRenderState (see AbstractTrailParticle#getGroup note). The center
//       star is the primary visible effect, so (a)+(b) alone restore the particle.
//
// Until then this stays extends AbstractTrailParticle (getGroup() == NO_RENDER) so it ticks/orbits
// without crashing. Orbit / lifetime / trail-alpha logic below is fully preserved.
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

    public void tick() {
        this.xd *= 0.9;
        this.yd *= 0.9;
        this.zd *= 0.9;
        // TODO(26.2-render): roll/oRoll spin (Math.PI * sin(age*0.6) * 0.3) belongs on the
        // SingleQuadParticle render state once this is re-enabled (see header note).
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
