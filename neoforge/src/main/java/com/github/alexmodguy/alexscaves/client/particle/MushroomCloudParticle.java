package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.MushroomCloudModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.sound.NuclearExplosionSound;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

public class MushroomCloudParticle extends Particle implements ACCustomRenderParticle {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/mushroom_cloud.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/mushroom_cloud_glow.png");
    private static final Identifier TEXTURE_PINK = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/mushroom_cloud_pink.png");
    private static final Identifier TEXTURE_PINK_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/mushroom_cloud_pink_glow.png");
    private static final MushroomCloudModel MODEL = new MushroomCloudModel();
    private static final int BALL_FOR = 10;
    private static final int GLOW_FOR = 20;
    private static final int FADE_SPEED = 10;
    private final float scale;

    private boolean playedRinging;
    private boolean playedExplosion;
    private boolean playedRumble;

    private final boolean pink;

    protected MushroomCloudParticle(ClientLevel level, double x, double y, double z, float scale, boolean pink) {
        super(level, x, y, z);
        this.gravity = 0.0F;
        this.lifetime = (int) Math.ceil(133.33F * scale);
        this.scale = scale + 0.2F;
        this.setSize(3.0F, 3.0F);
        this.pink = pink;
    }

    public boolean shouldCull() {
        return false;
    }

    public void tick() {
        ((ClientProxy) AlexsCaves.PROXY).renderNukeSkyDarkFor = 70;
        ((ClientProxy) AlexsCaves.PROXY).muteNonNukeSoundsFor = 50;
        boolean large = this.scale > 2.0F;
        if(age > BALL_FOR / 2 + 5){
            if(!playedExplosion){
                playedExplosion = true;
                playSound(large ? ACSoundRegistry.LARGE_NUCLEAR_EXPLOSION.get() : ACSoundRegistry.NUCLEAR_EXPLOSION.get(), lifetime - 20, lifetime, 0.2F, false);
            }
        }
        if (age < BALL_FOR) {
            if(!playedRinging && AlexsCaves.CLIENT_CONFIG.nuclearBombFlash.get()){
                playedRinging = true;
                playSound(ACSoundRegistry.NUCLEAR_EXPLOSION_RINGING.get(), 100, 50, 0.05F, true);
            }
            ((ClientProxy) AlexsCaves.PROXY).renderNukeFlashFor = 16;
        } else if (age < lifetime - FADE_SPEED) {
            float life = (float) (Math.log(1 + (age - BALL_FOR) / (float) (lifetime - BALL_FOR))) * 2F;
            float explosionSpread = (12 * life + 4F) * scale;
            for (int i = 0; i < (1 + random.nextInt(2)) * scale; i++) {
                Vec3 from = new Vec3(level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F).scale(scale * 1.4F).add(this.x, this.y, this.z);
                Vec3 away = new Vec3(level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F).scale(2.34F);
                this.level.addParticle(ACParticleRegistry.MUSHROOM_CLOUD_SMOKE.get(), from.x, from.y, from.z, away.x, away.y, away.z);
            }
            for (int j = 0; j < scale * scale; j++) {
                Vec3 explosionBase = new Vec3((level.getRandom().nextFloat() - 0.5F) * explosionSpread, (-0.6F + level.getRandom().nextFloat() * 0.5F) * explosionSpread * 0.1F, (level.getRandom().nextFloat() - 0.5F) * explosionSpread).add(this.x, this.y, this.z);
                this.level.addParticle(ACParticleRegistry.MUSHROOM_CLOUD_EXPLOSION.get(), explosionBase.x, explosionBase.y, explosionBase.z, 0, 0, 0);
            }
            if(age > BALL_FOR){
                if(!playedRumble){
                    playedRumble = true;
                    playSound(ACSoundRegistry.NUCLEAR_EXPLOSION_RUMBLE.get(), lifetime + 100, lifetime, 0.1F, true);
                }
            }
        }
        super.tick();
    }

    private void playSound(SoundEvent soundEvent, int duration, int fadesAt, float fadeInBy, boolean looping){
        Minecraft.getInstance().getSoundManager().queueTickingSound(new NuclearExplosionSound(soundEvent, this.x, this.y, this.z, duration, fadesAt, fadeInBy, looping));
    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        float f = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cameraPos.x());
        float f1 = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cameraPos.y());
        float f2 = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cameraPos.z());
        PoseStack posestack = new PoseStack();
        posestack.translate(f, f1 - 0.5F, f2);
        // whole cloud scaled up 5x (original model geometry, just bigger overall).
        posestack.scale(-scale * 5.0F, -scale * 5.0F, scale * 5.0F);
        float life = (float) (Math.log(1 + (age - BALL_FOR + partialTick) / (lifetime - BALL_FOR))) * 2F;
        float glowLife = life < 1F ? 1F - life : 0;
        int left = lifetime - age;
        float alpha = left <= FADE_SPEED ? left / (float) FADE_SPEED : 1.0F;
        int light = getLightCoords(partialTick);
        final float animLife = ACMath.smin(life, 1.0F, 0.5F);
        // pose the shared static MODEL inside each deferred draw (see ACEntityRenderHelper.submit) so concurrent
        // mushroom clouds don't all render the last one's animation state.
        Runnable pose = () -> {
            MODEL.hideFireball(this.age >= BALL_FOR);
            MODEL.animateParticle(this.age, animLife, partialTick);
        };
        ACEntityRenderHelper.submit(collector, posestack, RenderTypes.entityTranslucent(pink ? TEXTURE_PINK : TEXTURE), MODEL, light, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F), pose);
        ACEntityRenderHelper.submit(collector, posestack, ACRenderTypes.getEyesAlphaEnabled(pink ? TEXTURE_PINK : TEXTURE), MODEL, 240, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F), pose);
        ACEntityRenderHelper.submit(collector, posestack, ACRenderTypes.getEyesAlphaEnabled(pink ? TEXTURE_PINK_GLOW : TEXTURE_GLOW), MODEL, 240, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(glowLife * alpha, 1.0F, 1.0F, 1.0F), pose);
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            if (xSpeed == 0.0) {
                xSpeed = 1.0F;
            }
            return new MushroomCloudParticle(worldIn, x, y, z, (float) Math.max(0.5F, xSpeed), ySpeed >= 1.0F);
        }
    }
}
