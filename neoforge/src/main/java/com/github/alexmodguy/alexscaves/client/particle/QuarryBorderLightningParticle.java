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
import net.neoforged.api.distmarker.Dist;
import org.joml.Vector4f;

public class QuarryBorderLightningParticle extends Particle implements ILightningParticle {

    private LightningRender lightningRender = new LightningRender();
    private static final Vector4f LIGHTNING_COLOR = new Vector4f(0.71F, 0.76F, 0.95F, 0.3F);

    public QuarryBorderLightningParticle(ClientLevel world, double x, double y, double z, double xd, double yd, double zd) {
        super(world, x, y, z);
        this.setSize(6.0F, 6.0F);
        this.x = x;
        this.y = y;
        this.z = z;
        Vec3 lightningTo = new Vec3(xd - x, yd - y, zd - z);
        this.lifetime = 5;
        int sections = (int) (4 * lightningTo.length());
        LightningBoltData.BoltRenderInfo boltData = new LightningBoltData.BoltRenderInfo(0.015F, 0.025F, 0.0F, 0.0F, LIGHTNING_COLOR, 0.7F);
        LightningBoltData bolt = new LightningBoltData(boltData, Vec3.ZERO, lightningTo, sections)
                .size(0.1F + random.nextFloat() * 0.1F)
                .lifespan(this.lifetime)
                .spawn(LightningBoltData.SpawnFunction.NO_DELAY);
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


    // TODO(26.2-render): original drew the Citadel LightningBolt via a custom
    // render(VertexConsumer, Camera, float) override using MultiBufferSource + PoseStack, both removed
    // in 26.2. The LightningRender/bolt are still built and updated in the constructor; reattach the
    // draw through the new particle submit pipeline when the render pass is revisited.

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
            return new QuarryBorderLightningParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed);
        }
    }
}
