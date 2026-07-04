package com.github.alexmodguy.alexscaves.compat.jei;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.blockentity.NuclearFurnaceBlockEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

public class NuclearFurnaceRecipeCategory implements IRecipeCategory<AbstractCookingRecipe> {
    private final IDrawable background;
    private final IDrawable icon;

    public NuclearFurnaceRecipeCategory(IGuiHelper guiHelper) {

        background = new NuclearFurnaceDrawable();
        icon = guiHelper.createDrawableItemStack(new ItemStack(ACBlockRegistry.NUCLEAR_FURNACE_COMPONENT.get()));
    }

    @Override
    public RecipeType<AbstractCookingRecipe> getRecipeType() {
        return AlexsCavesPlugin.NUCLEAR_FURNACE_RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("alexscaves.container.nuclear_furnace_blasting");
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

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AbstractCookingRecipe recipe, IFocusGroup focuses) {
        // 26.2: Ingredient.of(TagKey) removed; resolve the tag to a HolderSet via the item registry.
        builder.addSlot(RecipeIngredientRole.INPUT, 62, 38).addIngredients(Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ACTagRegistry.NUCLEAR_FURNACE_RODS)));
        builder.addSlot(RecipeIngredientRole.INPUT, 32, 38).addIngredients(Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ACTagRegistry.NUCLEAR_FURNACE_BARRELS)));
        // 26.2: AbstractCookingRecipe.getIngredients() removed -> input() returns the single Ingredient.
        builder.addSlot(RecipeIngredientRole.INPUT, 62, 2).addIngredients(recipe.input());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 32, 2).addItemStack(new ItemStack(ACBlockRegistry.WASTE_DRUM.get()));
        // TODO(jei): result item no longer publicly accessible (SingleItemRecipe.result() is protected,
        // getResultItem(RegistryAccess) removed in 26.2). Output slot left empty until the recipe-display path is wired up.
        builder.addSlot(RecipeIngredientRole.OUTPUT, 122, 20).addItemStack(getResultItem(recipe));
    }

    // 26.2: GuiGraphics -> GuiGraphicsExtractor; drawString -> text
    @Override
    public void draw(AbstractCookingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        drawExperience(recipe, guiGraphics, 0);
        drawCookTime(recipe, guiGraphics, 50);
    }

    protected void drawExperience(AbstractCookingRecipe recipe, GuiGraphicsExtractor guiGraphics, int y) {
        float experience = recipe.experience();
        if (experience > 0) {
            Component experienceString = Component.translatable("gui.jei.category.smelting.experience", experience);
            Minecraft minecraft = Minecraft.getInstance();
            Font fontRenderer = minecraft.font;
            int stringWidth = fontRenderer.width(experienceString);
            guiGraphics.text(fontRenderer, experienceString, getWidth() - stringWidth, y, 0xFF808080, false);
        }
    }

    protected void drawCookTime(AbstractCookingRecipe recipe, GuiGraphicsExtractor guiGraphics, int y) {
        int cookTime = (int) Math.ceil(recipe.cookingTime() * NuclearFurnaceBlockEntity.getSpeedReduction());
        if (cookTime > 0) {
            int cookTimeSeconds = cookTime / 20;
            Component timeString = Component.translatable("gui.jei.category.smelting.time.seconds", cookTimeSeconds);
            Minecraft minecraft = Minecraft.getInstance();
            Font fontRenderer = minecraft.font;
            int stringWidth = fontRenderer.width(timeString);
            guiGraphics.text(fontRenderer, timeString, getWidth() - stringWidth, y, 0xFF808080, false);
        }
    }



    @Override
    public boolean isHandled(AbstractCookingRecipe recipe) {
        return true;
    }

    // TODO(jei): Recipe#getResultItem(RegistryAccess) was removed in 26.2 and SingleItemRecipe.result() is protected.
    // Returning EMPTY keeps JEI compiling/running; wire up the proper result via the RecipeDisplay path later.
    public static ItemStack getResultItem(Recipe<?> recipe) {
        return ItemStack.EMPTY;
    }

}

