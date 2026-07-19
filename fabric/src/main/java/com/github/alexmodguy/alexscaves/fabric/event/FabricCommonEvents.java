package com.github.alexmodguy.alexscaves.fabric.event;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.Services;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACFrogRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.SeekingArrowEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.*;
import com.github.alexmodguy.alexscaves.server.entity.util.*;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.ExtinctionSpearItem;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRarity;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSourceAccessor;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import com.github.alexmodguy.alexscaves.server.potion.SugarRushEffect;
import com.github.alexmodguy.alexscaves.citadel.server.tick.ServerTickRateTracker;
import com.google.common.collect.ImmutableSet;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.effect.ServerMobEffectEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Fabric equivalent of NeoForge's {@code CommonEvents}. NeoForge subscribes a {@code CommonEvents} instance to its
 * game event bus; Fabric has no such bus, so each NeoForge {@code @SubscribeEvent} handler is re-expressed here as a
 * registration against the closest Fabric-API callback.
 *
 * <p>Server-authoritative gameplay is wired via {@code fabric-lifecycle-events-v1} (server start/stop/tick),
 * {@code fabric-entity-events-v1} ({@link ServerLivingEntityEvents}, {@link ServerMobEffectEvents},
 * {@link ServerEntityLevelChangeEvents}), {@code fabric-events-interaction-v0} (attack/use callbacks) and
 * {@code fabric-networking-api-v1} (player join). A handful of NeoForge handlers have no clean Fabric-API analogue
 * (entity size, living heal, target change, per-entity tick, finalize-spawn, anvil update) and are intentionally not
 * registered here; those must be implemented as mixins (see the class-level TODO notes below).
 */
public class FabricCommonEvents {

    public static void register() {
        registerLifecycle();
        registerLivingEvents();
        registerMobEffectEvents();
        registerInteractionEvents();
        registerConnectionEvents();
    }

    // ------------------------------------------------------------------------------------------------------------
    // Server lifecycle + tick (fabric-lifecycle-events-v1)
    // ------------------------------------------------------------------------------------------------------------

    private static void registerLifecycle() {
        // NeoForge: onServerAboutToStart(ServerAboutToStartEvent) @ EventPriority.LOWEST.
        // CRITICAL: this is the "moved from citadel" biome-source injection that lets AC biomes generate in the
        // overworld. Must run after the registries are loaded but before world generation queries the biome source.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            ACBiomeRarity.init();
            RegistryAccess registryAccess = server.registryAccess();
            Registry<Biome> allBiomes = registryAccess.lookupOrThrow(Registries.BIOME);
            Registry<LevelStem> levelStems = registryAccess.lookupOrThrow(Registries.LEVEL_STEM);
            Map<ResourceKey<Biome>, Holder<Biome>> biomeMap = new HashMap<>();
            for (ResourceKey<Biome> biomeResourceKey : allBiomes.registryKeySet()) {
                Optional<Holder.Reference<Biome>> holderOptional = allBiomes.get(biomeResourceKey);
                holderOptional.ifPresent(biomeHolder -> biomeMap.put(biomeResourceKey, biomeHolder));
            }
            for (ResourceKey<LevelStem> levelStemResourceKey : levelStems.registryKeySet()) {
                Optional<Holder.Reference<LevelStem>> holderOptional = levelStems.get(levelStemResourceKey);
                if (holderOptional.isPresent() && holderOptional.get().value().generator().getBiomeSource() instanceof BiomeSourceAccessor expandedBiomeSource) {
                    expandedBiomeSource.setResourceKeyMap(biomeMap);
                    if (levelStemResourceKey.equals(LevelStem.OVERWORLD)) {
                        ImmutableSet.Builder<Holder<Biome>> biomeHolders = ImmutableSet.builder();
                        for (ResourceKey<Biome> biomeResourceKey : ACBiomeRegistry.ALEXS_CAVES_BIOMES) {
                            allBiomes.get(biomeResourceKey).ifPresent(biomeHolders::add);
                        }
                        expandedBiomeSource.expandBiomesWith(biomeHolders.build());
                    }
                }
            }
        });

        // NeoForge: onServerStopping(ServerStoppingEvent).
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (AlexsCaves.COMMON_CONFIG.sugarRushSlowsTime.get()) {
                ServerTickRateTracker tracker = ServerTickRateTracker.getForServer(server);
                tracker.tickRateModifierList.clear();
            }
        });

        // NeoForge: playerTick(PlayerTickEvent.Post). Fabric has no per-player tick callback, so iterate the online
        // players once per server tick (server-side only, which matches where the exploit-item check should run).
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.isCreative()) {
                    if (player.getItemInHand(InteractionHand.MAIN_HAND).is(ACTagRegistry.RESTRICTED_BIOME_LOCATORS)) {
                        checkAndDestroyExploitItem(player, EquipmentSlot.MAINHAND);
                    }
                    if (player.getItemInHand(InteractionHand.OFF_HAND).is(ACTagRegistry.RESTRICTED_BIOME_LOCATORS)) {
                        checkAndDestroyExploitItem(player, EquipmentSlot.OFFHAND);
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------------------------------------------------------
    // Living entity events (fabric-entity-events-v1)
    // ------------------------------------------------------------------------------------------------------------

    private static void registerLivingEvents() {
        // NeoForge: livingDie(LivingDeathEvent). AFTER_DEATH fires server-side once the entity has died.
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity.getType() == EntityTypes.MAGMA_CUBE && source != null && source.getEntity() instanceof Frog frog) {
                if (frog.getVariant().is(ACFrogRegistry.PRIMORDIAL.asHolder()) && entity.level() instanceof ServerLevel serverLevel) {
                    entity.spawnAtLocation(serverLevel, new ItemStack(ACBlockRegistry.CARMINE_FROGLIGHT.get()));
                }
            }
            if (!entity.level().isClientSide() && entity instanceof Mob mob && source != null && source.getDirectEntity() instanceof LivingEntity directSource && directSource.getItemInHand(InteractionHand.MAIN_HAND).is(ACItemRegistry.PRIMITIVE_CLUB.get())) {
                if (hasEnchantment(directSource.getItemInHand(InteractionHand.MAIN_HAND), entity.level(), ACEnchantmentRegistry.BONKING) && entity.level().getRandom().nextFloat() < 0.33F) {
                    Creeper fakeCreeperForSkullDrop = EntityTypes.CREEPER.create(mob.level(), EntitySpawnReason.MOB_SUMMONED);
                    if (fakeCreeperForSkullDrop != null) {
                        if (entity.level() instanceof ServerLevel serverLevel) {
                            LightningBolt fakeThunder = EntityTypes.LIGHTNING_BOLT.create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
                            if (fakeThunder != null) {
                                fakeThunder.setVisualOnly(true);
                                fakeCreeperForSkullDrop.thunderHit(serverLevel, fakeThunder);
                            }
                        }
                        DamageSource fakeCreeperDamage = mob.level().damageSources().mobAttack(fakeCreeperForSkullDrop);
                        HashMap<EquipmentSlot, Float> prevLootDropChances = new HashMap<>();
                        EntityDropChanceAccessor dropChanceAccessor = (EntityDropChanceAccessor) mob;
                        for (EquipmentSlot slot : EquipmentSlot.values()) {
                            prevLootDropChances.put(slot, dropChanceAccessor.ac_getEquipmentDropChance(slot));
                            dropChanceAccessor.ac_setDropChance(slot, 0.0F);
                        }
                        if (mob.level() instanceof ServerLevel serverLevel2) {
                            dropChanceAccessor.ac_dropCustomDeathLoot(serverLevel2, fakeCreeperDamage, false);
                        }
                        for (EquipmentSlot slot : EquipmentSlot.values()) {
                            dropChanceAccessor.ac_setDropChance(slot, prevLootDropChances.get(slot));
                        }
                    }
                }
            }
            if (entity instanceof Player && entity.level() instanceof ServerLevel serverLevel) {
                if (entity.getUUID().toString().equals("71363abe-fd03-49c9-940d-aae8b8209b7c")) {
                    entity.spawnAtLocation(serverLevel, new ItemStack(ACItemRegistry.GREEN_SOYLENT.get(), 1 + entity.getRandom().nextInt(9)));
                }
                if (entity.getUUID().toString().equals("4a463319-625c-4b86-a4e7-8b700f023a60")) {
                    entity.spawnAtLocation(serverLevel, new ItemStack(ACItemRegistry.STINKY_FISH.get(), 1));
                }
            }
        });

        // NeoForge: livingAttack(LivingIncomingDamageEvent) + livingHurt(LivingDamageEvent.Pre), merged into a single
        // ALLOW_DAMAGE hook. Returning false fully cancels the hit (the NeoForge handlers zeroed damage / cancelled).
        // NOTE: unlike NeoForge's setNewDamage(0), a false return here also suppresses knockback / hurt animation /
        // invulnerability frames -- acceptable for these fall/wall/possession/parry cases.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            // arrow-inducting resistor shield: reflect a seeking arrow (side effect; does not cancel the hit).
            if (source.getDirectEntity() instanceof AbstractArrow arrow && entity.isBlocking() && entity.getUseItem().is(ACItemRegistry.RESISTOR_SHIELD.get())) {
                ItemStack shield = entity.getUseItem();
                if (hasEnchantment(shield, entity.level(), ACEnchantmentRegistry.ARROW_INDUCTING) && arrow.getType() != ACEntityRegistry.SEEKING_ARROW.get()) {
                    SeekingArrowEntity seekingArrowEntity = new SeekingArrowEntity(entity.level(), entity);
                    seekingArrowEntity.copyPosition(arrow);
                    seekingArrowEntity.setDeltaMovement(arrow.getDeltaMovement().scale(-0.4D));
                    seekingArrowEntity.setYRot(arrow.getYRot() + 180.0F);
                    entity.level().addFreshEntity(seekingArrowEntity);
                    arrow.discard();
                }
            }
            // stunned attacker cannot deal damage.
            if (source.getDirectEntity() instanceof LivingEntity directSource && directSource.hasEffect(ACEffectRegistry.STUNNED)) {
                return false;
            }
            // riders of flying mounts ignore wall/fall damage.
            if (entity.isPassenger() && entity instanceof FlyingMount && (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.FLY_INTO_WALL))) {
                return false;
            }
            // watcher-possessed entities are invulnerable except to bypassing sources / the watcher itself.
            if (entity instanceof WatcherPossessionAccessor possessed && possessed.isPossessedByWatcher() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !(source.getEntity() instanceof WatcherEntity)) {
                return false;
            }
            // extinction spear parry.
            if (entity instanceof Player player && player.getUseItem().is(ACItemRegistry.EXTINCTION_SPEAR.get()) && ExtinctionSpearItem.killGrottoGhostsFor(player, true)) {
                player.playSound(SoundEvents.SHIELD_BLOCK.value());
                return false;
            }
            // rainbounce boots negate fall damage.
            if (entity instanceof Player player && source.is(DamageTypes.FALL) && player.getItemBySlot(EquipmentSlot.FEET).is(ACItemRegistry.RAINBOUNCE_BOOTS.get())) {
                player.fallDistance = 0.0D;
                return false;
            }
            return true;
        });

        // NeoForge: travelToDimension(EntityTravelToDimensionEvent) -- players only in AC's use.
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
            if (player.hasEffect(ACEffectRegistry.SUGAR_RUSH)) {
                SugarRushEffect.leaveSlowMotion(player, player.level());
            }
        });
    }

    // ------------------------------------------------------------------------------------------------------------
    // Mob effect events (fabric-entity-events-v1, effect package)
    // ------------------------------------------------------------------------------------------------------------

    private static void registerMobEffectEvents() {
        // NeoForge: livingAddEffect(MobEffectEvent.Added).
        ServerMobEffectEvents.AFTER_ADD.register((effectInstance, entity, context) -> {
            if (effectInstance.getEffect().value() instanceof DarknessIncarnateEffect) {
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), ACSoundRegistry.DARKNESS_INCARNATE_ENTER.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            if (effectInstance.getEffect().value() instanceof SugarRushEffect) {
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), ACSoundRegistry.SUGAR_RUSH_ENTER.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            if (entity instanceof Player player && player.isAlive() && player.level() != null && effectInstance.getEffect().value() instanceof SugarRushEffect && AlexsCaves.COMMON_CONFIG.sugarRushSlowsTime.get()) {
                float timeBetweenTicksIncrease = 2F;
                SugarRushEffect.enterSlowMotion(player, player.level(), Mth.ceil(effectInstance.getDuration() * timeBetweenTicksIncrease), timeBetweenTicksIncrease);
            }
        });

        // NeoForge: livingRemoveEffect(MobEffectEvent.Remove) + livingExpireEffect(MobEffectEvent.Expired), unified.
        // AFTER_REMOVE fires for BOTH explicit removal and natural expiry, so the two NeoForge handlers collapse into
        // one exit path here (play the exit sound; players also leave sugar-rush slow motion).
        ServerMobEffectEvents.AFTER_REMOVE.register((effectInstance, entity, context) -> {
            if (effectInstance.getEffect().value() instanceof DarknessIncarnateEffect darknessIncarnateEffect) {
                darknessIncarnateEffect.toggleFlight(entity, false);
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), ACSoundRegistry.DARKNESS_INCARNATE_EXIT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            if (effectInstance.getEffect().value() instanceof SugarRushEffect) {
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), ACSoundRegistry.SUGAR_RUSH_EXIT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                if (entity instanceof Player player && AlexsCaves.COMMON_CONFIG.sugarRushSlowsTime.get()) {
                    SugarRushEffect.leaveSlowMotion(player, player.level());
                }
            }
        });
    }

    // ------------------------------------------------------------------------------------------------------------
    // Interaction callbacks (fabric-events-interaction-v0)
    // ------------------------------------------------------------------------------------------------------------

    private static void registerInteractionEvents() {
        // NeoForge: playerAttack(AttackEntityEvent) -- prevent hitting the dinosaur you are riding.
        AttackEntityCallback.EVENT.register((player, level, hand, target, hitResult) -> {
            if (target instanceof DinosaurEntity && player.isPassengerOfSameVehicle(target)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        // NeoForge: playerEntityInteract(PlayerInteractEvent.EntityInteract) -- HOLOCODER binding. Interaction
        // callbacks fire on both logical sides, so the item mutation is guarded to the server; SUCCESS is returned on
        // both sides so the default interaction is consistently suppressed.
        UseEntityCallback.EVENT.register((player, level, hand, target, hitResult) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ACItemRegistry.HOLOCODER.get()) && target instanceof LivingEntity && !(target instanceof ArmorStand) && target.isAlive()) {
                if (!level.isClientSide()) {
                    CompoundTag tag = new CompoundTag();
                    tag.store("BoundEntityUUID", net.minecraft.core.UUIDUtil.CODEC, target.getUUID());
                    CompoundTag entityTag;
                    if (target instanceof Player) {
                        entityTag = new CompoundTag();
                    } else {
                        TagValueOutput valueOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, target.registryAccess());
                        target.saveWithoutId(valueOutput);
                        entityTag = valueOutput.buildResult();
                    }
                    entityTag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
                    if (target instanceof Player) {
                        entityTag.store("UUID", net.minecraft.core.UUIDUtil.CODEC, target.getUUID());
                    }
                    tag.put("BoundEntityTag", entityTag);
                    ItemStack stackReplacement = new ItemStack(ACItemRegistry.HOLOCODER.get());
                    stack.shrink(1);
                    stackReplacement.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                    player.swing(hand);
                    if (!player.addItem(stackReplacement)) {
                        ItemEntity itementity = player.drop(stackReplacement, false);
                        if (itementity != null) {
                            itementity.setNoPickUpDelay();
                            itementity.setThrower(player);
                        }
                    }
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // NeoForge: onRightClickItem(PlayerInteractEvent.RightClickItem) -- fill a glass bottle from purple soda.
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() == Items.GLASS_BOTTLE) {
                HitResult raytraceresult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
                if (raytraceresult.getType() == HitResult.Type.BLOCK) {
                    BlockPos blockpos = ((BlockHitResult) raytraceresult).getBlockPos();
                    if (level.mayInteract(player, blockpos) && ACFluidRegistry.isPurpleSoda(level.getFluidState(blockpos))) {
                        if (!level.isClientSide()) {
                            player.gameEvent(GameEvent.ITEM_INTERACT_START);
                            level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
                            player.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
                            if (!player.addItem(new ItemStack(ACItemRegistry.PURPLE_SODA_BOTTLE.get())) && level instanceof ServerLevel serverLevel) {
                                player.spawnAtLocation(serverLevel, new ItemStack(ACItemRegistry.PURPLE_SODA_BOTTLE.get()));
                            }
                            if (!player.isCreative()) {
                                stack.shrink(1);
                            }
                        }
                        player.swing(hand);
                        return InteractionResult.SUCCESS;
                    }
                }
            }
            return InteractionResult.PASS;
        });
    }

    // ------------------------------------------------------------------------------------------------------------
    // Connection events (fabric-networking-api-v1)
    // ------------------------------------------------------------------------------------------------------------

    private static void registerConnectionEvents() {
        // NeoForge: playerLoggedIn(PlayerEvent.PlayerLoggedInEvent). NOTE: the NeoForge handler is guarded by
        // level().isClientSide(), which is always false on the logical server where the login event fires -- so it
        // never actually sent the warning. We drop that guard here and deliver the warning to the joining player,
        // which appears to be the intent.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            if (AlexsCaves.COMMON_CONFIG.warnGenerationIncompatibility.get() && !AlexsCaves.MOD_GENERATION_CONFLICTS.isEmpty()) {
                for (String modid : AlexsCaves.MOD_GENERATION_CONFLICTS) {
                    if (Services.PLATFORM.isModLoaded(modid)) {
                        player.sendSystemMessage(Component.translatable("alexscaves.startup_warning.generation_incompatible", modid).withStyle(ChatFormatting.RED));
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------------------------------------------------------
    // Helpers (ported verbatim from CommonEvents)
    // ------------------------------------------------------------------------------------------------------------

    private static boolean hasEnchantment(ItemStack stack, Level level, ResourceKey<Enchantment> enchantmentKey) {
        if (level.registryAccess() == null) return false;
        var holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchantmentKey);
        return holder.isPresent()
                && net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(holder.get(), stack) > 0;
    }

    private static void checkAndDestroyExploitItem(Player player, EquipmentSlot slot) {
        ItemStack itemInHand = player.getItemBySlot(slot);
        if (itemInHand.is(ACTagRegistry.RESTRICTED_BIOME_LOCATORS)) {
            CustomData customData = itemInHand.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
            CompoundTag tag = customData.copyTag();
            if (!tag.isEmpty()) {
                if (itemTagContainsAC(tag, "BiomeKey", false) || itemTagContainsAC(tag, "Structure", true) || itemTagContainsAC(tag, "structurecompass:structureName", true) || itemTagContainsAC(tag, "StructureKey", true)) {
                    itemInHand.shrink(1);
                    player.onEquippedItemBroken(itemInHand.getItem(), slot);
                    player.playSound(ACSoundRegistry.DISAPPOINTMENT.get());
                    if (!player.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendOverlayMessage(Component.translatable("item.alexscaves.natures_compass_warning"));
                    }
                }
            }
        }
    }

    private static boolean itemTagContainsAC(CompoundTag tag, String tagID, boolean allowUndergroundCabin) {
        Optional<String> optional = tag.getString(tagID);
        if (optional.isPresent()) {
            String resourceLocation = optional.get();
            return resourceLocation.contains("alexscaves:") && (!allowUndergroundCabin || !resourceLocation.contains("underground_cabin"));
        }
        return false;
    }

    private static BlockHitResult getPlayerPOVHitResult(Level level, Player player, ClipContext.Fluid fluid) {
        float f = player.getXRot();
        float f1 = player.getYRot();
        Vec3 vec3 = player.getEyePosition();
        float f2 = Mth.cos(-f1 * ((float) Math.PI / 180F) - (float) Math.PI);
        float f3 = Mth.sin(-f1 * ((float) Math.PI / 180F) - (float) Math.PI);
        float f4 = -Mth.cos(-f * ((float) Math.PI / 180F));
        float f5 = Mth.sin(-f * ((float) Math.PI / 180F));
        float f6 = f3 * f4;
        float f7 = f2 * f4;
        double d0 = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE).getValue();
        Vec3 vec31 = vec3.add((double) f6 * d0, (double) f5 * d0, (double) f7 * d0);
        return level.clip(new ClipContext(vec3, vec31, ClipContext.Block.OUTLINE, fluid, player));
    }
}
