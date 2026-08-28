package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.gui.book.BookRecipeDisplay;
import com.github.alexmodguy.alexscaves.platform.Network;
import com.github.alexmodguy.alexscaves.platform.services.NetworkContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.Optional;

/**
 * "What does this recipe look like?" — the cave book asking the server to resolve one recipe by id.
 *
 * <p>A client cannot look a recipe up by {@link Identifier} in 26.2: {@code ClientLevel#recipeAccess()} exposes
 * only property sets and stonecutter recipes, and the client recipe book holds just the player's unlocked recipes
 * under opaque server-assigned display ids. Only the server has a real {@code RecipeManager}, so on a dedicated
 * server the book asks for what it needs and caches the reply ({@code BookRecipeCache}); in singleplayer the
 * widget reads the integrated server directly and never sends this.
 */
public class RequestBookRecipeMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestBookRecipeMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "request_book_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestBookRecipeMessage> CODEC =
            StreamCodec.composite(Identifier.STREAM_CODEC, RequestBookRecipeMessage::recipeId, RequestBookRecipeMessage::new);

    private final Identifier recipeId;

    public RequestBookRecipeMessage(Identifier recipeId) {
        this.recipeId = recipeId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public Identifier recipeId() {
        return recipeId;
    }

    public static void handle(RequestBookRecipeMessage message, NetworkContext context) {
        if (context.isClientbound() || !(context.player() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        context.enqueueWork(() -> {
            if (!(serverPlayer.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            RecipeManager manager = serverLevel.recipeAccess();
            ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, message.recipeId);
            Optional<RecipeHolder<?>> holder = manager.byKey(key);
            if (holder.isEmpty()) {
                return;
            }
            BookRecipeDisplay display = BookRecipeDisplay.resolve(holder.get().value(), serverLevel);
            Network.sendToPlayer(serverPlayer, new BookRecipeMessage(message.recipeId, display));
        });
    }
}
