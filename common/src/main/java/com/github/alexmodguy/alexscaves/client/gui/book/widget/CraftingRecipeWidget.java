package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.recipe.SpecialRecipeInGuideBook;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public class CraftingRecipeWidget extends BookWidget {

    @Expose
    @SerializedName("recipe_id")
    private String recipeId;
    @Expose
    private boolean sepia;

    @Expose(serialize = false, deserialize = false)
    private Recipe<?> recipe;

    private static final int GRID_TEXTURE_SIZE = 64;

    @Expose(serialize = false, deserialize = false)
    private boolean smelting = false;

    /**
     * One entry per grid cell, each holding every stack that cell can display; the widget cycles through a
     * cell's alternatives once a second, as the 1.21.1 widget did over {@code Ingredient#getItems()}.
     * Resolved once, when the recipe is first found: the resolution allocates, the draw must not.
     */
    @Expose(serialize = false, deserialize = false)
    private List<List<ItemStack>> ingredientCells = List.of();
    @Expose(serialize = false, deserialize = false)
    private ItemStack resultStack = ItemStack.EMPTY;
    @Expose(serialize = false, deserialize = false)
    private int gridWidth = 3;
    @Expose(serialize = false, deserialize = false)
    private boolean badRecipeId = false;

    private static final Identifier CRAFTING_GRID_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/book/crafting_grid.png");
    private static final Identifier SMELTING_GRID_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/book/smelting_grid.png");

    public CraftingRecipeWidget(int displayPage, String recipeId, boolean sepia, int x, int y, float scale) {
        super(displayPage, Type.CRAFTING_RECIPE, x, y, scale);
        this.recipeId = recipeId;
        this.sepia = sepia;
    }

    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (recipe == null && recipeId != null && !badRecipeId && level != null) {
            recipe = getRecipeByName(recipeId);
            if (recipe != null) {
                smelting = recipe instanceof AbstractCookingRecipe;
                resolveDisplayStacks(recipe, level);
            }
        }
        if (recipe == null) {
            return;
        }
        float itemScale = 16.0F;
        float playerTicks = minecraft.player == null ? 0 : minecraft.player.tickCount;

        poseStack.pushPose();
        poseStack.translate(getX(), getY(), 0);
        poseStack.scale(getScale(), getScale(), 1);

        // The grid background. submitCustomGeometry snapshots poseStack.last(), so the usual push/scale/pop
        // around the call still describes the quad correctly even though the draw itself is deferred.
        poseStack.pushPose();
        poseStack.scale(1.5F, 1.5F, 1);
        final float scaledU1 = 55 / (float) GRID_TEXTURE_SIZE;
        final float scaledV1 = 37 / (float) GRID_TEXTURE_SIZE;
        final float texWidth = 55 / 2F;
        final float texHeight = 37 / 2F;
        submitNodeCollector.submitCustomGeometry(poseStack,
                ACRenderTypes.getBookWidget(smelting ? SMELTING_GRID_TEXTURE : CRAFTING_GRID_TEXTURE, sepia),
                (pose, vertexConsumer) -> {
                    Matrix4f matrix4f = pose.pose();
                    vertexConsumer.addVertex(matrix4f, -texWidth, -texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(0, 0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                    vertexConsumer.addVertex(matrix4f, texWidth, -texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU1, 0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                    vertexConsumer.addVertex(matrix4f, texWidth, texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU1, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                    vertexConsumer.addVertex(matrix4f, -texWidth, texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(0, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                });
        poseStack.popPose();

        List<ItemStack> displayedStacks = new ArrayList<>(ingredientCells.size());
        for (List<ItemStack> cell : ingredientCells) {
            if (cell.isEmpty()) {
                displayedStacks.add(ItemStack.EMPTY);
            } else if (cell.size() > 1) {
                displayedStacks.add(cell.get((int) ((playerTicks / 20F) % cell.size())));
            } else {
                displayedStacks.add(cell.get(0));
            }
        }

        ItemStack result = resultStack;
        if (recipe instanceof SpecialRecipeInGuideBook special) {
            // A CustomRecipe has no RecipeDisplay of its own, so its result cannot come from the display data;
            // the guide-book hook derives it from whatever the input cells are showing this frame.
            NonNullList<ItemStack> shown = NonNullList.withSize(displayedStacks.size(), ItemStack.EMPTY);
            for (int i = 0; i < displayedStacks.size(); i++) {
                shown.set(i, displayedStacks.get(i));
            }
            result = special.getDisplayResultFor(shown);
        }

        if (smelting) {
            poseStack.pushPose();
            poseStack.translate(43, -15, 0);
            poseStack.scale(1.35F, 1.35F, 1);
            ItemWidget.renderItem(result, poseStack, submitNodeCollector, sepia, itemScale * 1.25F);
            poseStack.popPose();

            ItemStack stack = displayedStacks.isEmpty() ? ItemStack.EMPTY : displayedStacks.get(0);
            poseStack.pushPose();
            poseStack.translate(-27.5F, -12.5F, 0);
            ItemWidget.renderItem(stack, poseStack, submitNodeCollector, sepia, itemScale);
            poseStack.popPose();
        } else {
            poseStack.pushPose();
            poseStack.translate(57, 2, 0);
            poseStack.scale(1.35F, 1.35F, 1);
            ItemWidget.renderItem(result, poseStack, submitNodeCollector, sepia, itemScale * 1.25F);
            poseStack.popPose();

            for (int i = 0; i < displayedStacks.size(); i++) {
                ItemStack stack = displayedStacks.get(i);
                if (!stack.isEmpty()) {
                    int renderX = i % gridWidth;
                    int renderY = i / gridWidth;
                    poseStack.pushPose();
                    poseStack.translate(-33 + renderX * 18.75F, -18.5F + renderY * 19.5F, 0);
                    ItemWidget.renderItem(stack, poseStack, submitNodeCollector, sepia, itemScale);
                    poseStack.popPose();
                }
            }
        }
        poseStack.popPose();
    }

    /**
     * 26.2 took {@code Recipe#getResultItem}, {@code Recipe#getIngredients} and {@code ShapedRecipe#getWidth/getHeight}
     * away; what a recipe shows is now described by {@link RecipeDisplay} and its {@link SlotDisplay} slots, which is
     * also what resolves tags and item sets into the concrete stacks this widget cycles through.
     */
    private void resolveDisplayStacks(Recipe<?> recipe, Level level) {
        ContextMap context = SlotDisplayContext.fromLevel(level);
        List<RecipeDisplay> displays = recipe.display();
        RecipeDisplay display = displays.isEmpty() ? null : displays.get(0);
        List<SlotDisplay> cells = List.of();
        SlotDisplay result = SlotDisplay.Empty.INSTANCE;
        int width = 3;
        if (display instanceof ShapedCraftingRecipeDisplay shaped) {
            width = shaped.width();
            cells = shaped.ingredients();
            result = shaped.result();
        } else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
            cells = shapeless.ingredients();
            result = shapeless.result();
        } else if (display instanceof FurnaceRecipeDisplay furnace) {
            cells = List.of(furnace.ingredient());
            result = furnace.result();
        } else if (display != null) {
            result = display.result();
        }
        if (recipe instanceof SpecialRecipeInGuideBook special) {
            // Citadel's guide-book override, unchanged in intent: a CustomRecipe produces no RecipeDisplay,
            // so the grid it wants to advertise comes from the recipe itself and is always 3 wide.
            cells = special.getDisplayIngredients().stream().map(Ingredient::display).toList();
            width = 3;
        }
        List<List<ItemStack>> resolved = new ArrayList<>(cells.size());
        for (SlotDisplay cell : cells) {
            resolved.add(List.copyOf(cell.resolveForStacks(context)));
        }
        this.ingredientCells = List.copyOf(resolved);
        this.resultStack = result.resolveForFirstStack(context);
        this.gridWidth = Math.max(1, width);
    }

    // NOTE(26.2-render): a client cannot look a recipe up by Identifier in 26.2, and this widget is the only place
    // AC needs to. What ClientLevel#recipeAccess() returns is ClientPacketListener's ClientRecipeContainer, whose
    // whole RecipeAccess surface is propertySet(...) plus stonecutterRecipes() - no recipe bodies at all. The client
    // recipe book holds only the recipes the player has *unlocked*, as RecipeDisplayEntries keyed by an opaque,
    // server-assigned RecipeDisplayId that is never the recipe's Identifier. Only the server implements RecipeAccess
    // as a full RecipeManager (ServerLevel#recipeAccess()). So this resolves through the integrated server when
    // there is one - a read of a RecipeMap that is immutable after datapack load - and in singleplayer every book
    // recipe draws as before. Connected to a dedicated server there is nothing to read and the widget draws nothing.
    // Making the book show recipes in multiplayer needs AC to sync the ~79 book recipes itself (a mod packet plus a
    // client-side cache keyed by Identifier), which is new networking outside this file.
    private Recipe<?> getRecipeByName(String registryName) {
        try {
            RecipeManager manager = findRecipeManager();
            if (manager == null) {
                return null;
            }
            ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, Identifier.parse(registryName));
            Optional<RecipeHolder<?>> holder = manager.byKey(key);
            if (holder.isPresent()) {
                return holder.get().value();
            }
        } catch (Exception e) {
            // A malformed id can never start working; stop retrying it every frame.
            badRecipeId = true;
            e.printStackTrace();
        }
        return null;
    }

    private static RecipeManager findRecipeManager() {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        // Never true for a ClientLevel today, but it is the correct question to ask and costs nothing.
        if (level != null && level.recipeAccess() instanceof RecipeManager manager) {
            return manager;
        }
        MinecraftServer server = minecraft.getSingleplayerServer();
        return server == null ? null : server.getRecipeManager();
    }
}
