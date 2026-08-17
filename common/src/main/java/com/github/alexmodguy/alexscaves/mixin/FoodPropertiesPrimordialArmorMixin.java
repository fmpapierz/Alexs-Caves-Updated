package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.item.PrimordialArmorItem;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Primordial Armour's raw-meat bonus: +1 nutrition and +0.125 saturation per equipped primordial piece
 * (helmet / tunic / pants — there is no primordial boots) when eating anything in {@code RAW_MEATS}.
 *
 * <p>This re-anchors the 1.21.1 hook. Back then the eat sequence lived in
 * {@code Player.eat(Level, ItemStack, FoodProperties)} and AC injected before its {@code FoodData.eat} call. MC
 * 26.2's Consumable data-component rework deleted {@code Player.eat} outright: food is applied by
 * {@link FoodProperties} itself, which implements {@code ConsumableListener} and is dispatched from
 * {@code Consumable#onConsume}. That runs exactly once per item consumed and hands us both the eater and the
 * stack, so it is the faithful replacement.</p>
 *
 * <p>The old mixin sat in {@code :neoforge} at {@code require = 0} against a method that no longer existed, so it
 * failed <em>silently</em> for the entire port and the bonus has been dead since the 26.2 bring-up. This one is
 * deliberately {@code require = 1} — if a future version moves the anchor again, the build fails loudly instead
 * of quietly dropping the feature. It also lives in {@code :common}, so Fabric gets it too; nothing here is
 * loader-specific.</p>
 *
 * <p>No side check, matching vanilla: {@code LivingEntity#completeUsingItem} runs on both sides and vanilla's own
 * {@code getFoodData().eat(...)} immediately above is likewise unguarded, so mirroring it keeps client-side
 * hunger prediction in step with the server. The stack is still pre-decrement here — {@code Consumable#onConsume}
 * calls {@code stack.consume(1, user)} only after the listener loop — so the tag test is safe.</p>
 */
@Mixin(FoodProperties.class)
public abstract class FoodPropertiesPrimordialArmorMixin {

    @Inject(
            method = "onConsume(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/component/Consumable;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V",
                    shift = At.Shift.AFTER
            ),
            require = 1
    )
    private void ac_primordialArmorRawMeatBonus(Level level, LivingEntity user, ItemStack stack, Consumable consumable, CallbackInfo ci) {
        if (user instanceof Player player && stack.is(ACTagRegistry.RAW_MEATS)) {
            int extraShanksFromArmor = PrimordialArmorItem.getExtraSaturationFromArmor(player);
            if (extraShanksFromArmor != 0) {
                player.getFoodData().eat(extraShanksFromArmor, extraShanksFromArmor * 0.125F);
            }
        }
    }
}
