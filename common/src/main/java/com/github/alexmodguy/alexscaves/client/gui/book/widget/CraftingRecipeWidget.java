package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.gui.book.BookRecipeCache;
import com.github.alexmodguy.alexscaves.client.gui.book.BookRecipeDisplay;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.platform.Network;
import com.github.alexmodguy.alexscaves.server.message.RequestBookRecipeMessage;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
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

    private static final int GRID_TEXTURE_SIZE = 64;

    /**
     * The resolved recipe: the grid cells (each holding every stack that cell can display, cycled through once a
     * second as the 1.21.1 widget did over {@code Ingredient#getItems()}) and its result(s). Resolved once, when
     * the recipe is first found: the resolution allocates, the draw must not.
     */
    @Expose(serialize = false, deserialize = false)
    private BookRecipeDisplay display;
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
        if (display == null && recipeId != null && !badRecipeId && level != null) {
            resolve(minecraft, level);
        }
        if (display == null) {
            return;
        }
        float itemScale = 16.0F;
        int cycle = minecraft.player == null ? 0 : Math.max(0, minecraft.player.tickCount) / 20;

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
                ACRenderTypes.getBookWidget(display.smelting() ? SMELTING_GRID_TEXTURE : CRAFTING_GRID_TEXTURE, sepia),
                (pose, vertexConsumer) -> {
                    Matrix4f matrix4f = pose.pose();
                    vertexConsumer.addVertex(matrix4f, -texWidth, -texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(0, 0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                    vertexConsumer.addVertex(matrix4f, texWidth, -texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU1, 0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                    vertexConsumer.addVertex(matrix4f, texWidth, texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU1, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                    vertexConsumer.addVertex(matrix4f, -texWidth, texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(0, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
                });
        poseStack.popPose();

        List<List<ItemStack>> cells = display.ingredientCells();
        List<ItemStack> displayedStacks = new ArrayList<>(cells.size());
        for (List<ItemStack> cell : cells) {
            displayedStacks.add(cell.isEmpty() ? ItemStack.EMPTY : cell.get(cycle % cell.size()));
        }

        // One result per step of the same cycle, so a recipe whose output follows its ingredients (the cave map)
        // keeps changing in step with the cell it is derived from.
        List<ItemStack> results = display.results();
        ItemStack result = results.isEmpty() ? ItemStack.EMPTY : results.get(cycle % results.size());

        if (display.smelting()) {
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

            int gridWidth = display.gridWidth();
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
     * Finds the recipe's display. A client cannot look a recipe up by {@link Identifier} in 26.2 — what
     * {@code ClientLevel#recipeAccess()} returns is a {@code ClientRecipeContainer} with no recipe bodies at all,
     * and the client recipe book only holds the player's unlocked recipes under opaque server-assigned ids — so
     * this reads the integrated server's {@code RecipeManager} when there is one (a read of a map that is
     * immutable after datapack load) and otherwise asks the server for it once, drawing nothing until the reply
     * lands.
     */
    private void resolve(Minecraft minecraft, Level level) {
        Identifier id;
        try {
            id = Identifier.parse(recipeId);
        } catch (RuntimeException malformed) {
            // A malformed id can never start working; stop retrying it every frame.
            badRecipeId = true;
            AlexsCaves.LOGGER.error("Cave book page references a malformed recipe id: {}", recipeId, malformed);
            return;
        }
        Recipe<?> local = findLocally(minecraft, level, id);
        if (local != null) {
            display = BookRecipeDisplay.resolve(local, level);
            return;
        }
        BookRecipeCache.beginSession(minecraft.getConnection());
        BookRecipeDisplay cached = BookRecipeCache.get(id);
        if (cached != null) {
            display = cached;
        } else if (BookRecipeCache.markRequested(id)) {
            Network.sendToServer(new RequestBookRecipeMessage(id));
        }
    }

    private static Recipe<?> findLocally(Minecraft minecraft, Level level, Identifier id) {
        // Never true for a ClientLevel today, but it is the correct question to ask and costs nothing.
        RecipeManager manager = level.recipeAccess() instanceof RecipeManager clientManager ? clientManager : null;
        if (manager == null) {
            MinecraftServer server = minecraft.getSingleplayerServer();
            manager = server == null ? null : server.getRecipeManager();
        }
        if (manager == null) {
            return null;
        }
        Optional<RecipeHolder<?>> holder = manager.byKey(ResourceKey.create(Registries.RECIPE, id));
        return holder.map(RecipeHolder::value).orElse(null);
    }
}
