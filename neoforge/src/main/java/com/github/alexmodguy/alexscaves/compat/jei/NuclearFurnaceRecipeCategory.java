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
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

// 26.2: the client never holds bare Recipe objects any more - everything arrives as RecipeHolder. Typing the
// category on RecipeHolder also makes IRecipeCategory#getIdentifier and the default #getCodec work (both
// special-case RecipeHolder), which fixes bookmarking and the recipe id in advanced tooltips.
public class NuclearFurnaceRecipeCategory implements IRecipeCategory<RecipeHolder<AbstractCookingRecipe>> {
    private final IDrawable background;
    private final IDrawable icon;

    public NuclearFurnaceRecipeCategory(IGuiHelper guiHelper) {

        background = new NuclearFurnaceDrawable();
        icon = guiHelper.createDrawableItemStack(new ItemStack(ACBlockRegistry.NUCLEAR_FURNACE_COMPONENT.get()));
    }

    @Override
    public IRecipeHolderType<AbstractCookingRecipe> getRecipeType() {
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
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<AbstractCookingRecipe> recipeHolder, IFocusGroup focuses) {
        AbstractCookingRecipe recipe = recipeHolder.value();
        // 26.2: Ingredient.of(TagKey) removed; resolve the tag to a HolderSet via the item registry.
        builder.addSlot(RecipeIngredientRole.INPUT, 62, 38).add(Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ACTagRegistry.NUCLEAR_FURNACE_RODS)));
        builder.addSlot(RecipeIngredientRole.INPUT, 32, 38).add(Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ACTagRegistry.NUCLEAR_FURNACE_BARRELS)));
        // 26.2: AbstractCookingRecipe.getIngredients() removed -> input() returns the single Ingredient.
        builder.addSlot(RecipeIngredientRole.INPUT, 62, 2).add(recipe.input());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 32, 2).add(new ItemStack(ACBlockRegistry.WASTE_DRUM.get()));
        // 26.2: SingleItemRecipe.result() is protected and Recipe#getResultItem(RegistryAccess) is gone. The result
        // is reachable through the recipe's display - AbstractCookingRecipe#display() always yields exactly one
        // FurnaceRecipeDisplay whose result() is a SlotDisplay - and JEI accepts a SlotDisplay directly.
        // This is the same path JEI's own AbstractCookingCategory uses.
        builder.addSlot(RecipeIngredientRole.OUTPUT, 122, 20).add(resultDisplay(recipe));
    }

    private static SlotDisplay resultDisplay(AbstractCookingRecipe recipe) {
        for (RecipeDisplay display : recipe.display()) {
            if (display instanceof FurnaceRecipeDisplay furnaceRecipeDisplay) {
                return furnaceRecipeDisplay.result();
            }
        }
        return SlotDisplay.Empty.INSTANCE;
    }

    // 26.2: GuiGraphics -> GuiGraphicsExtractor; drawString -> text
    @Override
    public void draw(RecipeHolder<AbstractCookingRecipe> recipeHolder, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        // JEI 27 removed IRecipeCategory#getBackground, so JEI no longer draws our furnace panel for us; the
        // IDrawable javadoc points at draw() as the replacement. Without this the category renders on bare
        // background with only floating slots. guiGraphics is already translated to the recipe's origin.
        background.draw(guiGraphics);
        drawExperience(recipeHolder.value(), guiGraphics, 0);
        drawCookTime(recipeHolder.value(), guiGraphics, 50);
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
    public boolean isHandled(RecipeHolder<AbstractCookingRecipe> recipeHolder) {
        return true;
    }
}
