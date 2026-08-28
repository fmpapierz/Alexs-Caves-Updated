package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.item.AlwaysCombinableOnAnvil;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge's {@code CommonEvents.onUpdateAnvil} ({@code AnvilUpdateEvent}) equivalent, shared by both loaders:
 * two {@link AlwaysCombinableOnAnvil} items of the same type (raygun, shot gum) combine their enchantments on
 * the anvil even though they are not damageable — vanilla's {@code createResult} rejects any non-book,
 * non-repairable pairing outright. Injected at HEAD and cancelling, so the vanilla logic (and, on NeoForge, the
 * {@code AnvilUpdateEvent} the patched wrapper fires after it) never runs for such a pairing; the result,
 * XP cost and zeroed material cost are written directly, matching what NeoForge's event pipeline did when the
 * old handler called {@code setOutput}/{@code setXpCost}.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {

    @Shadow
    @Final
    private DataSlot cost;

    @Shadow
    private int repairItemCountCost;

    @Shadow
    private boolean onlyRenaming;

    protected AnvilMenuMixin(MenuType<?> menuType, int containerId, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition itemInputSlots) {
        super(menuType, containerId, inventory, access, itemInputSlots);
    }

    @Inject(
            method = "createResult()V",
            cancellable = true,
            at = @At("HEAD"),
            require = 1
    )
    private void ac_combineAlwaysCombinable(CallbackInfo ci) {
        ItemStack left = this.inputSlots.getItem(0);
        ItemStack right = this.inputSlots.getItem(1);
        ItemEnchantments leftEnchants = left.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments rightEnchants = right.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

        if (left.getItem() instanceof AlwaysCombinableOnAnvil && left.getItem() == right.getItem() && !leftEnchants.isEmpty() && !rightEnchants.isEmpty()) {
            ItemEnchantments.Mutable mutableEnchants = new ItemEnchantments.Mutable(leftEnchants);
            int xpCost = 0;

            for (var entry : rightEnchants.entrySet()) {
                Holder<Enchantment> enchantHolder = entry.getKey();
                int rightLevel = entry.getIntValue();
                int leftLevel = leftEnchants.getLevel(enchantHolder);
                int newLevel = leftLevel == rightLevel ? rightLevel + 1 : Math.max(rightLevel, leftLevel);

                // Check compatibility with other enchantments
                boolean canCombine = true;
                for (var existingEntry : leftEnchants.entrySet()) {
                    if (!existingEntry.getKey().equals(enchantHolder) && !Enchantment.areCompatible(enchantHolder, existingEntry.getKey())) {
                        canCombine = false;
                        xpCost++;
                    }
                }

                if (canCombine) {
                    Enchantment enchantment = enchantHolder.value();
                    if (newLevel > enchantment.getMaxLevel()) {
                        newLevel = enchantment.getMaxLevel();
                    }
                    mutableEnchants.set(enchantHolder, newLevel);
                    xpCost += enchantment.getAnvilCost() * newLevel;
                }
            }

            ItemStack combined = left.copy();
            combined.set(DataComponents.ENCHANTMENTS, mutableEnchants.toImmutable());
            this.cost.set(xpCost);
            this.repairItemCountCost = 0;
            this.onlyRenaming = false;
            this.resultSlots.setItem(0, combined);
            this.broadcastChanges();
            ci.cancel();
        }
    }
}
