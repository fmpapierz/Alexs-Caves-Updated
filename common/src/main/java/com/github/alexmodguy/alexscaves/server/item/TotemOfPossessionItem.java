package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentHelper;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.entity.util.TotemExplosion;
import com.github.alexmodguy.alexscaves.server.message.UpdateItemTagMessage;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public class TotemOfPossessionItem extends Item implements UpdatesStackTags {

    public TotemOfPossessionItem(Item.Properties properties) {
        super(properties.durability(1000).rarity(Rarity.UNCOMMON).attributes(createAttributes()));
    }

    public static ItemAttributeModifiers createAttributes() {
        //In 1.21+, Items can accept new ItemAttributeModifiers now when registered, which is done via .attributes() I didn't do that myself for this fix, but it is available
        //To have proper in-game UI for items with damage & speed attributes, use BASE_ATTACK_DAMAGE_ID & BASE_ATTACK_SPEED_ID, which are public and from the base Item.class
        return ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 2.0D, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.4D, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .build();
    }

    public InteractionResult use(Level level, Player player, InteractionHand interactionHand) {
        ItemStack itemstack = player.getItemInHand(interactionHand);
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            updateEntityIdFromServer(serverLevel, player, itemstack);
        }
        Entity controlledEntity = getControlledEntity(level, itemstack);
        if (isBound(itemstack) && (controlledEntity == null || !controlledEntity.isAlive()) && !level.isClientSide()) {
            setPossessed(controlledEntity, false);
            resetBound(itemstack);
        }
        if (isBound(itemstack) && controlledEntity != null && (isEntityLookingAt(player, controlledEntity, 5F) || ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.SIGHTLESS, itemstack) > 0)) {
            player.playSound(ACSoundRegistry.TOTEM_OF_POSSESSION_USE.get());
            player.startUsingItem(interactionHand);
            return InteractionResult.CONSUME;
        } else {
            return InteractionResult.PASS;
        }
    }

    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int i1) {
        Entity controlledEntity = getControlledEntity(level, stack);
        if (controlledEntity != null) {
            controlledEntity.setGlowingTag(false);
        }

        if (level.isClientSide()) {
            AlexsCaves.sendMSGToServer(new UpdateItemTagMessage(user.getId(), stack));
        }
        if (stack.getDamageValue() >= stack.getMaxDamage()) {
            stack.shrink(1);
        }
        return true;
    }

    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int timeUsing) {
        Entity controlledEntity = getControlledEntity(level, stack);

        if (isBound(stack) && (controlledEntity == null || !controlledEntity.isAlive()) || stack.getDamageValue() >= stack.getMaxDamage()) {
            if (controlledEntity != null && ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.DETONATING_DEATH, stack) > 0) {
                TotemExplosion explosion = new TotemExplosion(level, user, controlledEntity.getX(), controlledEntity.getY(), controlledEntity.getZ(), 2F + (float) Math.floor(controlledEntity.getBbWidth()), Explosion.BlockInteraction.KEEP);
                explosion.explode();
                explosion.finalizeExplosion(true);
            }
            setPossessed(controlledEntity, false);
            resetBound(stack);
            user.stopUsingItem();
            if (level.isClientSide()) {
                AlexsCaves.sendMSGToServer(new UpdateItemTagMessage(user.getId(), stack));
            }
            return;
        }
        if (!isBound(stack) || controlledEntity == null || !isEntityLookingAt(user, controlledEntity, 5F) && ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.SIGHTLESS, stack) == 0 || controlledEntity instanceof Player && !AlexsCaves.COMMON_CONFIG.totemOfPossessionPlayers.get()) {

            user.stopUsingItem();
            if (level.isClientSide()) {
                AlexsCaves.sendMSGToServer(new UpdateItemTagMessage(user.getId(), stack));
            }
            return;
        }

        if (timeUsing % 2 == 0 && level.isClientSide() && !(user instanceof Player player && player.isCreative())) {
            stack.setDamageValue(stack.getDamageValue() + 1);
        }

        int i = getUseDuration(stack, user) - timeUsing;
        int realStart = 15;
        float time = i < realStart ? i / (float) realStart : 1F;
        float maxDist = 32.0F * time;
        float speed = 1.25F + 0.35F * ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.RAPID_POSSESSION, stack);
        HitResult hitResult = ProjectileUtil.getHitResultOnViewVector(user, entity -> entity.canBeHitByProjectile() && !entity.equals(controlledEntity), maxDist);
        Vec3 vec3 = hitResult.getLocation();
        if (controlledEntity instanceof Mob mob) {
            PathNavigation pathNavigation = mob.getNavigation();
            pathNavigation.moveTo(vec3.x, vec3.y, vec3.z, time * speed);
            if (ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.SIGHTLESS, stack) > 0) {
                controlledEntity.setGlowingTag(true);
            }
        } else {
            boolean flying = controlledEntity instanceof Mob flyMob && flyMob.getNavigation() instanceof FlyingPathNavigation;
            Vec3 vec31 = vec3.subtract(controlledEntity.position());
            boolean jumpFlag = false;
            if (!flying && controlledEntity.horizontalCollision && controlledEntity.onGround() && vec31.y > 0) {
                jumpFlag = true;
            } else if (!flying && vec31.y > 0) {
                vec31 = new Vec3(vec31.x, 0, vec31.z);
            }
            float yaw = -((float) Mth.atan2(vec31.x, vec31.z)) * (180F / (float) Math.PI);
            if (vec31.length() > 1F) {
                vec31 = vec31.normalize();
                if (!level.isClientSide()) {
                    controlledEntity.setYRot(yaw);
                    controlledEntity.setYBodyRot(controlledEntity.getYRot());
                }
            }
            Vec3 jumpAdd = vec31.scale(0.15F * speed);
            if (jumpFlag) {
                jumpAdd = jumpAdd.add(0, 0.6, 0);
            }
            controlledEntity.setDeltaMovement(controlledEntity.getDeltaMovement().scale(0.8F).add(jumpAdd));
        }
        if (level.isClientSide()) {
            for (int particles = 0; particles < 1 + controlledEntity.getBbWidth() * 2; particles++) {
                level.addParticle(DustParticleOptions.REDSTONE, (double) controlledEntity.getRandomX(0.75F), (double) controlledEntity.getRandomY(), (double) controlledEntity.getRandomZ(0.75F), 0.0D, 0.0D, 0.0D);
            }
        } else {
            AABB hitBox = controlledEntity.getBoundingBox().inflate(3F);
            if (controlledEntity instanceof Player || controlledEntity instanceof Mob) {
                for (Entity entity : level.getEntities(controlledEntity, hitBox, Entity::canBeHitByProjectile)) {
                    if (!controlledEntity.is(entity) && !controlledEntity.isAlliedTo(entity) && !entity.is(user) && !entity.isAlliedTo(controlledEntity) && !entity.isPassengerOfSameVehicle(controlledEntity)) {
                        if (entity instanceof LivingEntity target) {
                            if (controlledEntity instanceof Mob mob) {
                                mob.setTarget(target);
                                mob.setLastHurtByMob(target);
                                if (i % 4 == 0 && target.getHealth() > mob.getHealth() && !target.getType().builtInRegistryHolder().is(ACTagRegistry.RESISTS_TOTEM_OF_POSSESSION) && ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.ASTRAL_TRANSFERRING, stack) > 0) {
                                    setPossessed(target, true);
                                    CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                                    tag.store("BoundEntityUUID", UUIDUtil.CODEC, target.getUUID());
                                    CompoundTag entityTag = serializeEntity(target);
                                    entityTag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
                                    tag.put("BoundEntityTag", entityTag);
                                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                                    user.playSound(ACSoundRegistry.TOTEM_OF_POSSESSION_USE.get());
                                    if (level instanceof ServerLevel serverLevel && user instanceof Player player) {
                                        updateEntityIdFromServer(serverLevel, player, stack);
                                    }
                                }
                            } else if (controlledEntity instanceof Player player) {
                                player.attack(target);
                                player.resetAttackStrengthTicker();
                            }
                        }
                    }
                }
            }
        }
    }

    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BLOCK;
    }

    private static CompoundTag serializeEntity(Entity entity) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    private static void resetBound(ItemStack itemStack) {
        CompoundTag tag = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.remove("BoundEntityTag");
        tag.remove("BoundEntityUUID");
        tag.remove("ControllingEntityID");
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }


    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.isEmpty() && context.registries() != null) {
            Tag entity = tag.get("BoundEntityTag");
            if (entity instanceof CompoundTag entityCompound) {
                Optional<EntityType<?>> optional = EntityType.by(TagValueInput.create(ProblemReporter.DISCARDING, context.registries(), entityCompound));
                if (optional.isPresent()) {
                    Component untranslated = optional.get().getDescription().copy().withStyle(ChatFormatting.GRAY);
                    tooltip.accept(untranslated);
                }
            }
        }
        super.appendHoverText(stack, context, display, tooltip, flagIn);
    }

    public static UUID getBoundEntityUUID(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.contains("BoundEntityUUID") ? tag.read("BoundEntityUUID", UUIDUtil.CODEC).orElse(null) : null;
    }

    private static void updateEntityIdFromServer(ServerLevel level, Player player, ItemStack itemStack) {
        UUID uuid = getBoundEntityUUID(itemStack);
        CompoundTag tag = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int prev = !tag.contains("ControllingEntityID") ? -1 : tag.getIntOr("ControllingEntityID", -1);
        int set = -1;
        if (uuid != null) {
            Entity entity = level.getEntity(uuid);
            set = entity == null ? -1 : entity.getId();
        }
        tag.putInt("ControllingEntityID", set);
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        if (prev != set) {
            AlexsCaves.sendMSGToAll(new UpdateItemTagMessage(player.getId(), itemStack));
        }
    }

    private Entity getControlledEntity(Level level, ItemStack itemStack) {
        if (level.isClientSide()) {
            CompoundTag tag = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            int id = tag.contains("ControllingEntityID") ? tag.getIntOr("ControllingEntityID", -1) : -1;
            return id == -1 ? null : level.getEntity(id);
        } else if (level instanceof ServerLevel serverLevel) {
            UUID uuid = getBoundEntityUUID(itemStack);
            return uuid == null ? null : serverLevel.getEntity(uuid);
        } else {
            return null;
        }
    }

    private static boolean isEntityLookingAt(LivingEntity looker, Entity seen, double degree) {
        degree *= 1 + (looker.distanceTo(seen) * 0.1);
        Vec3 vec3 = looker.getViewVector(1.0F).normalize();
        Vec3 vec31 = new Vec3(seen.getX() - looker.getX(), seen.getBoundingBox().minY + (double) seen.getEyeHeight() - (looker.getY() + (double) looker.getEyeHeight()), seen.getZ() - looker.getZ());
        double d0 = vec31.length();
        vec31 = vec31.normalize();
        double d1 = vec3.dot(vec31);
        return d1 > 1.0D - degree / d0 && looker.hasLineOfSight(seen);
    }

    public static boolean isBound(ItemStack stack) {
        return getBoundEntityUUID(stack) != null;
    }

    /**
     * Binds the totem to whatever you hit with it.
     *
     * <p><b>This must be {@code hurtEnemy}, not {@code postHurtEnemy}.</b> 26.2 gates the post-hit hook behind the
     * attacking stack being a weapon: {@code ItemStack#hurtEnemy} returns false unless the stack carries
     * {@code DataComponents.WEAPON}, and {@code Player#itemAttackInteraction} only calls
     * {@code postHurtEnemy} {@code if (itemHurtEnemy)}. The totem is not a weapon, so its binding hook was never
     * reached and hitting a mob with it did nothing at all. {@code Item#hurtEnemy} is called for EVERY item,
     * weapon or not, and only on the server — which is where this belongs anyway.</p>
     *
     * <p>AC's five other {@code postHurtEnemy} users (desolate dagger, extinction spear, frostmint spear,
     * ortholance, spear) are all genuine weapons, so they carry the component and still work. The totem was the
     * only non-weapon using it, and so the only one broken.</p>
     */
    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity hurtMob, LivingEntity livingEntity1) {
        if (hurtMob.getType().builtInRegistryHolder().is(ACTagRegistry.RESISTS_TOTEM_OF_POSSESSION) || hurtMob instanceof Player && !AlexsCaves.COMMON_CONFIG.totemOfPossessionPlayers.get()) {
            if (livingEntity1 instanceof net.minecraft.server.level.ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("item.alexscaves.totem_of_possession.invalid"), true);
            }
        } else {
            setPossessed(hurtMob, true);
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.store("BoundEntityUUID", UUIDUtil.CODEC, hurtMob.getUUID());
            CompoundTag entityTag = serializeEntity(hurtMob);
            entityTag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(hurtMob.getType()).toString());
            tag.put("BoundEntityTag", entityTag);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            livingEntity1.playSound(ACSoundRegistry.TOTEM_OF_POSSESSION_USE.get());
        }
        super.hurtEnemy(stack, hurtMob, livingEntity1);
    }

    private static void setPossessed(@Nullable Entity e, boolean v) {
        if (e == null) return;
        if (v) {
            com.github.alexmodguy.alexscaves.platform.Services.ENTITY_DATA.getPersistentData(e).putBoolean("TotemPossessed", true);
        } else {
            com.github.alexmodguy.alexscaves.platform.Services.ENTITY_DATA.getPersistentData(e).remove("TotemPossessed");
        }
    }

}


