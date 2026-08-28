package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.entity.living.GingerbreadManEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.RaycatEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.VallumraptorEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.EntityDropChanceAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.DropChances;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(Mob.class)
public abstract class MobMixin extends LivingEntity implements EntityDropChanceAccessor {

    @Shadow public abstract DropChances getDropChances();

    @Shadow public abstract void setDropChance(EquipmentSlot p_21410_, float p_21411_);

    @Shadow private boolean canPickUpLoot;

    @Shadow protected abstract void dropCustomDeathLoot(ServerLevel serverLevel, DamageSource damageSource, boolean playerKill);

    @Shadow @Nullable private LivingEntity target;

    @Shadow @Final protected GoalSelector targetSelector;

    public MobMixin(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    /**
     * NeoForge's {@code CommonEvents.livingFindTarget} ({@code LivingChangeTargetEvent}) equivalent, shared by
     * both loaders: a hiding vallumraptor cannot be acquired as a target. The NeoForge handler cancelled the
     * event after forcing the target to null, so this clears the field the same way instead of leaving the
     * previous target in place.
     */
    @Inject(
            method = "setTarget(Lnet/minecraft/world/entity/LivingEntity;)V",
            cancellable = true,
            at = @At("HEAD"),
            require = 1
    )
    private void ac_setTarget(@Nullable LivingEntity newTarget, CallbackInfo ci) {
        if (newTarget instanceof VallumraptorEntity vallumraptor && vallumraptor.getHideFor() > 0) {
            this.target = null;
            ci.cancel();
        }
    }

    /**
     * NeoForge's {@code CommonEvents.onEntityJoinWorld} ({@code FinalizeSpawnEvent}) creeper and fox tweaks,
     * shared by both loaders. Creepers do not override {@code finalizeSpawn} at all, and {@code Fox} calls
     * {@code super.finalizeSpawn} as its LAST statement, so this TAIL runs at the end of both chains. The
     * drowned diving-gear half lives in {@link DrownedMixin}: {@code Drowned} calls super FIRST, so from here
     * its armor slots are still empty and the "spawned without armor" gate could never fail.
     */
    @Inject(
            method = "finalizeSpawn(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;",
            at = @At("TAIL"),
            require = 1
    )
    private void ac_finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData groupData, CallbackInfoReturnable<SpawnGroupData> cir) {
        try {
            if ((Object) this instanceof Creeper creeper) {
                this.targetSelector.addGoal(3, new AvoidEntityGoal<>(creeper, RaycatEntity.class, 10.0F, 1.0D, 1.2D));
            }
            if ((Object) this instanceof Fox fox) {
                this.targetSelector.addGoal(7, new NearestAttackableTargetGoal<>(fox, GingerbreadManEntity.class, 40, false, false, null));
            }
        } catch (Exception e) {
            AlexsCaves.LOGGER.warn("Tried to add unique behaviors to vanilla mobs and encountered an error");
        }
    }

    @Override
    public float ac_getEquipmentDropChance(EquipmentSlot equipmentSlot){
        return this.getDropChances().byEquipment(equipmentSlot);
    }

    @Override
    public void ac_setDropChance(EquipmentSlot equipmentSlot, float chance){
        this.setDropChance(equipmentSlot, chance);
    }

    @Override
    public void ac_dropCustomDeathLoot(ServerLevel serverLevel, DamageSource damageSource, boolean playerKill){
        this.dropCustomDeathLoot(serverLevel, damageSource, playerKill);
    }
}
