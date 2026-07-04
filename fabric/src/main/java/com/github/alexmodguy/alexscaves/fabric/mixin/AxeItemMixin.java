package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.server.block.ICustomStrippable;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Fabric wiring for {@link ICustomStrippable}: intercepts the vanilla axe-strip lookup so Alex's
 * Caves blocks with a custom strip result (candy canes, thornwood/pewen logs) strip correctly.
 * The NeoForge side does the same via {@code BlockToolModificationEvent}.
 */
@Mixin(AxeItem.class)
public class AxeItemMixin {

    @Inject(method = "getStripped", at = @At("HEAD"), cancellable = true)
    private void alexscaves$customStrip(BlockState state, CallbackInfoReturnable<Optional<BlockState>> cir) {
        if (state.getBlock() instanceof ICustomStrippable strippable) {
            // AC strip results depend only on the block + its state, not the use context.
            BlockState stripped = strippable.getAxeStrippedState(state, null);
            if (stripped != null) {
                cir.setReturnValue(Optional.of(stripped));
            }
        }
    }
}
