package com.github.alexmodguy.alexscaves.compat.jei;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.CaveInfoItem;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public class SpelunkeryTableRecipeCategory implements IRecipeCategory<SpelunkeryTableRecipe> {
    private final IDrawable background;
    private final IDrawable icon;

    public SpelunkeryTableRecipeCategory(IGuiHelper guiHelper) {
        background = new SpelunkeryTableDrawable();
        icon = guiHelper.createDrawableItemStack(new ItemStack(ACBlockRegistry.SPELUNKERY_TABLE.get()));
    }

    @Override
    public RecipeType<SpelunkeryTableRecipe> getRecipeType() {
        return AlexsCavesPlugin.SPELUNKERY_TABLE_RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("alexscaves.container.spelunkery_table_translation");
    }

    // 26.2/JEI 30: getBackground() removed from IRecipeCategory; getWidth()/getHeight() are now mandatory.
    @Override
    public int getWidth() {
        return background.getWidth();
    }

    @Override
    public int getHeight() {
        return background.getHeight();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    // Same fix as NuclearFurnaceRecipeCategory#draw, and for the same reason: JEI 27 removed
    // IRecipeCategory#getBackground, so JEI no longer draws our panel and the category was rendering as
    // three floating slots on a bare background. guiGraphics is already translated to the recipe's origin.
    @Override
    public void draw(SpelunkeryTableRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics,
                     double mouseX, double mouseY) {
        background.draw(guiGraphics);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SpelunkeryTableRecipe recipe, IFocusGroup focuses) {
        // 26.2: Ingredient.of(ItemStack) removed; add the stack directly so subtype data is preserved.
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 6).addItemStack(CaveInfoItem.create(ACItemRegistry.CAVE_TABLET.get(), recipe.getBiomeResourceKey()));
        builder.addSlot(RecipeIngredientRole.INPUT, 34, 6).addIngredients(Ingredient.of(Items.PAPER));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 106, 6).addItemStack(CaveInfoItem.create(ACItemRegistry.CAVE_CODEX.get(), recipe.getBiomeResourceKey()));
    }

    @Override
    public boolean isHandled(SpelunkeryTableRecipe recipe) {
        return true;
    }
}

