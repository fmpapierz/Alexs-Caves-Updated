package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.entity.util.*;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements HeadRotationEntityAccessor, WatcherPossessionAccessor, DarknessIncarnateUserAccessor, EntityDropChanceAccessor, FrostmintFreezableAccessor, com.github.alexmodguy.alexscaves.citadel.server.entity.ICitadelDataEntity {

    @Shadow
    public abstract float getYHeadRot();

    @Shadow
    public float yHeadRotO;

    @Shadow
    public abstract boolean hasEffect(Holder<MobEffect> p_21024_);

    @Shadow
    @Final
    public WalkAnimationState walkAnimation;
    @Shadow public float yHeadRot;

    @Shadow public abstract boolean addEffect(MobEffectInstance p_21165_);

    @Shadow public abstract boolean canFreeze();

    private float prevHeadYaw;
    private float prevHeadYaw0;
    private float prevHeadPitch;
    private float prevHeadPitch0;

    private boolean watcherPossessionFlag;
    private boolean slowFallingFlag;
    private boolean frostmintFreezingFlag;

    public LivingEntityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    // Magnetic data is now handled via NeoForge Attachment API in EntityMixin
    // No longer need to define synched data here

    // Vendored Citadel per-entity data slot (ICitadelDataEntity) — persisted + synced via ACCitadelTagMessage.
    @Unique
    private net.minecraft.nbt.CompoundTag alexscaves$citadelEntityData = new net.minecraft.nbt.CompoundTag();

    @Override
    public net.minecraft.nbt.CompoundTag ac_getCitadelEntityData() {
        return this.alexscaves$citadelEntityData;
    }

    @Override
    public void ac_setCitadelEntityData(net.minecraft.nbt.CompoundTag nbt) {
        this.alexscaves$citadelEntityData = nbt;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void ac_saveCitadelData(net.minecraft.world.level.storage.ValueOutput output, CallbackInfo ci) {
        if (!this.alexscaves$citadelEntityData.isEmpty()) {
            output.store("AlexsCavesCitadelData", net.minecraft.nbt.CompoundTag.CODEC, this.alexscaves$citadelEntityData);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void ac_readCitadelData(net.minecraft.world.level.storage.ValueInput input, CallbackInfo ci) {
        this.alexscaves$citadelEntityData = input.read("AlexsCavesCitadelData", net.minecraft.nbt.CompoundTag.CODEC).orElseGet(net.minecraft.nbt.CompoundTag::new);
    }

    /**
     * 26.2 multipart-mob crash fix (living variant). {@code LivingEntity.recreateFromPacket} overrides
     * {@code Entity}'s and does NOT call super, so the {@code Entity}-level part-ID assignment never fires for
     * mobs — AC's living multipart entities (Sauropod, Corrodent, Hullbreaker, Magnetron, GossamerWorm,
     * Tremorzilla) left their {@link net.neoforged.neoforge.entity.PartEntity} sub-entities with id 0. In 26.2
     * {@code Entity.getId()} throws when id==0, so attacking OR right-clicking a body part crashed
     * ({@code MultiPlayerGameMode.attack}/{@code interact} both call {@code part.getId()}). Mirror vanilla
     * {@code EnderDragon}: assign each part {@code parent.getId()+i+1} once the mob is recreated from its packet.
     */
    @Inject(method = "recreateFromPacket", at = @At("TAIL"))
    private void ac_assignPartIds(net.minecraft.network.protocol.game.ClientboundAddEntityPacket packet, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof com.github.alexmodguy.alexscaves.citadel.entity.IMultipartEntity multipart && multipart.isMultipartEntity()) {
            com.github.alexmodguy.alexscaves.citadel.entity.PartEntity<?>[] parts = multipart.getMultiParts();
            if (parts != null) {
                for (int i = 0; i < parts.length; i++) {
                    parts[i].setId(i + packet.getId() + 1);
                }
            }
        }
    }

    @Inject(
            method = {"Lnet/minecraft/world/entity/LivingEntity;calculateEntityAnimation(Z)V"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    public void ac_calculateEntityAnimation(boolean b, CallbackInfo ci) {
        if (MagnetUtil.isPulledByMagnets(this) && ((MagneticEntityAccessor) this).getMagneticAttachmentFace() != Direction.DOWN) {
            ci.cancel();
            float f1 = (float) Mth.length(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
            float f2 = Math.min(f1 * 6, 1.0F);
            this.walkAnimation.update(f2, 0.4F, ((LivingEntity) (Object) this).isBaby() ? 3.0F : 1.0F);
        }
    }

    @Inject(
            method = {"Lnet/minecraft/world/entity/LivingEntity;tick()V"},
            remap = true,
            at = @At(value = "TAIL")
    )
    public void ac_livingTick(CallbackInfo ci) {
        if(hasSlowFallingFlag()){
            setSlowFallingFlag(false);
            addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false, false));
        }
        if(frostmintFreezingFlag){
            if(this.getTicksFrozen() > 0 && this.canFreeze()){
                if(!level().isClientSide() && this.getTicksFrozen() > this.getTicksRequiredToFreeze() && level() instanceof ServerLevel serverLevel){
                    serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, this.getRandomX(1.0F), this.getRandomY(), this.getRandomZ(1.0F), 0, 0, 0, 0, 1D);
                }
            }else{
                frostmintFreezingFlag = false;
            }
        }
    }

    @Inject(
            method = {"Lnet/minecraft/world/entity/LivingEntity;increaseAirSupply(I)I"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    protected void ac_increaseAirSupply(int air, CallbackInfoReturnable<Integer> cir) {
        if (this.hasEffect(ACEffectRegistry.BUBBLED)) {
            cir.setReturnValue(air);
        }
    }

    @Inject(
            method = "setLastHurtByMob",
            remap = true,
            cancellable = true,
            at =
            @At("TAIL")
    )
    private void ac_onSetLastHurtByMob(@Nullable net.minecraft.world.entity.LivingEntity attacker,
                                       CallbackInfo ci) {
        if (attacker instanceof net.minecraft.world.entity.raid.Raider atk) {
            var self = (net.minecraft.world.entity.LivingEntity) (Object) this;
            if (self instanceof net.minecraft.world.entity.raid.Raider || self instanceof net.minecraft.world.entity.monster.illager.AbstractIllager) {
                if (isPossessed(atk)) {
                    if (self instanceof net.minecraft.world.entity.Mob mob) {
                        mob.setTarget(atk);
                    }
                }
            }
        }
    }

    public void setMagnetHeadRotation() {
        prevHeadYaw = this.getYHeadRot();
        prevHeadYaw0 = this.yHeadRotO;
        prevHeadPitch = this.getXRot();
        prevHeadPitch0 = this.xRotO;
        MagnetUtil.rotateHead((LivingEntity) (Entity) this);
    }


    public void resetMagnetHeadRotation() {
        this.yHeadRot = prevHeadYaw;
        this.yHeadRotO = prevHeadYaw0;
        setXRot(prevHeadPitch);
        this.xRotO = prevHeadPitch0;
    }

    public void setPossessedByWatcher(boolean possessedByWatcher){
        this.watcherPossessionFlag = possessedByWatcher;
    }

    public boolean isPossessedByWatcher(){
        return watcherPossessionFlag;
    }

    public void setSlowFallingFlag(boolean slowFallingFlag){
        this.slowFallingFlag = slowFallingFlag;
    }

    public boolean hasSlowFallingFlag(){
        return slowFallingFlag;
    }


    public void setFrostmintFreezing(boolean frostmintFreezingFlag){
        this.frostmintFreezingFlag = frostmintFreezingFlag;
    }
    public boolean isFreezingFromFrostmint(){
        return frostmintFreezingFlag;
    }

    @Unique
    private static boolean isPossessed(Entity e) {
        return e.getPersistentData().getBooleanOr("TotemPossessed", false);
    }
}
