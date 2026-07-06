package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SplashModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class BigSplashParticle extends Particle implements ACCustomRenderParticle {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/splash.png");
    private static final Identifier TEXTURE_OVERLAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/splash_overlay.png");
    private static final SplashModel MODEL = new SplashModel();
    private float scale;
    private float alpha = 1.0F;
    private final int waterColor;

    protected BigSplashParticle(ClientLevel level, double x, double y, double z, float scale, int lifetime) {
        super(level, x, y, z);
        this.gravity = 0.0F;
        this.lifetime = lifetime;
        this.scale = scale;
        this.waterColor = BiomeColors.getAverageWaterColor(level, BlockPos.containing(x, y, z));
        this.setSize(3.0F, 3.0F);
    }

    public boolean shouldCull() {
        return false;
    }

    public void tick() {
        super.tick();
        int k = this.lifetime - this.age;
        if (k < 5) {
            float f = k / 5F;
            this.alpha = f;
        } else {
            for (int j = 0; j < scale * 2 + 1; j++) {
                Vec3 sputterFrom = new Vec3((level.getRandom().nextFloat() - 0.5F) * 0.1F * scale, -0.25F, (level.getRandom().nextFloat() - 0.5F) * 0.1F * scale).add(this.x, this.y, this.z);
                this.level.addParticle(ACParticleRegistry.BIG_SPLASH_EFFECT.get(), sputterFrom.x, sputterFrom.y, sputterFrom.z, (level.getRandom().nextFloat() - 0.5F) * 0.2F, 0.3F + level.getRandom().nextFloat() * 0.2F, (level.getRandom().nextFloat() - 0.5F) * 0.2F);
            }

        }
    }

    public void remove() {
        super.remove();
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        float f = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cameraPos.x());
        float f1 = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cameraPos.y());
        float f2 = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cameraPos.z());
        int packedLight = this.getLightCoords(partialTick);
        float colorR = (waterColor >> 16 & 255) / 255F;
        float colorG = (waterColor >> 8 & 255) / 255F;
        float colorB = (waterColor & 255) / 255F;
        PoseStack posestack = new PoseStack();
        posestack.translate(f, f1 - 0.5F, f2);
        posestack.scale(-scale, -scale, scale);
        MODEL.setupAnim(null, 0, lifetime, age + partialTick, 0, 0);
        ACEntityRenderHelper.submit(collector, posestack, RenderTypes.entityTranslucent(TEXTURE), MODEL, packedLight, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(alpha, colorR, colorG, colorB));
        ACEntityRenderHelper.submit(collector, posestack, RenderTypes.entityTranslucent(TEXTURE_OVERLAY), MODEL, packedLight, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F));
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            if (xSpeed == 0.0) {
                xSpeed = 1.0F;
            }
            int lifetime = 5 + (int) Math.round(ySpeed * 5);
            return new BigSplashParticle(worldIn, x, y, z, (float) Math.max(0.5F, xSpeed), lifetime);
        }
    }
}
