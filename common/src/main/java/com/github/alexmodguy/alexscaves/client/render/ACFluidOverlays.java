package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;

import javax.annotation.Nullable;

/**
 * The screen tint applied while the camera is submerged in one of AC's fluids — vanilla's underwater overlay,
 * but for acid and purple soda.
 *
 * <p>Neither loader offers a hook for this in 26.2: {@code IClientFluidTypeExtensions.getRenderOverlayTexture}
 * still exists on NeoForge, but nothing calls {@code renderOverlay} any more, so the fluid overlay is drawn by a
 * shared mixin into {@code ScreenEffectRenderer} instead.
 */
public final class ACFluidOverlays {

    public static final Identifier ACID_OVERLAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/misc/under_acid.png");
    public static final Identifier PURPLE_SODA_OVERLAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/misc/under_purple_soda.png");

    private ACFluidOverlays() {
    }

    /**
     * The overlay for the fluid the player's eyes are inside, or null for anything else. Tests the fluid's actual
     * surface height rather than just the block at eye level, so the tint appears only once the eyes go under.
     */
    @Nullable
    public static Identifier getOverlayTexture(@Nullable Player player) {
        if (player == null) {
            return null;
        }
        double eyeY = player.getEyeY();
        BlockPos eyePos = BlockPos.containing(player.getX(), eyeY, player.getZ());
        FluidState fluidState = player.level().getFluidState(eyePos);
        if (fluidState.isEmpty()) {
            return null;
        }
        if (eyeY >= eyePos.getY() + fluidState.getHeight(player.level(), eyePos)) {
            return null;
        }
        if (ACFluidRegistry.isAcid(fluidState)) {
            return ACID_OVERLAY;
        }
        if (ACFluidRegistry.isPurpleSoda(fluidState)) {
            return PURPLE_SODA_OVERLAY;
        }
        return null;
    }
}
