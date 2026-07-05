package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.entity.TremorzillaRenderer;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class TremorzillaProtonParticle extends ProtonParticle {

    // TODO(26.2-render, DEFERRED): this particle draws CUSTOM GEOMETRY that a single quad cannot
    // represent, so it cannot be ported to SingleQuadParticle/TextureSheetParticle. It inherits two
    // things from its chain (TremorzillaProtonParticle -> ProtonParticle -> MagneticOrbitParticle ->
    // AbstractTrailParticle -> Particle):
    //   (1) a multi-segment TRAIL RIBBON (strip of sampleCount() quads following trailPositions[],
    //       tinted by trailR/G/B/A, sized by getTrailHeight(), textured by getTrailTexture()), and
    //   (2) a camera-facing proton-core BILLBOARD quad drawn on top of the trail.
    // Both were emitted through the old render(VertexConsumer, Camera, float) hook + MultiBufferSource,
    // all removed in 26.2. AbstractTrailParticle already defers by returning ParticleRenderType.NO_RENDER,
    // so nothing renders yet. Reattaching requires a dedicated custom particle-group render pipeline
    // (ParticleGroup / ParticleGroupRenderState registered with the ParticleEngine) that does not yet
    // exist in this port. Tick / orbit / mouth-tracking / fade logic below is fully preserved and compiles;
    // the trailR/G/B color set by the factories is retained so the trail renders correctly once reattached.

    private static final Identifier CENTER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/tremorzilla_proton.png");
    private final int tremorzillaId;
    private final float initialXRot;
    private final float initialYRot;

    protected TremorzillaProtonParticle(ClientLevel world, double x, double y, double z, int entityId) {
        super(world, x, y, z, 0, 0, 0);
        this.lifetime = 20;
        orbitOffset = new Vec3(0, 0, 1.0F + random.nextFloat() * 0.2F);
        this.orbitSpeed = 10;
        this.tremorzillaId = entityId;
        setInMouthPos(1.0F);
        this.setPos(this.orbitX, this.orbitY, this.orbitZ);
        this.initialXRot = random.nextFloat() * 180F;
        this.initialYRot = random.nextFloat() * 180F;

    }

    public Identifier getTexture() {
        return CENTER_TEXTURE;
    }

    @Override
    public float getTrailHeight() {
        return 0.5F;
    }


    public void tick() {
        this.setInMouthPos(1.0F);
        super.tick();
        float fadeIn = 0.8F * Mth.clamp(age / (float) this.lifetime * 32.0F, 0.0F, 1.0F);
        float fadeOut = Mth.clamp( 1F - age / (float) this.lifetime * 0.5F, 0.0F, 1.0F);
        this.trailA = fadeIn * fadeOut;
    }

    public float getAlpha() {
        return age < 2 ? 0.0F : 1.0F;
    }

    @Override
    public Vec3 getOrbitPosition(float angle) {
        Vec3 center = new Vec3(orbitX, orbitY, orbitZ);
        Vec3 add = orbitOffset.scale(orbitDistance).yRot((float)Math.toRadians(initialYRot)).xRot((float)Math.toRadians(initialXRot));
        float rot = angle * (reverseOrbit ? -orbitSpeed : orbitSpeed) * (float) (Math.PI / 180F);
        switch (orbitAxis) {
            case 0:
                add = add.xRot(rot);
                break;
            case 1:
                add = add.yRot(rot);
                break;
            case 2:
                add = add.zRot(rot);
                break;
        }
        return center.add(add);
    }

    public void setInMouthPos(float partialTick) {
        if (tremorzillaId != -1 && level.getEntity(tremorzillaId) instanceof TremorzillaEntity entity) {
            Vec3 mouthPos = TremorzillaRenderer.getMouthPositionFor(tremorzillaId);
            if (mouthPos != null) {
                Vec3 translate = mouthPos.yRot((float) (Math.PI - entity.yBodyRot * ((float) Math.PI / 180F)));
                Vec3 newOrbit = new Vec3(entity.getX() + translate.x, entity.getY() + translate.y, entity.getZ() + translate.z);
                this.orbitX = newOrbit.x;
                this.orbitY = newOrbit.y;
                this.orbitZ = newOrbit.z;
            }
            if(entity.getBeamProgress(1.0F) <= 0){
                this.remove();
            }
        }
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            TremorzillaProtonParticle particle = new TremorzillaProtonParticle(worldIn, x, y, z, (int)xSpeed);
            // setColor(float,float,float) removed from the Particle hierarchy in 26.2; only the trail tint
            // survives (read by the deferred trail renderer). See the DEFERRED note on the class.
            particle.trailR = 0F;
            particle.trailG = 1.0F;
            particle.trailB = 0F;
            return particle;
        }
    }

    public static class RetroFactory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            TremorzillaProtonParticle particle = new TremorzillaProtonParticle(worldIn, x, y, z, (int)xSpeed);
            // setColor removed in 26.2; only the trail tint survives. See the DEFERRED note on the class.
            particle.trailR = 0.5F;
            particle.trailG = 0.2F;
            particle.trailB = 1.0F;
            return particle;
        }
    }

    public static class TectonicFactory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            TremorzillaProtonParticle particle = new TremorzillaProtonParticle(worldIn, x, y, z, (int)xSpeed);
            // setColor removed in 26.2; only the trail tint survives. See the DEFERRED note on the class.
            particle.trailR = 1.0F;
            particle.trailG = 0.85F;
            particle.trailB = 0.15F;
            return particle;
        }
    }
}
