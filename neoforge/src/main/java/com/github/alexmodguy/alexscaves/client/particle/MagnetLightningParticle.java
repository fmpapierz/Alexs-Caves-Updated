package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningBoltData;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector4f;

public class MagnetLightningParticle extends Particle implements ILightningParticle {

    private LightningRender lightningRender = new LightningRender();

    public MagnetLightningParticle(ClientLevel world, double x, double y, double z, double xd, double yd, double zd) {
        super(world, x, y, z);
        this.setSize(3.0F, 3.0F);
        this.x = x;
        this.y = y;
        this.z = z;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        Vec3 lightningTo = findLightningToPos(world, x, y, z, 32);
        Vec3 to = lightningTo.subtract(x, y, z);
        this.lifetime = (int) Math.ceil(to.length());
        int sections = 4 * this.lifetime;
        boolean blue = random.nextBoolean();
        LightningBoltData.BoltRenderInfo boltData = new LightningBoltData.BoltRenderInfo(0.2F, 0.1F, 0.2F, 0.6F, new Vector4f(blue ? 0.1F : 0.8F, 0.1F, blue ? 0.8F : 0.1F, 0.3F), 0.5F);
        LightningBoltData bolt = new LightningBoltData(boltData, Vec3.ZERO, to, sections)
                .size(0.3F + random.nextFloat() * 0.2F)
                .lifespan(this.lifetime + 1)
                .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE);
        lightningRender.update(this, bolt, 1.0F);
    }

    public boolean shouldCull() {
        return false;
    }

    private Vec3 findLightningToPos(ClientLevel world, double x, double y, double z, int range) {
        Vec3 vec3 = new Vec3(x, y, z);
        for (int i = 0; i < 10; i++) {
            Vec3 vec31 = vec3.add(random.nextFloat() * range - range / 2F, random.nextFloat() * range - range / 2F, random.nextFloat() * range - range / 2F);
            if (canSeeBlock(vec3, vec31)) {
                return vec31;
            }
        }
        return vec3;
    }

    private boolean canSeeBlock(Vec3 from, Vec3 to) {
        BlockHitResult result = this.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return Vec3.atCenterOf(result.getBlockPos()).distanceTo(to) < 3.0F;
    }


    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.move(this.xd, this.yd, this.zd);
            this.yd -= (double) this.gravity;
        }
    }


    // TODO(26.2-render): original drew a Citadel LightningBoltData bolt (multi-segment 3D
    // lightning geometry) via a custom render(VertexConsumer, Camera, float) override that pushed a
    // PoseStack and called lightningRender.render(partialTick, pose, MultiBufferSource). This is NOT a
    // single-quad particle, so SingleQuadParticle/TextureSheetParticle cannot represent it. 26.2 removed
    // the per-particle render hook and MultiBufferSource; quad particles now render through
    // SingleQuadParticle.extract -> QuadParticleRenderState, and there is no equivalent public hook for a
    // particle to submit arbitrary geometry. The LightningRender/bolt data are still built and updated in
    // the ctor. To restore: bridge lightningRender.render into the new SubmitNodeCollector/render-state
    // pipeline (likely as a dedicated custom render layer rather than a Particle), then re-enable drawing.
    // Until then this stays getGroup()==NO_RENDER (compiles, spawns, ticks, but draws nothing).

    @Override
    public ParticleRenderType getGroup() {
        return LightningParticleGroup.LIGHTNING;
    }

    @Override
    public com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender ac_getLightningRender() {
        return this.lightningRender;
    }

    @Override
    public net.minecraft.world.phys.Vec3 ac_getRenderPos(float partialTick) {
        return new net.minecraft.world.phys.Vec3(net.minecraft.util.Mth.lerp(partialTick, this.xo, this.x), net.minecraft.util.Mth.lerp(partialTick, this.yo, this.y), net.minecraft.util.Mth.lerp(partialTick, this.zo, this.z));
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Factory() {
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new MagnetLightningParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed);
        }
    }
}
