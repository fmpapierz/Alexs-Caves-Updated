package com.github.alexmodguy.alexscaves.platform.services;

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

import java.util.Collection;

/**
 * Loader-agnostic bridge for the NeoForge game-event hooks (formerly {@code EventHooks}/{@code CommonHooks} and
 * a few directly-posted events) that Alex's Caves' shared gameplay code relies on. The NeoForge implementation
 * delegates to the real hooks so third-party mods keep their cancel/modify behaviour; the Fabric implementation
 * falls back to vanilla-equivalent defaults (mob-griefing gamerule, no cancellation, unchanged values).
 *
 * <p>Hook results that carry more than a boolean are returned as small immutable records rather than exposing
 * loader-specific event objects.
 */
public interface IEventHooks {

    /** Whether {@code entity} may alter the world at {@code level} (NeoForge event; vanilla: mob-griefing gamerule). */
    boolean canEntityGrief(ServerLevel level, Entity entity);

    /** Fired when {@code oldEntity} converts into {@code newEntity} (e.g. gloomoth → forsaken). Vanilla: no-op. */
    void onLivingConvert(LivingEntity oldEntity, LivingEntity newEntity);

    /** Whether the projectile impact is cancelled by a listener. Vanilla: {@code false}. */
    boolean onProjectileImpact(Projectile projectile, HitResult hit);

    /** Notify listeners that a player destroyed (used up) an item. Vanilla: no-op. */
    void onPlayerDestroyItem(Player player, ItemStack stack, InteractionHand hand);

    /** Whether {@code entity} is permitted to destroy the block. Vanilla: {@code true}. */
    boolean onEntityDestroyBlock(LivingEntity entity, BlockPos pos, BlockState state);

    /** Notify listeners that a player took {@code count} smelted results from a furnace. Vanilla: no-op. */
    void firePlayerSmeltedEvent(Player player, ItemStack stack, int count);

    /** Allow listeners to replace the block a fluid solidifies into. Vanilla: returns {@code state} unchanged. */
    BlockState fireFluidPlaceBlockEvent(LevelAccessor level, BlockPos pos, BlockPos sourcePos, BlockState state);

    /** Allow listeners to replace/cancel the feature a growing block places. Vanilla: the input feature, not cancelled. */
    BlockGrowFeature onBlockGrowFeature(LevelAccessor level, RandomSource random, BlockPos pos, Holder<ConfiguredFeature<?, ?>> feature);

    /** Allow listeners to modify/cancel a knockback. Vanilla: the input values, not cancelled. */
    LivingKnockBack onLivingKnockBack(LivingEntity entity, float strength, double ratioX, double ratioZ);

    /** Allow listeners to modify/cancel fall damage. Vanilla: the input values, not cancelled. */
    LivingFall onLivingFall(LivingEntity entity, double distance, float damageMultiplier);

    /** Whether the entity's drops are cancelled by a listener. Vanilla: {@code false}. */
    boolean onLivingDrops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, boolean recentlyHit);

    /** Allow listeners to modify/cancel a block break speed. Vanilla: the input speed, not cancelled. */
    BreakSpeed getBreakSpeed(Player player, BlockState state, float original, BlockPos pos);

    /** Allow listeners to handle/cancel a bonemeal application. Vanilla: not handled, not cancelled. */
    Bonemeal onBonemeal(Player player, Level level, BlockPos pos, BlockState state, ItemStack stack);

    /** Begin diverting {@code entity}'s spawned drops into a capture buffer (NeoForge {@code Entity#captureDrops}).
     *  Vanilla: no-op, so drops spawn normally at the death location. */
    void beginCaptureDrops(LivingEntity entity);

    /** Stop capturing and return the diverted drops (NeoForge {@code Entity#captureDrops(null)}).
     *  Vanilla: an empty collection (nothing was captured). */
    Collection<ItemEntity> endCaptureDrops(LivingEntity entity);

    record BlockGrowFeature(Holder<ConfiguredFeature<?, ?>> feature, boolean canceled) {}

    record LivingKnockBack(boolean canceled, float strength, double ratioX, double ratioZ) {}

    record LivingFall(boolean canceled, double distance, float damageMultiplier) {}

    record BreakSpeed(boolean canceled, float newSpeed) {}

    record Bonemeal(boolean canceled, boolean success) {}
}
