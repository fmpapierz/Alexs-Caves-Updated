package com.github.alexmodguy.alexscaves.server.entity.item;

import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.util.TephraExplosion;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class TephraEntity extends Projectile {

    private static final EntityDataAccessor<Float> MAX_SCALE = SynchedEntityData.defineId(TephraEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(TephraEntity.class, EntityDataSerializers.FLOAT);

    @javax.annotation.Nullable
    private UUID arcTowardsUUID;
    private int lSteps;
    private double lx;
    private double ly;
    private double lz;
    private double lyr;
    private double lxr;
    private double lxd;
    private double lyd;
    private double lzd;
    private float prevScale;
    private boolean playedSpawnSound = false;

    private int dieIn = -1;

    private int clipFor = 5;

    public TephraEntity(EntityType entityType, Level level) {
        super(entityType, level);
    }

    public TephraEntity(Level level, LivingEntity shooter) {
        this(ACEntityRegistry.TEPHRA.get(), level);
        float f = shooter instanceof Player ? 0.3F : 0.1F;
        this.setPos(shooter.getX(), shooter.getEyeY() - f, shooter.getZ());
        this.setOwner(shooter);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MAX_SCALE, 1.0F);
        builder.define(SCALE, 0.1F);
    }

    public void tick() {
        super.tick();
        prevScale = this.getScale();
        if(!playedSpawnSound){
            playedSpawnSound = true;
            this.playSound(ACSoundRegistry.TEPHRA_WHISTLE.get(), 8.0F, Mth.clamp(2.0F - this.getMaxScale() * 0.5F, 0.5F, 2.0F));
        }
        if (!level().isClientSide()) {
            Entity arcTowards = getArcingTowards();
            if (arcTowards != null && tickCount > 3 && dieIn == -1 && this.distanceTo(arcTowards) > 1.5F && tickCount < 20) {
                Vec3 arcVec = arcTowards.position().add(0, 0.3 * arcTowards.getBbHeight(), 0).subtract(this.position()).normalize();
                this.setDeltaMovement(this.getDeltaMovement().add(arcVec.scale(0.1F)));
            }
            this.setScale(Mth.approach(this.getScale(), this.getMaxScale(), 0.1F));
        } else {
            for (int j = 0; j < 1 + random.nextInt(2); ++j) {
                Vec3 delta = new Vec3(random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F).scale(0.025F);
                this.level().addAlwaysVisibleParticle(ACParticleRegistry.TEPHRA.get(), true, this.getRandomX(this.getScale()) + this.getDeltaMovement().x, this.getRandomY() + this.getDeltaMovement().y, this.getRandomZ(this.getScale()) + this.getDeltaMovement().z, delta.x, delta.y, delta.z);
            }
        }
        Vec3 vec3 = this.getDeltaMovement();
        double d0 = this.getX() + vec3.x;
        double d1 = this.getY() + vec3.y;
        double d2 = this.getZ() + vec3.z;
        this.updateRotation();
        if (this.level().getBlockStates(this.getBoundingBox()).noneMatch(BlockBehaviour.BlockStateBase::isAir) && !this.isInWater()) {
            this.discard();
        } else {
            this.setDeltaMovement(vec3.scale((double) 0.9F));
            if (!this.isNoGravity()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, (double) -0.1F, 0.0D));
            }
            if (this.level().isClientSide()) {
                if (this.lSteps > 0) {
                    double d5 = this.getX() + (this.lx - this.getX()) / (double) this.lSteps;
                    double d6 = this.getY() + (this.ly - this.getY()) / (double) this.lSteps;
                    double d7 = this.getZ() + (this.lz - this.getZ()) / (double) this.lSteps;
                    this.setYRot(Mth.wrapDegrees((float) this.lyr));
                    this.setXRot(this.getXRot() + (float) (this.lxr - (double) this.getXRot()) / (float) this.lSteps);
                    --this.lSteps;
                    this.setPos(d5, d6, d7);
                } else {
                    this.reapplyPosition();
                }
            } else {
                this.setPos(d0, d1, d2);
            }
        }

        HitResult hitresult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitresult.getType() != HitResult.Type.MISS) {
            this.onHit(hitresult);
        }
        if (dieIn > 0) {
            dieIn--;
            if (dieIn == 0) {
                this.discard();
            }
        }
        if(clipFor > 0){
            clipFor--;
            this.noPhysics = true;
        }else{
            this.noPhysics = false;
        }
    }

    public void lerpTo(double x, double y, double z, float yr, float xr, int steps, boolean b) {
        this.lx = x;
        this.ly = y;
        this.lz = z;
        this.lyr = yr;
        this.lxr = xr;
        this.lSteps = steps;
        this.setDeltaMovement(this.lxd, this.lyd, this.lzd);
    }

    @Override
    public void lerpMotion(Vec3 movement) {
        this.lxd = movement.x;
        this.lyd = movement.y;
        this.lzd = movement.z;
        this.setDeltaMovement(this.lxd, this.lyd, this.lzd);
    }


    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!this.level().isClientSide() && !ownedBy(hitResult.getEntity()) && !this.noPhysics) {
            explode();
        }
    }

    private void explode() {
        boolean canGrief = level() instanceof ServerLevel serverLevel && com.github.alexmodguy.alexscaves.platform.Services.EVENT_HOOKS.canEntityGrief(serverLevel, this);
        Explosion.BlockInteraction blockinteraction = canGrief ? (((ServerLevel) level()).getGameRules().get(GameRules.MOB_EXPLOSION_DROP_DECAY) ? Explosion.BlockInteraction.DESTROY_WITH_DECAY : Explosion.BlockInteraction.DESTROY) : Explosion.BlockInteraction.KEEP;
        TephraExplosion explosion = new TephraExplosion(level(), this, this.getX(), this.getY(0.5), this.getZ(), 1.0F + getMaxScale(), blockinteraction);
        explosion.explode();
        explosion.finalizeExplosion(true);
        this.discard();
    }

    public float getMaxScale() {
        return this.entityData.get(MAX_SCALE);
    }

    public void setMaxScale(float scale) {
        this.entityData.set(MAX_SCALE, scale);
    }

    public float getScale() {
        return this.entityData.get(SCALE);
    }

    public void setScale(float scale) {
        this.entityData.set(SCALE, scale);
    }

    public float getLerpedScale(float partialTicks) {
        return prevScale + (getScale() - prevScale) * partialTicks;
    }

    protected void onHitBlock(BlockHitResult hitResult) {
        super.onHitBlock(hitResult);
        if (!this.level().isClientSide() && !this.noPhysics) {
            explode();
        }
    }

    public Entity getArcingTowards() {
        UUID id = this.arcTowardsUUID;
        return id == null || !(level() instanceof ServerLevel serverLevel) ? null : serverLevel.getEntity(id);
    }

    protected void readAdditionalSaveData(ValueInput input) {
        this.setScale(input.getFloatOr("Scale", 0.1F));
        this.setMaxScale(input.getFloatOr("MaxScale", 1.0F));

    }

    protected void addAdditionalSaveData(ValueOutput output) {
        output.putFloat("Scale", this.getScale());
        output.putFloat("MaxScale", this.getMaxScale());
    }

    public void setArcingTowards(@javax.annotation.Nullable UUID arcingTowards) {
        this.arcTowardsUUID = arcingTowards;
    }
}

