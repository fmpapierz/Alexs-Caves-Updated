package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.*;

public class CraftingRecipeWidget extends BookWidget {

    @Expose
    @SerializedName("recipe_id")
    private String recipeId;
    @Expose
    private boolean sepia;

    @Expose(serialize = false, deserialize = false)
    private Recipe recipe;

    private static final int GRID_TEXTURE_SIZE = 64;

    @Expose(serialize = false, deserialize = false)
    private boolean smelting = false;

    private static final Identifier CRAFTING_GRID_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/book/crafting_grid.png");
    private static final Identifier SMELTING_GRID_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/book/smelting_grid.png");

    public CraftingRecipeWidget(int displayPage, String recipeId, boolean sepia, int x, int y, float scale) {
        super(displayPage, Type.CRAFTING_RECIPE, x, y, scale);
        this.recipeId = recipeId;
        this.sepia = sepia;
    }

    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if (recipe == null && recipeId != null) {
            recipe = getRecipeByName(recipeId);
            if(recipe instanceof AbstractCookingRecipe){
                smelting = true;
            }
        }
        // TODO(26.2-render): full recipe-grid draw + item rendering rewrite required for 26.2.
        //  - MultiBufferSource/VertexConsumer quad path removed: submit the grid texture
        //    (smelting ? SMELTING_GRID_TEXTURE : CRAFTING_GRID_TEXTURE via ACRenderTypes.getBookWidget(..., sepia))
        //    as a 55x37 quad on a 64px atlas through SubmitNodeCollector, scaled by getScale()*1.5.
        //  - Recipe API changed: Recipe#getResultItem(RegistryAccess), Recipe#getIngredients(), Ingredient#getItems()/#isEmpty()
        //    and ShapedRecipe#getWidth/getHeight are gone/reshaped in 1.21.x; result/display ingredients now come from
        //    Recipe#display() / RecipeDisplay placement info. Citadel's SpecialRecipeInGuideBook#getDisplayIngredients path
        //    also needs re-confirming. Re-derive the result stack + the (animated, cycling) ingredient stacks per grid cell.
        //  - Item draw delegated to ItemWidget.renderItem(stack, poseStack, submitNodeCollector, sepia, scale) (also stubbed).
        //    Layout preserved in git: result at (57,2)/(43,-15 smelting) scaled 1.35; inputs at -33+col*18.75, -18.5+row*19.5.
    }

    // TODO(26.2-render): Minecraft#level no longer exposes getRecipeManager(); recipes are accessed via Level#recipeAccess()
    // (RecipeAccess) and RecipeManager#byKey now takes a ResourceKey<Recipe<?>>, not an Identifier. On the client the full
    // recipe set may not be queryable the same way — re-derive via the client recipe book / RecipeAccess. Stubbed for COMPILE-FIRST.
    private Recipe getRecipeByName(String registryName) {
        return null;
    }
}
