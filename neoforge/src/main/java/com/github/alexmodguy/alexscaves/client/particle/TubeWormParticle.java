package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.TubeWormModel;
import com.github.alexmodguy.alexscaves.server.block.TubeWormBlock;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TubeWormParticle extends Particle {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/tube_worm.png");
    private static final TubeWormModel MODEL = new TubeWormModel();
    private BlockPos blockPos;
    private int checkScareCooldown;
    private float tuckAmount;
    private float prevTuckAmount;

    private float yRot;
    private float animationOffset;
    private boolean scared;

    protected TubeWormParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        this.gravity = 0.0F;
        this.lifetime = 90 + random.nextInt(50);
        this.setSize(0.6F, 1.5F);
        this.blockPos = BlockPos.containing(x, y, z);
        this.animationOffset = ACMath.sampleNoise3D((int) x, (int) y, (int) z, 6);
        this.checkScareCooldown = 5 + random.nextInt(10);
        this.prevTuckAmount = this.tuckAmount = 1;
        this.yRot = Direction.from2DDataValue(2 + random.nextInt(3)).toYRot();
    }

    public boolean shouldCull() {
        return false;
    }

    public void tick() {
        super.tick();
        prevTuckAmount = tuckAmount;
        if (checkScareCooldown-- <= 0) {
            this.checkScareCooldown = 10 + random.nextInt(10);
            Vec3 vec3 = Vec3.atCenterOf(blockPos);
            AABB scareBox = new AABB(vec3.add(-5, -1.5, -5), vec3.add(5, 3, 5));
            this.scared = !this.level.getEntitiesOfClass(LivingEntity.class, scareBox).isEmpty();
        }
        float targetTuckAmount;
        BlockState state = level.getBlockState(blockPos);
        if (scared || this.age >= this.lifetime - 10 || !state.getFluidState().is(FluidTags.WATER) || !level.getFluidState(blockPos.above()).is(FluidTags.WATER)) {
            targetTuckAmount = 1.0F;
        } else {
            targetTuckAmount = 0F;
        }
        if (tuckAmount < targetTuckAmount) {
            tuckAmount = Math.min(targetTuckAmount, tuckAmount + 0.1F);
        }
        if (tuckAmount > targetTuckAmount) {
            tuckAmount = Math.max(targetTuckAmount, tuckAmount - 0.1F);
        }
        if (!TubeWormBlock.canSupportWormAt(level, state, blockPos)) {
            this.remove();
        }
    }


    public void remove() {
        super.remove();
        ((ClientProxy) AlexsCaves.PROXY).removeParticleAt(this.blockPos);
    }

    // TODO(26.2-render): CUSTOM GEOMETRY — cannot be a SingleQuadParticle. The original drew a
    // full 3D box model (TubeWormModel: a 6x18x6 multi-box tube) via PoseStack + MODEL.renderToBuffer
    // into RenderType.entityCutoutNoCull, animated each frame (animateParticle: tuck/bob/walk/flap).
    // 26.2 removed Particle.render(VertexConsumer, Camera, float); quad particles now feed a
    // QuadParticleRenderState via SingleQuadParticle.extract(...), which only supports a single
    // camera-facing textured quad — it cannot express this animated 3D model. Re-enabling the visual
    // needs a bespoke particle render path (e.g. a dedicated ParticleRenderType / render-state that
    // runs an EntityModel draw, or migrating the worm to a real entity/block-entity renderer).
    // Until then this is a deferred NO_RENDER stub; the tuck/scare animation + lifecycle logic in
    // tick() is preserved so the port is drop-in once the draw is reinstated.

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.NO_RENDER;
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new TubeWormParticle(worldIn, x, y, z);
        }
    }
}
