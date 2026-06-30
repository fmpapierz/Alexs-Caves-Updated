package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class VoidBeingTendrilParticle extends Particle {

    private static final Identifier TENDRIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/void_being_cloud_tendril.png");

    private Vec3 tipTarget;
    private double tipX;
    private double tipY;
    private double tipZ;
    private double prevTipX;
    private double prevTipY;
    private double prevTipZ;

    private float animationOffset = 0;
    private int targetId = -1;
    private float size;

    private int seekByTime = 0;
    private float cameraOffsetX = 0;
    private float cameraOffsetY = 0;

    private VoidBeingTendrilParticle(ClientLevel world, double x, double y, double z, double targetId, double seekByTime) {
        super(world, x, y, z);
        this.setSize(1, 1);
        this.gravity = 0.0F;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.lifetime = 300;
        this.size = 1.0F;
        tipTarget = new Vec3(random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F).normalize().scale(12).add(x, y, z);
        this.targetId = (int) targetId;
        this.animationOffset = (float) (Math.PI * random.nextFloat());
        this.tipX = x;
        this.tipY = y;
        this.tipZ = z;
        this.cameraOffsetX = (random.nextFloat() - 0.5F) * 1.3F;
        this.cameraOffsetY = (random.nextFloat() - 0.5F) * 1.3F;
        this.seekByTime = (int) seekByTime;
    }

    public void tick() {
        super.tick();
        prevTipX = tipX;
        prevTipY = tipY;
        prevTipZ = tipZ;
        Entity entityTarget = null;
        if (targetId != -1 && age > this.seekByTime) {
            entityTarget = Minecraft.getInstance().level.getEntity(targetId);
            if (entityTarget == null) {
                targetId = -1;
                this.remove();
            } else {
                tipTarget = entityTarget.position().add(0, 0.25F, 0);
            }
        }
        if (tipTarget != null) {
            float ageSmooth = age * 0.3F;
            Vec3 tippening = tipTarget.subtract(tipX, tipY, tipZ);
            if (entityTarget == null) {
                tippening = tippening.add((float) Math.sin(ageSmooth + animationOffset), (float) Math.cos(ageSmooth - Math.PI / 2 + animationOffset), -(float) Math.cos(ageSmooth + animationOffset));
            }
            if (tippening.length() > 1F) {
                tippening = tippening.normalize();
            }
            tipX += tippening.x * 0.2;
            tipY += tippening.y * 0.2;
            tipZ += tippening.z * 0.2;
            if (entityTarget == null && random.nextFloat() < 0.1F) {
                tipTarget = new Vec3(random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F).normalize().scale(12).add(x, y, z);
            }
        }
        this.xd *= 0.97D;
        this.yd *= 0.97D;
        this.zd *= 0.97D;
    }


    // TODO(26.2-render): the multi-sample tendril ribbon used MultiBufferSource,
    // ACRenderTypes.itemEntityTranslucentCull, the removed Particle.render(VertexConsumer, Camera, float)
    // hook, and Camera.getXRot/getYRot (now xRot()/yRot()). The tip-seeking/wiggle/lifetime logic is
    // preserved in tick(); re-implement the ribbon draw (getTendrilPosition / camera-angle blend)
    // against the new ParticleGroup/ParticleGroupRenderState API.

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.NO_RENDER;
    }


    @OnlyIn(Dist.CLIENT)
    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new VoidBeingTendrilParticle(worldIn, x, y, z, xSpeed, ySpeed);
        }
    }
}
