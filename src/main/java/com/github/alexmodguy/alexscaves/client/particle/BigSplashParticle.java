package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SplashModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class BigSplashParticle extends Particle {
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
        // 26.2: custom model-based splash rendering requires a dedicated ParticleGroup /
        // ParticleGroupRenderState submitted via SubmitNodeCollector (the old
        // render(VertexConsumer, Camera, float) hook, MultiBufferSource and direct
        // RenderType.entityTranslucent buffering were removed). Until that infra exists,
        // suppress rendering rather than crash; spawn/tick logic (including the
        // BIG_SPLASH_EFFECT sputter particles) is preserved. See crossCutting note.
        return ParticleRenderType.NO_RENDER;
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
