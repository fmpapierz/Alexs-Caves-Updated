package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.server.block.LecternBooks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets Alex's Caves' own books (see {@link LecternBooks}) be read off a plain vanilla lectern. 1.20.1 got this from
 * Citadel's separate lectern block; 26.2 vanilla already accepts any item in {@code minecraft:lectern_books}, which
 * the cave book is now in, so the only thing missing is the interaction: without this the lectern would open the
 * vanilla page-turning menu for a book that has no written pages. Taking the book back is unchanged from Citadel's
 * lectern — break the lectern and it pops out.
 */
@Mixin(LecternBlock.class)
public class LecternBlockMixin {

    @Inject(
            method = "useWithoutItem(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"),
            cancellable = true,
            require = 1
    )
    private void ac_readAlexsCavesBook(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        if (!state.getValue(LecternBlock.HAS_BOOK) || !(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern)) {
            return;
        }
        ItemStack book = lectern.getBook();
        if (!LecternBooks.isLecternBook(book)) {
            return;
        }
        if (level.isClientSide()) {
            if (!player.getCooldowns().isOnCooldown(book)) {
                AlexsCaves.PROXY.openBookGUI(book);
            }
            cir.setReturnValue(InteractionResult.SUCCESS);
        } else {
            cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
        }
    }
}
