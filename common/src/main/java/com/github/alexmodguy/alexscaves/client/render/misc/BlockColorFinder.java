package com.github.alexmodguy.alexscaves.client.render.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nullable;

/**
 * A representative colour for a block, cached per block state string, used to tint AC's block-dust particles.
 *
 * <p>Colours are returned as opaque ARGB, which is what the 1.21.1 version already did (its fallback path went
 * through {@code java.awt.Color#getRGB}) and what the one live caller, {@code BigBlockDustParticle}, masks
 * back apart.</p>
 */
public class BlockColorFinder {

    public static final Object2IntMap<String> TEXTURES_TO_COLOR = new Object2IntOpenHashMap<>();

    public static int getBlockColor(BlockState blockState, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        String blockName = blockState.toString();
        int colorizer = -1;
        if (!blockState.is(ACBlockRegistry.BLOCK_OF_FROSTED_CHOCOLATE.get())) {
            try {
                colorizer = tintColor(blockState, level, pos);
            } catch (Exception e) {
                AlexsCaves.LOGGER.warn("Another mod did not use block colorizers correctly.");
            }
        }
        if (TEXTURES_TO_COLOR.containsKey(blockName)) {
            // A tinted block (grass, foliage, water, redstone) is position-dependent, so it must not be served
            // from the cache; everything else is, exactly as pre-26.2.
            return colorizer == -1 ? TEXTURES_TO_COLOR.getInt(blockName) : colorizer;
        }
        int color = colorizer == -1 ? untintedColor(blockState, level, pos) : colorizer;
        TEXTURES_TO_COLOR.put(blockName, color);
        return color;
    }

    /**
     * The 26.2 form of {@code Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0)}.
     *
     * <p>{@code BlockColors} no longer computes colours itself: it is a registry of {@link BlockTintSource}
     * per block, queried per tint layer, and the tint source does the computing. Layer 0 is the layer the
     * 1.21.1 call asked for. A block with no registered source returns -1 here for the same reason
     * {@code getColor} did -- that is the "no tint, fall back to the texture" signal the caller below keys
     * off.</p>
     */
    private static int tintColor(BlockState blockState, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        BlockTintSource tintSource = Minecraft.getInstance().getBlockColors().getTintSource(blockState, 0);
        if (tintSource == null) {
            return -1;
        }
        // colorInWorld is the position-aware form (biome grass/foliage/water); color(state) is its own fallback
        // for the no-level case, which the old getColor(state, null, null, 0) also tolerated.
        return level != null && pos != null ? tintSource.colorInWorld(blockState, level, pos) : tintSource.color(blockState);
    }

    /**
     * NOTE(26.2-render): this is an approximation, not the 1.21.1 behaviour. The original averaged the RGB of
     * every non-transparent pixel of the block model's particle sprite. In 26.2 that is not reachable from
     * common code: the sprite itself still is
     * ({@code Minecraft.getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite()} replaces
     * {@code BlockRenderDispatcher#getBlockModelShaper().getBlockModel(state).getParticleIcon()}), but its
     * pixels are not. {@code TextureAtlasSprite#getPixelRGBA} was never vanilla -- it was a Forge extension --
     * and vanilla's own {@code SpriteContents} keeps its {@code NativeImage} private, exposing only
     * {@code isTransparent(frame, x, y)} and the whole-sprite {@code computeTransparency}; the pixels live on
     * the GPU atlas by the time anything asks. Reaching them would need an accessor mixin onto
     * {@code SpriteContents#originalImage} on both loaders, which is a bigger change than this file.
     *
     * <p>{@link MapColor} is the closest thing vanilla offers to "the average colour of this block": it is the
     * colour the block paints on a filled map, declared per block. It is flat rather than a true texture
     * average -- every stone variant reports the same grey -- but it is per-block, plausible, and always
     * defined. {@code MapColor.NONE} (air, glass, and anything that paints nothing on a map) has a colour of
     * 0, i.e. black, which would read as a black dust puff; those fall back to white, the pre-26.2 default for
     * a failed lookup.</p>
     */
    private static int untintedColor(BlockState blockState, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return 0XFFFFFF;
        }
        MapColor mapColor = blockState.getMapColor(level, pos);
        return mapColor == null || mapColor == MapColor.NONE ? 0XFFFFFF : ARGB.opaque(mapColor.col);
    }
}
