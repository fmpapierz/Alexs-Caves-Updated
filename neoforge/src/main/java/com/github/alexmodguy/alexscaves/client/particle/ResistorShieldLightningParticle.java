package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningBoltData;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

public class ResistorShieldLightningParticle extends Particle implements ILightningParticle {

    private LightningRender lightningRender = new LightningRender();

    public ResistorShieldLightningParticle(ClientLevel world, double x, double y, double z, double xd, double yd, double zd, boolean blue) {
        super(world, x, y, z);
        this.setSize(6.0F, 6.0F);
        this.x = x;
        this.y = y;
        this.z = z;
        Vec3 lightningTo = new Vec3(xd - x, yd - y, zd - z);
        this.lifetime = 5;
        int sections = 1 + (int) (9 * lightningTo.length());
        LightningBoltData.BoltRenderInfo boltData = new LightningBoltData.BoltRenderInfo(0.1F, 0.1F, 0.3F, 0.5F, new Vector4f(blue ? 0.1F : 0.8F, 0.1F, blue ? 0.8F : 0.1F, 0.3F), 0.4F);
        LightningBoltData bolt = new LightningBoltData(boltData, Vec3.ZERO, lightningTo, sections)
                .size(0.1F + random.nextFloat() * 0.1F)
                .lifespan(this.lifetime)
                .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE);
        lightningRender.update(this, bolt, 1.0F);
    }

    public boolean shouldCull() {
        return false;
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


    // TODO(26.2-render): custom LightningRender draw used MultiBufferSource + the removed
    // Particle.render(VertexConsumer, Camera, float) hook. Both are gone in 26.2; rendering now goes
    // through ParticleGroup/ParticleGroupRenderState registered with the ParticleEngine. Lightning
    // physics/lifetime preserved; re-implement the bolt draw against the new particle render API.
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

    public static class ScarletFactory implements ParticleProvider<SimpleParticleType> {

        public ScarletFactory() {
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            ResistorShieldLightningParticle particle = new ResistorShieldLightningParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, false);
            return particle;
        }
    }

    public static class AzureFactory implements ParticleProvider<SimpleParticleType> {

        public AzureFactory() {
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            ResistorShieldLightningParticle particle = new ResistorShieldLightningParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, true);
            return particle;
        }
    }
}
