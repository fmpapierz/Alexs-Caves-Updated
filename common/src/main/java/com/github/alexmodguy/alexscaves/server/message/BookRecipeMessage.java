package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.gui.book.BookRecipeCache;
import com.github.alexmodguy.alexscaves.client.gui.book.BookRecipeDisplay;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The server's answer to {@link RequestBookRecipeMessage}: one recipe, resolved into the stacks the book draws. */
public class BookRecipeMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<BookRecipeMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "book_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BookRecipeMessage> CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, BookRecipeMessage::recipeId,
            BookRecipeDisplay.STREAM_CODEC, BookRecipeMessage::display,
            BookRecipeMessage::new);

    private final Identifier recipeId;
    private final BookRecipeDisplay display;

    public BookRecipeMessage(Identifier recipeId, BookRecipeDisplay display) {
        this.recipeId = recipeId;
        this.display = display;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public Identifier recipeId() {
        return recipeId;
    }

    public BookRecipeDisplay display() {
        return display;
    }

    public static void handle(BookRecipeMessage message, NetworkContext context) {
        if (!context.isClientbound()) {
            return;
        }
        context.enqueueWork(() -> BookRecipeCache.accept(message.recipeId, message.display));
    }
}
