package com.github.alexmodguy.alexscaves.server.potion;

import com.github.alexmodguy.alexscaves.server.entity.living.RaycatEntity;
import com.github.alexmodguy.alexscaves.server.item.HazmatArmorItem;
import com.github.alexmodguy.alexscaves.server.misc.ACDamageTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class IrradiatedEffect extends MobEffect {

    public static final int BLUE_LEVEL = 4;

    protected IrradiatedEffect() {
        super(MobEffectCategory.HARMFUL, 0X77D60E);
    }

    @Override
    public boolean applyEffectTick(ServerLevel serverLevel, LivingEntity entity, int tick) {
        int hazmat = HazmatArmorItem.getWornAmount(entity);
        float damageScale = 1F - hazmat * 0.25F;
        if (entity instanceof Player player && hazmat == 0) {
            player.causeFoodExhaustion(0.4F);
        }
        if (!(entity instanceof RaycatEntity) && entity.level().getRandom().nextFloat() < damageScale + 0.1F) {
            entity.hurtServer(serverLevel, ACDamageTypes.causeRadiationDamage(entity.level().registryAccess()), damageScale);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tick1, int level) {
        if (level <= 0) {
            return false;
        }
        int j = 200 / level;
        if (j > 1) {
            return tick1 % j == j / 2;
        } else {
            return true;
        }
    }

    public List<ItemStack> getCurativeItems() {
        return List.of();
    }

}
