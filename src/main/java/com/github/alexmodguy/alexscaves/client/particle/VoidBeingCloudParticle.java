package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.server.entity.util.UnderzealotSacrifice;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class VoidBeingCloudParticle extends Particle {

    private final int textureSize;
    private static int currentlyUsedTextures = 0;
    private final DynamicTexture dynamicTexture;
    private boolean requiresUpload = true;
    private float size;
    private int id = 0;
    private int targetId;
    private int totalTendrils;

    private int idleSoundTime = 30;

    private boolean spawnedExtras = false;

    public VoidBeingCloudParticle(ClientLevel world, double x, double y, double z, int size, int target, int totalTendrils) {
        super(world, x, y, z);
        this.gravity = 0.0F;
        this.x = x;
        this.y = y;
        this.z = z;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.lifetime = 300;
        this.size = size + 1;
        this.setSize(this.size, this.size);
        textureSize = 32 + (int) size * 32;
        dynamicTexture = new DynamicTexture("alexscavesvoid_particle/void_cloud_" + currentlyUsedTextures, textureSize, textureSize, true);
        id = currentlyUsedTextures;
        // 26.2: TextureManager.register now takes an Identifier (not a String) and returns void.
        Identifier resourcelocation = Identifier.fromNamespaceAndPath(com.github.alexmodguy.alexscaves.AlexsCaves.MODID, "void_particle/void_cloud_" + id);
        Minecraft.getInstance().getTextureManager().register(resourcelocation, dynamicTexture);
        currentlyUsedTextures++;
        // TODO(26.2-render): renderType used the removed ACRenderTypes.getVoidBeingCloud + MultiBufferSource path.
        this.targetId = target;
        this.totalTendrils = totalTendrils;
    }

    public void tick() {
        if (this.age <= 0 && !spawnedExtras) {
            onSpawn();
            spawnedExtras = true;
        }
        super.tick();
        this.xd *= 0.97D;
        this.yd *= 0.97D;
        this.zd *= 0.97D;
        updateTexture();
        if(idleSoundTime-- <= 0){
            idleSoundTime = 80 + random.nextInt(60);
            this.level.playLocalSound(this.x, this.y, this.z, ACSoundRegistry.DARK_CLOUD_IDLE.get(), SoundSource.BLOCKS, 2.0F, 1.0F, false);
        }
        this.level.addParticle(ParticleTypes.SMOKE, this.x, this.y, this.z, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F);
        Entity entity = level.getEntity(this.targetId);
        if(entity == null || !(entity instanceof UnderzealotSacrifice)){
            this.level.playLocalSound(this.x, this.y, this.z, ACSoundRegistry.DARK_CLOUD_DISAPPEAR.get(), SoundSource.BLOCKS, 2.0F, 1.0F, false);
            this.remove();
        }
        if(age == this.lifetime - 10){
            this.level.playLocalSound(this.x, this.y, this.z, ACSoundRegistry.DARK_CLOUD_DISAPPEAR.get(), SoundSource.BLOCKS, 2.0F, 1.0F, false);
        }
    }

    private void onSpawn() {
        int circleOffset = random.nextInt(360);
        int eyes = 3 + random.nextInt(2);
        this.level.playLocalSound(this.x, this.y, this.z, ACSoundRegistry.DARK_CLOUD_APPEAR.get(), SoundSource.BLOCKS, 2.0F, 1.0F, false);
        for (int j = 0; j < eyes; j++) {
            Vec3 vec3 = new Vec3((0.5F + random.nextFloat() * 0.7F) * size * 1.1F, 0, 0).yRot((float) (circleOffset + (j / (float) eyes * 180) * (Math.PI / 180F)));
            this.level.addParticle(ACParticleRegistry.VOID_BEING_EYE.get(), this.x, this.y, this.z, vec3.x, vec3.z, 0);

        }
        for (int j = 0; j < totalTendrils; j++) {
            int timeBy = 200 / totalTendrils * (j + 1);
            this.level.addParticle(ACParticleRegistry.VOID_BEING_TENDRIL.get(), this.x, this.y, this.z, this.targetId, timeBy, 0);
        }
    }

    private void updateTexture() {
        int center = textureSize / 2;
        int black = 0;
        double alphaFadeOut = age > lifetime - 10 ? (lifetime - age) / 10F : 1F;
        double radiusSq = center * center * getAlphaFromAge(age, lifetime);
        for (int i = 0; i < textureSize; ++i) {
            for (int j = 0; j < textureSize; ++j) {
                double d0 = center - i;
                double d1 = center - j;
                double f1 = (ACMath.sampleNoise3D(i, age, j, 15) + 1F) / 2F;
                double d2 = (d0 * d0 + d1 * d1);
                double alpha = (1F - d2 / (radiusSq - f1 * f1 * radiusSq)) * alphaFadeOut;
                if (alpha < 0) {
                    this.dynamicTexture.getPixels().setPixel(j, i, 0);
                } else {
                    this.dynamicTexture.getPixels().setPixel(j, i, ARGB.color((int) Math.min(alpha * 255, 255), black, black, black));
                }
            }
        }
        this.dynamicTexture.upload();
    }

    public static float getAlphaFromAge(int age, int lifetime) {
        float alphaFadeIn = Math.min(20, age) / 20F;
        float alphaFadeOut = age > lifetime - 10 ? (lifetime - age) / 10F : 1F;
        return alphaFadeIn * alphaFadeOut;
    }

    public void remove() {
        this.removed = true;
        currentlyUsedTextures--;
    }

    // TODO(26.2-render): camera-facing quad textured by the DynamicTexture used MultiBufferSource +
    // the removed ACRenderTypes.getVoidBeingCloud render type and the removed
    // Particle.render(VertexConsumer, Camera, float) hook (plus roll/rCol/alpha fields). The dynamic
    // texture is still generated each tick (updateTexture); re-implement the quad draw + custom
    // RenderType against the new ParticleGroup/ParticleGroupRenderState API.

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.NO_RENDER;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new VoidBeingCloudParticle(worldIn, x, y, z, (int) xSpeed, (int) ySpeed, (int) zSpeed);
        }
    }
}
