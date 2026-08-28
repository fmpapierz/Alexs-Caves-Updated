package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidInteractions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fabric's hook for AC's fluid-meets-fluid conversions (acid/soda vs water/lava/each other).
 * {@code shouldSpreadLiquid} is where vanilla runs its own lava+water mixing, called from both
 * {@code onPlace} and {@code neighborChanged} on every LiquidBlock — including vanilla water/lava blocks,
 * which covers the reverse flow directions. NeoForge covers the same table via its FluidInteractionRegistry
 * ({@code NeoForgeFluids.postInit}), so this mixin is Fabric-only.
 */
@Mixin(LiquidBlock.class)
public class LiquidBlockMixin {

    @Inject(method = "shouldSpreadLiquid", at = @At("HEAD"), cancellable = true, require = 1)
    private void alexscaves$acFluidInteractions(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (ACFluidInteractions.tryInteraction(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
