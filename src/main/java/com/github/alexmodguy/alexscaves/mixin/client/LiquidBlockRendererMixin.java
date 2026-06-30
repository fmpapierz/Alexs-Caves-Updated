package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 26.2: LiquidBlockRenderer was renamed to FluidRenderer and isFaceOccludedByNeighbor
// dropped its BlockGetter/BlockPos params, now (Direction, float, BlockState).
@Mixin(FluidRenderer.class)
public class LiquidBlockRendererMixin {

    @Inject(
            method = {"Lnet/minecraft/client/renderer/block/FluidRenderer;isFaceOccludedByNeighbor(Lnet/minecraft/core/Direction;FLnet/minecraft/world/level/block/state/BlockState;)Z"},
            remap = true,
            cancellable = true,
            at = @At(value = "TAIL")
    )
    private static void isFaceOccludedByNeighbor(Direction direction, float height, BlockState neighborState, CallbackInfoReturnable<Boolean> cir) {
        if (neighborState.is(ACBlockRegistry.DEPTH_GLASS.get())) {
            cir.setReturnValue(true);
        }
    }
}
