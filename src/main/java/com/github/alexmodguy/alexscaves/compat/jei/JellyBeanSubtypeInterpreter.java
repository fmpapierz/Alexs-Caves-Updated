package com.github.alexmodguy.alexscaves.compat.jei;

import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

// 26.2/JEI 30: IIngredientSubtypeInterpreter -> ISubtypeInterpreter<T>; apply(...)->getSubtypeData(...) returning Object.
public class JellyBeanSubtypeInterpreter implements ISubtypeInterpreter<ItemStack> {
    public static final JellyBeanSubtypeInterpreter INSTANCE = new JellyBeanSubtypeInterpreter();

    private JellyBeanSubtypeInterpreter() {
    }

    @Override
    public Object getSubtypeData(ItemStack itemStack, UidContext context) {
        PotionContents potionContents = itemStack.get(DataComponents.POTION_CONTENTS);
        if (potionContents != null && potionContents.potion().isPresent()) {
            return potionContents.potion().get().getRegisteredName();
        }
        return "";
    }
}
