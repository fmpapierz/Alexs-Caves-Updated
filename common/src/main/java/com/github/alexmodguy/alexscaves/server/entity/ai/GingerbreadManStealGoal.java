package com.github.alexmodguy.alexscaves.server.entity.ai;

import com.github.alexmodguy.alexscaves.server.entity.living.GingerbreadManEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.github.alexmodguy.alexscaves.citadel.animation.IAnimatedEntity;
import net.minecraft.util.Util;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class GingerbreadManStealGoal extends Goal {

    private final GingerbreadManEntity gingerbreadMan;
    private Entity target;
    private boolean hasStolen;
    private int executionCooldown = 0;
    private int recheckInventoryCooldown = 0;

    public GingerbreadManStealGoal(GingerbreadManEntity gingerbreadMan) {
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        this.gingerbreadMan = gingerbreadMan;
    }

    @Override
    public boolean canUse() {
        if(gingerbreadMan.isOvenSpawned()){
            return false;
        }
        if (executionCooldown > 0) {
            executionCooldown--;
            return false;
        } else if (gingerbreadMan.getItemInHand(InteractionHand.OFF_HAND).isEmpty() && gingerbreadMan.getRandom().nextInt(60) == 0) {
            executionCooldown = 120 + gingerbreadMan.getRandom().nextInt(120);
            Entity newTarget = findStealTarget();
            if (newTarget != null && newTarget.isAlive() && canStealFromEntityType(newTarget)) {
                target = newTarget;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return !hasStolen && (target != null && target.isAlive()) && canStealFromEntityType(target);
    }


    @Override
    public void start() {
        hasStolen = false;
    }

    @Override
    public void tick() {
        if (recheckInventoryCooldown < 0) {
            recheckInventoryCooldown = 15;
            if (!hasStealableInventory(target)) {
                target = null;
                return;
            }
        }
        if (target != null) {
            gingerbreadMan.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            double dist = gingerbreadMan.distanceTo(target);
            if (dist < target.getBbWidth() + 1.0D && gingerbreadMan.hasLineOfSight(target)) {
                if(gingerbreadMan.getAnimation() == IAnimatedEntity.NO_ANIMATION || gingerbreadMan.getAnimation() == null){
                    gingerbreadMan.setAnimation(gingerbreadMan.getAnimationForHand(false));
                }
                if(gingerbreadMan.getAnimation() == gingerbreadMan.getAnimationForHand(false) && gingerbreadMan.getAnimationTick() == 8){
                    ItemStack stolenItem = stealOneFrom(target);
                    hasStolen = true;
                    gingerbreadMan.setItemInHand(InteractionHand.OFF_HAND, stolenItem);
                    gingerbreadMan.setCarryingItem(true);
                    gingerbreadMan.fleeFromFor(target, 120 + gingerbreadMan.getRandom().nextInt(60));
                }
            } else {
                gingerbreadMan.getNavigation().moveTo(target, 1.0D);
            }
        }
    }

    @Nullable
    public Entity findStealTarget() {
        List<Entity> list = gingerbreadMan.level().getEntities(gingerbreadMan, gingerbreadMan.getBoundingBox().inflate(20.0D), GingerbreadManStealGoal::hasStealableInventory);
        if(list.isEmpty()){
            Player nearest = gingerbreadMan.level().getNearestPlayer(gingerbreadMan, 20.0D);
            if(nearest != null && hasStealableInventory(nearest)){
                return nearest;
            }
            return null;
        }else{
            return Util.getRandom(list, gingerbreadMan.getRandom());
        }
    }

    public static boolean hasStealableInventory(Entity entity) {
        if(!canStealFromEntityType(entity)){
            return false;
        }
        Container container = getStealableContainer(entity);
        if (container != null) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                if (container.getItem(i).is(ACTagRegistry.GINGERBREAD_MAN_STEALS)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Loader-agnostic replacement for NeoForge's Capabilities.Item.ENTITY: resolve a vanilla Container from
    // the entity. Players expose their inventory; any other entity that itself implements Container (block-like
    // container mobs) is used directly. This covers the vanilla-provided default (player inventory) that the
    // capability wrapped on NeoForge. TODO(fabric): NeoForge could also expose item handlers for non-player,
    // non-Container entities via capability providers; the mod registers none, so nothing is lost here.
    @Nullable
    private static Container getStealableContainer(Entity entity) {
        if (entity instanceof Player player) {
            return player.getInventory();
        }
        if (entity instanceof Container container) {
            return container;
        }
        return null;
    }

    private static boolean canStealFromEntityType(Entity entity){
        if(entity instanceof Player player && player.isCreative()){
            return false;
        }
        return !(entity instanceof GingerbreadManEntity);
    }

    public ItemStack stealOneFrom(Entity entity) {
        Container container = getStealableContainer(entity);
        if (container != null) {
            List<Integer> validSlots = new ArrayList<>();
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack inSlot = container.getItem(i);
                if (!inSlot.isEmpty() && inSlot.is(ACTagRegistry.GINGERBREAD_MAN_STEALS)) {
                    validSlots.add(i);
                }
            }
            if (!validSlots.isEmpty()) {
                int slotId = Util.getRandom(validSlots, gingerbreadMan.getRandom());
                // removeItem returns the extracted stack (up to 1) and mutates the container in place,
                // matching the previous transactional extract-of-1.
                return container.removeItem(slotId, 1);
            }
        }
        return ItemStack.EMPTY;
    }
}
