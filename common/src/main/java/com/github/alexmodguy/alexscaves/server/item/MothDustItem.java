package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MothDustItem extends Item {

    public MothDustItem(Item.Properties properties) {
        super(properties);
    }

    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    public InteractionResult use(Level level, Player player, InteractionHand interactionHand) {
        ItemStack itemstack = player.getItemInHand(interactionHand);
        player.startUsingItem(interactionHand);
        return InteractionResult.CONSUME;
    }

    public boolean releaseUsing(ItemStack itemStack, Level level, LivingEntity living, int time) {
        if (living instanceof Player player) {
            int i = this.getUseDuration(itemStack, living) - time;
            float strength = getPowerForTime(i);
            float distance = strength * 5.0F;
            HitResult realHitResult = ProjectileUtil.getHitResultOnViewVector(living, Entity::canBeHitByProjectile, distance);
            Vec3 vec31 = realHitResult.getLocation();
            for(int j = 0; j < Math.ceil(distance * 3); j++){
                Vec3 vec32 = vec31.add(level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F);
                Vec3 vec34 = player.getEyePosition().add(level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F, level.getRandom().nextFloat() - 0.5F);
                Vec3 vec33 = vec32.subtract(player.getEyePosition()).normalize().scale(strength * 5F);
                level.addParticle(ACParticleRegistry.MOTH_DUST.get(), vec34.x, vec34.y, vec34.z, vec33.x, vec33.y, vec33.z);
            }
            if(realHitResult instanceof EntityHitResult hitEntityResult && hitEntityResult.getEntity() instanceof LivingEntity target){
                if(target.canBeSeenAsEnemy()){
                    AABB hitBox = new AABB(vec31.add(-32, -32, -32), vec31.add(32, 32, 32));
                    for(Entity entity : level.getEntities(target, hitBox, Entity::canBeHitByProjectile)){
                        if(!target.is(entity) && !target.isAlliedTo(entity) && !entity.isAlliedTo(target) && !entity.isPassengerOfSameVehicle(target)){
                            if(entity.getType().builtInRegistryHolder().is(ACTagRegistry.MOTH_DUST_ENRAGES) && entity instanceof Mob mob){
                                mob.setTarget(target);
                                mob.setLastHurtByMob(target);
                            }
                        }
                    }

                }
            }
            if(!player.isCreative()){
                itemStack.shrink(1);
            }
            return true;
        }
        return false;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    public static float getPowerForTime(int i) {
        float f = (float) i / 20.0F;
        f = (f * f + f * 2.0F) / 3.0F;
        if (f > 1.0F) {
            f = 1.0F;
        }
        return f;
    }
}
