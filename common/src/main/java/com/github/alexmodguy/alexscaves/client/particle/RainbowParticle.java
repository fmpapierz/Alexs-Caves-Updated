package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Optional;

public class RainbowParticle extends Particle implements ACCustomRenderParticle {
    public static final ParticleLimit PARTICLE_GROUP = new ParticleLimit(100);
    private static final Identifier RAINBOW_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/rainbow.png");
    private static final RenderType RAINBOW_RENDER_TYPE = ACRenderTypes.getRainbow(RAINBOW_TEXTURE);
    public int rainbowVecCount = 64;
    public int fadeSpeed = 15;
    public int fillSpeed = 40;
    public Vec3 origin;

    public Vec3 target;

    public double totalDistance;

    public double angle;

    protected Vec3[] bakedRainbowVecs;
    public float alphaProgression;
    private float prevAlphaProgression;

    // 26.2: Particle no longer exposes an 'alpha' field (render hook removed); keep our own.
    protected float alpha = 1.0F;
    private float prevAlpha;

    public RainbowParticle(ClientLevel world, double x, double y, double z, double xd, double yd, double zd) {
        super(world, x, y, z, 0, 0, 0);
        this.origin = new Vec3(x, y, z);
        this.target = new Vec3(xd, yd, zd);
        this.totalDistance = origin.distanceTo(target);
        rainbowVecCount = 64;
        bakedRainbowVecs = new Vec3[rainbowVecCount];
        rebakeRainbowVecs(totalDistance);
        this.lifetime = (int) (fillSpeed + this.totalDistance * 4);
        this.gravity = 0;
        this.setSize(3.0F, 3.0F);
    }

    protected void rebakeRainbowVecs(double totalDistance) {
        // Span the horizontal distance and lerp the height difference so the far end lands ON the target sundrop;
        // the old bake spanned the 3D distance flat at the origin's height and stopped one segment short of it.
        Vec3 delta = target.subtract(origin);
        double horizontalDistance = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        for (int i = 0; i < rainbowVecCount; i++) {
            float lifeAt = i / (float) (rainbowVecCount - 1);
            float ageJump = (float) Math.sin(lifeAt * Math.PI);
            bakedRainbowVecs[i] = new Vec3(horizontalDistance * lifeAt, delta.y * lifeAt + ageJump * Math.max(totalDistance, 1F), 0);
        }
        this.angle = Math.atan2(delta.x, delta.z);
    }

    public boolean shouldCull() {
        return false;
    }

    @Override
    public void ac_submitCustomGeometry(SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        PoseStack posestack = new PoseStack();
        posestack.translate(origin.x - cameraPos.x, origin.y - cameraPos.y, origin.z - cameraPos.z);
        float f = processAngle((float) angle, partialTick, posestack);
        posestack.mulPose(Axis.YP.rotation(f - Mth.HALF_PI));
        scaleRainbow(partialTick, posestack);
        int j = getLightCoords(partialTick);
        float width = getRainbowWidth();
        float alphaLerped = prevAlpha + (alpha - prevAlpha) * partialTick;
        float alphaProgressionLerped = prevAlphaProgression + (alphaProgression - prevAlphaProgression) * partialTick;
        collector.submitCustomGeometry(posestack, RAINBOW_RENDER_TYPE, (poseEntry, vertexconsumer) -> {
            Matrix4f matrix4f = poseEntry.pose();
            int vertIndex = 0;
            while (vertIndex < bakedRainbowVecs.length - 1) {
                float u1 = vertIndex / (float) bakedRainbowVecs.length;
                float u2 = u1 + 1 / (float) bakedRainbowVecs.length;
                Vec3 draw1 = bakedRainbowVecs[vertIndex];
                Vec3 draw2 = bakedRainbowVecs[vertIndex + 1];
                float alpha0 = calcAlphaForVertex(vertIndex, alphaProgressionLerped) * alphaLerped;
                float alpha1 = calcAlphaForVertex(vertIndex + 1, alphaProgressionLerped) * alphaLerped;
                vertexconsumer.addVertex(matrix4f, (float) draw1.x, (float) draw1.y, (float) draw1.z + width).setColor(1F, 1F, 1F, alpha0).setUv(u1, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(poseEntry, 0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw2.x, (float) draw2.y, (float) draw1.z + width).setColor(1F, 1F, 1F, alpha1).setUv(u2, 1F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(poseEntry, 0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw2.x, (float) draw2.y, (float) draw2.z - width).setColor(1F, 1F, 1F, alpha1).setUv(u2, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(poseEntry, 0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw1.x, (float) draw1.y, (float) draw2.z - width).setColor(1F, 1F, 1F, alpha0).setUv(u1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(j).setNormal(poseEntry, 0.0F, 1.0F, 0.0F);
                vertIndex++;
            }
        });
    }

    public void scaleRainbow(float partialTick, PoseStack posestack) {
    }

    protected float getRainbowWidth() {
        return 0.5F;
    }

    protected float processAngle(float angle, float partialTick, PoseStack posestack) {
        return angle;
    }

    private float calcAlphaForVertex(int vertIndex, float alphaIn) {
        return Mth.clamp(alphaIn - vertIndex, 0, 1F);
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.AC_CUSTOM;
    }

    public void tick() {
        super.tick();
        this.prevAlpha = alpha;
        this.prevAlphaProgression = alphaProgression;
        int left = lifetime - age;
        if (left <= fadeSpeed) {
            this.alpha = left / (float) fadeSpeed;
        } else {
            float ageClamp = Mth.clamp(age / ((float) lifetime - fillSpeed), 0, 1F);
            this.alphaProgression = ageClamp * rainbowVecCount;
        }

    }

    @Override
    public Optional<ParticleLimit> getParticleLimit() {
        return Optional.of(PARTICLE_GROUP);
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Factory() {
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new RainbowParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed);
        }
    }
}
