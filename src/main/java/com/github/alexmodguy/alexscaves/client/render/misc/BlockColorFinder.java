package com.github.alexmodguy.alexscaves.client.render.misc;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class BlockColorFinder {

    public static final Object2IntMap<String> TEXTURES_TO_COLOR = new Object2IntOpenHashMap<>();

    public static int getBlockColor(BlockState blockState, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        String blockName = blockState.toString();
        if (TEXTURES_TO_COLOR.containsKey(blockName)) {
            return TEXTURES_TO_COLOR.getInt(blockName);
        }
        // TODO(26.2-render): recompute the block colour. In 1.21.1 this used
        // Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0) (BlockColors#getColor was removed in
        // 26.2 in favour of BlockTintSource/BlockTintCache) and, as a fallback, averaged the block's particle texture
        // pixels (BlockRenderDispatcher#getBlockModelShaper and TextureAtlasSprite#getPixelRGBA are gone; particle
        // material is now BlockStateModelSet#getParticleMaterial and pixel access moved off SpriteContents). Until those
        // are ported, return white so the cache stays populated with a sane default.
        int color = 0XFFFFFF;
        TEXTURES_TO_COLOR.put(blockName, color);
        return color;
    }
}
