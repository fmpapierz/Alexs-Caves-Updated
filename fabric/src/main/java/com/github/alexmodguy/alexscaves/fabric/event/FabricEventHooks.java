package com.github.alexmodguy.alexscaves.fabric.event;

import com.github.alexmodguy.alexscaves.platform.services.IEventHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.HitResult;

import java.util.Collection;

/**
 * Fabric implementation of {@link IEventHooks}. Fabric has no direct analogue of NeoForge's game-event hooks, so
 * each notification method returns the vanilla-equivalent default: the mob-griefing gamerule for
 * {@link #canEntityGrief}, and "not cancelled / values unchanged" for everything else. Fabric-callback wiring for
 * third-party interop can be added here later without touching the shared call sites. Drop capture
 * ({@link #beginCaptureDrops}/{@link #endCaptureDrops}) is real, backed by {@link FabricDropCapture} and its
 * {@code EntityDropCaptureMixin}.
 */
public class FabricEventHooks implements IEventHooks {

    @Override
    public boolean canEntityGrief(ServerLevel level, Entity entity) {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    @Override
    public void onLivingConvert(LivingEntity oldEntity, LivingEntity newEntity) {
    }

    @Override
    public boolean onProjectileImpact(Projectile projectile, HitResult hit) {
        return false;
    }

    @Override
    public void onPlayerDestroyItem(Player player, ItemStack stack, InteractionHand hand) {
    }

    @Override
    public boolean onEntityDestroyBlock(LivingEntity entity, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void firePlayerSmeltedEvent(Player player, ItemStack stack, int count) {
    }

    @Override
    public BlockState fireFluidPlaceBlockEvent(LevelAccessor level, BlockPos pos, BlockPos sourcePos, BlockState state) {
        return state;
    }

    @Override
    public BlockGrowFeature onBlockGrowFeature(LevelAccessor level, RandomSource random, BlockPos pos, Holder<ConfiguredFeature<?, ?>> feature) {
        return new BlockGrowFeature(feature, false);
    }

    @Override
    public LivingKnockBack onLivingKnockBack(LivingEntity entity, float strength, double ratioX, double ratioZ) {
        return new LivingKnockBack(false, strength, ratioX, ratioZ);
    }

    @Override
    public LivingFall onLivingFall(LivingEntity entity, double distance, float damageMultiplier) {
        return new LivingFall(false, distance, damageMultiplier);
    }

    @Override
    public boolean onLivingDrops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, boolean recentlyHit) {
        return false;
    }

    @Override
    public BreakSpeed getBreakSpeed(Player player, BlockState state, float original, BlockPos pos) {
        return new BreakSpeed(false, original);
    }

    @Override
    public Bonemeal onBonemeal(Player player, Level level, BlockPos pos, BlockState state, ItemStack stack) {
        return new Bonemeal(false, false);
    }

    @Override
    public void beginCaptureDrops(LivingEntity entity) {
        FabricDropCapture.begin(entity);
    }

    @Override
    public Collection<ItemEntity> endCaptureDrops(LivingEntity entity) {
        return FabricDropCapture.end(entity);
    }
}
