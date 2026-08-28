package com.github.alexmodguy.alexscaves.client.gui.book;

import com.github.alexmodguy.alexscaves.citadel.recipe.SpecialRecipeInGuideBook;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything the cave book's crafting widget needs to draw one recipe, resolved away from the {@link Recipe} it
 * came from: the grid cells (each holding every stack that cell can show, which the widget cycles through once a
 * second) and the results (normally one, but a {@link SpecialRecipeInGuideBook} derives its result from whatever
 * the cells are showing, so one per step of the cycle).
 *
 * <p>Resolving it needs a {@code RecipeManager}, which only the server has in 26.2 — hence the stream codec: a
 * client on a dedicated server asks for this over the network instead ({@code RequestBookRecipeMessage}).
 */
public record BookRecipeDisplay(boolean smelting, int gridWidth, List<List<ItemStack>> ingredientCells, List<ItemStack> results) {

    /** Cells and results are tiny (a 3x3 grid of at most a few dozen alternatives); the caps only bound a bad packet. */
    private static final int MAX_CELLS = 64;
    private static final int MAX_ALTERNATIVES = 256;

    private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACK_LIST_STREAM_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ALTERNATIVES));

    public static final StreamCodec<RegistryFriendlyByteBuf, BookRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BookRecipeDisplay::smelting,
            ByteBufCodecs.VAR_INT, BookRecipeDisplay::gridWidth,
            STACK_LIST_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_CELLS)), BookRecipeDisplay::ingredientCells,
            STACK_LIST_STREAM_CODEC, BookRecipeDisplay::results,
            BookRecipeDisplay::new);

    /**
     * 26.2 took {@code Recipe#getResultItem}, {@code Recipe#getIngredients} and {@code ShapedRecipe#getWidth/getHeight}
     * away; what a recipe shows is now described by {@link RecipeDisplay} and its {@link SlotDisplay} slots, which is
     * also what resolves tags and item sets into the concrete stacks the widget cycles through.
     */
    public static BookRecipeDisplay resolve(Recipe<?> recipe, Level level) {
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
        SpecialRecipeInGuideBook special = recipe instanceof SpecialRecipeInGuideBook s ? s : null;
        if (special != null) {
            // Citadel's guide-book override, unchanged in intent: a CustomRecipe produces no RecipeDisplay,
            // so the grid it wants to advertise comes from the recipe itself and is always 3 wide.
            cells = special.getDisplayIngredients().stream().map(Ingredient::display).toList();
            width = 3;
        }
        List<List<ItemStack>> resolvedCells = new ArrayList<>(cells.size());
        for (SlotDisplay cell : cells) {
            resolvedCells.add(List.copyOf(cell.resolveForStacks(context)));
        }
        return new BookRecipeDisplay(recipe instanceof AbstractCookingRecipe, Math.max(1, width),
                List.copyOf(resolvedCells), resolveResults(special, resolvedCells, result, context));
    }

    /**
     * One result per step of the cell cycle. A plain recipe has a fixed result, so that is a single-element list;
     * a special recipe recomputes its result from the stacks on show, so the list runs one full cycle of them
     * (all cells advance on the same tick counter, so the combination shown at step {@code i} is fixed).
     */
    private static List<ItemStack> resolveResults(SpecialRecipeInGuideBook special, List<List<ItemStack>> cells,
                                                  SlotDisplay result, ContextMap context) {
        if (special == null) {
            return List.of(result.resolveForFirstStack(context));
        }
        long fullCycle = 1L;
        for (List<ItemStack> cell : cells) {
            fullCycle = lcm(fullCycle, Math.max(1, cell.size()));
            if (fullCycle > MAX_ALTERNATIVES) {
                break;
            }
        }
        // A pathological set of cell sizes must not blow the packet up; such a recipe just advertises the first
        // combination's result for every step, exactly as a non-special recipe would.
        int cycle = fullCycle > MAX_ALTERNATIVES ? 1 : (int) fullCycle;
        List<ItemStack> results = new ArrayList<>(cycle);
        for (int step = 0; step < cycle; step++) {
            NonNullList<ItemStack> shown = NonNullList.withSize(cells.size(), ItemStack.EMPTY);
            for (int i = 0; i < cells.size(); i++) {
                List<ItemStack> cell = cells.get(i);
                shown.set(i, cell.isEmpty() ? ItemStack.EMPTY : cell.get(step % cell.size()));
            }
            results.add(special.getDisplayResultFor(shown));
        }
        return List.copyOf(results);
    }

    private static long lcm(long a, long b) {
        return a / gcd(a, b) * b;
    }

    private static long gcd(long a, long b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
