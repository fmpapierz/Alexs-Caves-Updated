package com.github.alexmodguy.alexscaves.neoforge.event;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Collection;

/**
 * NeoForge implementation of {@link IEventHooks}: delegates to the real {@code EventHooks}/{@code CommonHooks} and
 * posts the directly-constructed events, so other mods' listeners keep their cancel/modify behaviour.
 */
public class NeoForgeEventHooks implements IEventHooks {

    @Override
    public boolean canEntityGrief(ServerLevel level, Entity entity) {
        return EventHooks.canEntityGrief(level, entity);
    }

    @Override
    public void onLivingConvert(LivingEntity oldEntity, LivingEntity newEntity) {
        EventHooks.onLivingConvert(oldEntity, newEntity);
    }

    @Override
    public boolean onProjectileImpact(Projectile projectile, HitResult hit) {
        return EventHooks.onProjectileImpact(projectile, hit);
    }

    @Override
    public void onPlayerDestroyItem(Player player, ItemStack stack, InteractionHand hand) {
        EventHooks.onPlayerDestroyItem(player, stack, hand);
    }

    @Override
    public boolean onEntityDestroyBlock(LivingEntity entity, BlockPos pos, BlockState state) {
        return EventHooks.onEntityDestroyBlock(entity, pos, state);
    }

    @Override
    public void firePlayerSmeltedEvent(Player player, ItemStack stack, int count) {
        EventHooks.firePlayerSmeltedEvent(player, stack, count);
    }

    @Override
    public BlockState fireFluidPlaceBlockEvent(LevelAccessor level, BlockPos pos, BlockPos sourcePos, BlockState state) {
        return EventHooks.fireFluidPlaceBlockEvent(level, pos, sourcePos, state);
    }

    @Override
    public BlockGrowFeature onBlockGrowFeature(LevelAccessor level, RandomSource random, BlockPos pos, Holder<ConfiguredFeature<?, ?>> feature) {
        var event = EventHooks.fireBlockGrowFeature(level, random, pos, feature);
        return new BlockGrowFeature(event.getFeature(), event.isCanceled());
    }

    @Override
    public LivingKnockBack onLivingKnockBack(LivingEntity entity, float strength, double ratioX, double ratioZ) {
        LivingKnockBackEvent event = CommonHooks.onLivingKnockBack(entity, strength, ratioX, ratioZ);
        return new LivingKnockBack(event.isCanceled(), event.getStrength(), event.getRatioX(), event.getRatioZ());
    }

    @Override
    public LivingFall onLivingFall(LivingEntity entity, double distance, float damageMultiplier) {
        LivingFallEvent event = CommonHooks.onLivingFall(entity, distance, damageMultiplier);
        return new LivingFall(event.isCanceled(), event.getDistance(), event.getDamageMultiplier());
    }

    @Override
    public boolean onLivingDrops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, boolean recentlyHit) {
        return CommonHooks.onLivingDrops(entity, source, drops, recentlyHit);
    }

    @Override
    public BreakSpeed getBreakSpeed(Player player, BlockState state, float original, BlockPos pos) {
        PlayerEvent.BreakSpeed event = new PlayerEvent.BreakSpeed(player, state, original, pos);
        NeoForge.EVENT_BUS.post(event);
        return new BreakSpeed(event.isCanceled(), event.getNewSpeed());
    }

    @Override
    public Bonemeal onBonemeal(Player player, Level level, BlockPos pos, BlockState state, ItemStack stack) {
        BonemealEvent event = new BonemealEvent(player, level, pos, state, stack);
        NeoForge.EVENT_BUS.post(event);
        return new Bonemeal(event.isCanceled(), event.isSuccessful());
    }

    @Override
    public void beginCaptureDrops(LivingEntity entity) {
        entity.captureDrops(new java.util.ArrayList<>());
    }

    @Override
    public Collection<ItemEntity> endCaptureDrops(LivingEntity entity) {
        Collection<ItemEntity> captured = entity.captureDrops(null);
        return captured == null ? java.util.Collections.emptyList() : captured;
    }
}
