package com.github.alexmodguy.alexscaves.citadel.server.block;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Vendored Citadel lectern-book registry. Citadel shipped its own lectern block for these; here the books sit on
 * the <em>vanilla</em> lectern instead — {@code alexscaves:cave_book} is in the {@code minecraft:lectern_books}
 * item tag, so vanilla accepts and pops it, and {@code LecternBlockMixin} opens the book's own screen rather than
 * the vanilla lectern menu. The colours are what {@code LecternRendererMixin} tints the two book layers with.
 */
public class LecternBooks {

    public static final Map<Identifier, BookData> BOOKS = new HashMap<>();

    /** The colours vanilla lecterns keep for books nobody registered here. */
    public static final BookData DEFAULT = new BookData(0XC58439, 0XF4E9BF);

    public static void put(Identifier bookId, BookData data) {
        BOOKS.put(bookId, data);
    }

    public static boolean isLecternBook(ItemStack stack) {
        return !stack.isEmpty() && BOOKS.containsKey(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static BookData get(ItemStack stack) {
        return stack.isEmpty() ? DEFAULT : BOOKS.getOrDefault(BuiltInRegistries.ITEM.getKey(stack.getItem()), DEFAULT);
    }

    public static class BookData {
        private final int bindingColor;
        private final int pageColor;

        public BookData(int bindingColor, int pageColor) {
            this.bindingColor = bindingColor;
            this.pageColor = pageColor;
        }

        public int getBindingColor() {
            return bindingColor;
        }

        public int getPageColor() {
            return pageColor;
        }
    }
}
