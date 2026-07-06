package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.WatcherModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class WatcherAppearanceParticle extends Particle implements ACCustomRenderParticle {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher_appearance.png");
    private final WatcherModel model = new WatcherModel();

    private WatcherAppearanceParticle(ClientLevel lvl, double x, double y, double z) {
        super(lvl, x, y, z);
        this.setSize(12, 12);
        this.gravity = 0.0F;
        this.lifetime = 30;
    }

    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        float age = this.age + partialTick;
        float f = (age - 5) / (float) (this.lifetime - 5);
        float initalFlip = Math.min(f, 0.1F) / 0.1F;
        float scale = 1;
        PoseStack posestack = new PoseStack();
        posestack.mulPose(Minecraft.getInstance().gameRenderer.mainCamera().rotation());
        posestack.translate(0.0D, 0F, -1.2F);
        posestack.mulPose(Axis.XP.rotationDegrees(0F));
        posestack.scale(-scale, -scale, scale);
        posestack.translate(0.0D, 0.5F, 2 + (1F - initalFlip));
        this.model.positionForParticle(partialTick, age);
        int color = ARGB.colorFromFloat(Mth.clamp(1 - f * f, 0F, 1F), 1.0F, 1.0F, 1.0F);
        ACEntityRenderHelper.submit(collector, posestack, ACRenderTypes.getWatcherAppearance(TEXTURE), this.model, 240, OverlayTexture.NO_OVERLAY, color);
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new WatcherAppearanceParticle(worldIn, x, y, z);
        }
    }
}
