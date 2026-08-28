package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.platform.Services;
import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.VallumraptorEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.DarknessIncarnateUserAccessor;
import com.github.alexmodguy.alexscaves.server.entity.util.FrostmintFreezableAccessor;
import com.github.alexmodguy.alexscaves.server.entity.util.HeadRotationEntityAccessor;
import com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil;
import com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityAccessor;
import com.github.alexmodguy.alexscaves.server.entity.util.WatcherPossessionAccessor;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.DivingArmorItem;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * Shared {@code LivingEntity} patches, in {@code :common} so both loaders get them. This used to be a
 * {@code :neoforge}-only mixin, which left Fabric with none of it: nothing implemented the four ducks
 * ({@link HeadRotationEntityAccessor}, {@link WatcherPossessionAccessor}, {@link DarknessIncarnateUserAccessor},
 * {@link FrostmintFreezableAccessor}), so every {@code instanceof} guard against them was simply false on Fabric
 * and watcher possession, darkness-incarnate slow fall and frostmint freezing silently did nothing there.
 *
 * <p>The tick TAIL below also carries what NeoForge's {@code CommonEvents.livingTick} (an
 * {@code EntityTickEvent.Post} handler) used to do — diving-helmet water breathing, BUBBLED / DARKNESS_INCARNATE
 * expiry, hiding-vallumraptor target clearing — and {@code ac_livingHeal} carries {@code livingHeal}
 * (irradiated entities cannot heal). Those event handlers were deleted from {@code CommonEvents}; this mixin is
 * registered in BOTH loader configs, so adding them back there would run them twice on NeoForge.
 *
 * <p>Every injection is {@code require = 1} on purpose: the {@code :neoforge} config that also loads this class
 * sets {@code injectors.defaultRequire 0}, so without it a moved anchor would fail silently there.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements HeadRotationEntityAccessor, WatcherPossessionAccessor, DarknessIncarnateUserAccessor, FrostmintFreezableAccessor {

    @Shadow
    public abstract float getYHeadRot();

    @Shadow
    public float yHeadRotO;

    @Shadow
    public abstract boolean hasEffect(Holder<MobEffect> effect);

    @Shadow
    @Final
    public WalkAnimationState walkAnimation;

    @Shadow
    public float yHeadRot;

    @Shadow
    public abstract boolean addEffect(MobEffectInstance effectInstance);

    @Shadow
    public abstract boolean canFreeze();

    @Unique
    private float prevHeadYaw;
    @Unique
    private float prevHeadYaw0;
    @Unique
    private float prevHeadPitch;
    @Unique
    private float prevHeadPitch0;

    @Unique
    private boolean watcherPossessionFlag;
    @Unique
    private boolean slowFallingFlag;
    @Unique
    private boolean frostmintFreezingFlag;

    public LivingEntityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(
            method = "calculateEntityAnimation(Z)V",
            cancellable = true,
            at = @At(value = "HEAD"),
            require = 1
    )
    private void ac_calculateEntityAnimation(boolean useY, CallbackInfo ci) {
        if (MagnetUtil.isPulledByMagnets(this) && ((MagneticEntityAccessor) this).getMagneticAttachmentFace() != Direction.DOWN) {
            ci.cancel();
            float f1 = (float) Mth.length(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
            float f2 = Math.min(f1 * 6, 1.0F);
            this.walkAnimation.update(f2, 0.4F, ((LivingEntity) (Object) this).isBaby() ? 3.0F : 1.0F);
        }
    }

    @Inject(
            method = "tick()V",
            at = @At(value = "TAIL"),
            require = 1
    )
    private void ac_livingTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (hasSlowFallingFlag()) {
            setSlowFallingFlag(false);
            addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false, false));
        }
        if (frostmintFreezingFlag) {
            if (this.getTicksFrozen() > 0 && this.canFreeze()) {
                if (!level().isClientSide() && this.getTicksFrozen() > this.getTicksRequiredToFreeze() && level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, this.getRandomX(1.0F), this.getRandomY(), this.getRandomZ(1.0F), 0, 0, 0, 0, 1D);
                }
            } else {
                frostmintFreezingFlag = false;
            }
        }
        if (self.hasEffect(ACEffectRegistry.BUBBLED) && self.isInLiquid()) {
            self.removeEffect(ACEffectRegistry.BUBBLED);
        }
        if (self.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE) && this.tickCount % 5 == 0 && DarknessIncarnateEffect.isInLight(self, 11)) {
            self.removeEffect(ACEffectRegistry.DARKNESS_INCARNATE);
        }
        if (self.getItemBySlot(EquipmentSlot.HEAD).is(ACItemRegistry.DIVING_HELMET.get()) && (!self.isEyeInFluid(FluidTags.WATER) || self.getVehicle() instanceof SubmarineEntity)) {
            self.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 810, 0, false, false, true));
        }
        if (!level().isClientSide() && self instanceof Mob mob && mob.getTarget() instanceof VallumraptorEntity vallumraptor && vallumraptor.getHideFor() > 0) {
            mob.setTarget(null);
            // Brain-driven mobs (warden, zoglin, piglins, breeze, ...) resolve getTarget() from ATTACK_TARGET, so
            // setTarget alone writes a field nothing reads; erasing the memory is what actually drops the raptor.
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    /**
     * Diving-leggings swim boost. 1.20.1 hung a {@code +0.5} modifier on Forge's {@code SWIM_SPEED} attribute
     * (base 1.0, so a 1.5x on the water movement speed); 26.2 vanilla has no such attribute and NeoForge's own
     * one does not exist on Fabric, so the multiplier is applied here — on the speed {@code travelInWater} feeds
     * to {@code moveRelative} — and both loaders behave identically. NeoForge's patched {@code travelInWater}
     * additionally multiplies by its own {@code SWIM_SPEED}, which stays at its 1.0 default because AC no longer
     * registers a modifier for it, so there is no double-count there.
     */
    @ModifyArg(
            method = "travelInWater(Lnet/minecraft/world/phys/Vec3;DZD)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"),
            index = 0,
            require = 1
    )
    private float ac_divingSwimSpeed(float speed) {
        return speed * DivingArmorItem.getSwimSpeedMultiplier((LivingEntity) (Object) this);
    }

    @Inject(
            method = "heal(F)V",
            cancellable = true,
            at = @At(value = "HEAD"),
            require = 1
    )
    private void ac_livingHeal(float healAmount, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.hasEffect(ACEffectRegistry.IRRADIATED) && !self.getType().builtInRegistryHolder().is(ACTagRegistry.RESISTS_RADIATION)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "increaseAirSupply(I)I",
            cancellable = true,
            at = @At(value = "HEAD"),
            require = 1
    )
    private void ac_increaseAirSupply(int air, CallbackInfoReturnable<Integer> cir) {
        if (this.hasEffect(ACEffectRegistry.BUBBLED)) {
            cir.setReturnValue(air);
        }
    }

    /**
     * Possessed-illager allegiance recovery. In 26.2 {@code Entity.isAlliedTo(Entity)} is final and no illager
     * subclass overrides it, so the 1.20.1 {@code IllagerMixin} (an {@code isAlliedTo} inject on Pillager,
     * Vindicator, Evoker and Illusioner) has no anchor left. Instead, when an illager is hurt by a
     * totem-possessed raider, retarget it here — {@code setLastHurtByMob} is exactly where vanilla's
     * ally-forgiveness would otherwise let the hit go unanswered. {@link AbstractIllager} covers the same four
     * illager types the 1.20.1 mixin listed.
     */
    @Inject(
            method = "setLastHurtByMob(Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At("TAIL"),
            require = 1
    )
    private void ac_onSetLastHurtByMob(@Nullable LivingEntity attacker, CallbackInfo ci) {
        if (attacker instanceof Raider raider && (Object) this instanceof AbstractIllager illager && ac_isPossessed(raider)) {
            illager.setTarget(raider);
        }
    }

    @Override
    public void setMagnetHeadRotation() {
        prevHeadYaw = this.getYHeadRot();
        prevHeadYaw0 = this.yHeadRotO;
        prevHeadPitch = this.getXRot();
        prevHeadPitch0 = this.xRotO;
        MagnetUtil.rotateHead((LivingEntity) (Entity) this);
    }

    @Override
    public void resetMagnetHeadRotation() {
        this.yHeadRot = prevHeadYaw;
        this.yHeadRotO = prevHeadYaw0;
        setXRot(prevHeadPitch);
        this.xRotO = prevHeadPitch0;
    }

    @Override
    public void setPossessedByWatcher(boolean possessedByWatcher) {
        this.watcherPossessionFlag = possessedByWatcher;
    }

    @Override
    public boolean isPossessedByWatcher() {
        return watcherPossessionFlag;
    }

    @Override
    public void setSlowFallingFlag(boolean slowFallingFlag) {
        this.slowFallingFlag = slowFallingFlag;
    }

    @Override
    public boolean hasSlowFallingFlag() {
        return slowFallingFlag;
    }

    @Override
    public void setFrostmintFreezing(boolean frostmintFreezingFlag) {
        this.frostmintFreezingFlag = frostmintFreezingFlag;
    }

    @Override
    public boolean isFreezingFromFrostmint() {
        return frostmintFreezingFlag;
    }

    @Unique
    private static boolean ac_isPossessed(Entity e) {
        // Services.ENTITY_DATA, not Entity#getPersistentData(): the latter is a NeoForge EXTENSION method with no
        // import line, so it compiles fine in :neoforge and vanishes in :common. This is the same abstraction
        // TotemOfPossessionItem#setPossessed writes through, so the two stay in step.
        return Services.ENTITY_DATA.getPersistentData(e).getBooleanOr("TotemPossessed", false);
    }
}
