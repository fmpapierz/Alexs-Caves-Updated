package com.github.alexmodguy.alexscaves.client.render.block;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.FrostedChocolateBlock;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * AC's block tints -- the swirled frosting colour shared by the block of frosted chocolate and the block of
 * frosting.
 *
 * <p><b>Block tints did NOT go data-driven in 26.2, unlike item tints.</b> {@link net.minecraft.client.color.block.BlockColors}
 * is still a code-side map from a block to a {@code List<BlockTintSource>} whose INDEX is the model's
 * {@code tintindex}, so there is no id, no MapCodec and no JSON half: both of AC's block models already carry
 * {@code "tintindex": 0} on every tinted face and the one-element list below is what those faces resolve to.
 * That is the 26.2 spelling of the 1.21.1 lambda {@code colorIn != 0 ? -1 : calculateFrostingColor(pos)} --
 * "layer 0 is frosting, every other layer is untinted" is now expressed by the list having one element.</p>
 *
 * <p>Because there is no shared data type, each loader needs its own registration call, and this class exists so
 * that the tint ITSELF is still written once: NeoForge hands over {@code RegisterColorHandlersEvent.BlockTintSources},
 * Fabric hands over {@code BlockColorRegistry} from fabric-rendering-v1. Both sinks are literally
 * {@code (List<BlockTintSource>, Block...)}, so {@link #register} takes either as a method reference.</p>
 *
 * <p>Implementing a vanilla INTERFACE from {@code :common} is normally forbidden here, because Fabric's API adds
 * methods to some of them and the result compiles on NeoForge and fails on Fabric. Checked before writing this,
 * the same way {@code ACItemTintSources} was: fabric-api 26.2 declares no injected interfaces at all, so
 * {@link BlockTintSource} is exactly the three-default-method vanilla interface on both loaders.</p>
 */
public final class ACBlockTintSources {

    private ACBlockTintSources() {
    }

    /**
     * Hands the loader's registration sink AC's one tint list: {@code event::register} on NeoForge,
     * {@code BlockColorRegistry::register} on Fabric. Fabric's registry queues anything registered before
     * {@code BlockColors.createDefault} runs and replays it, so entrypoint ordering does not matter there.
     */
    public static void register(BiConsumer<List<BlockTintSource>, Block[]> out) {
        out.accept(List.of(FROSTING), new Block[]{
                ACBlockRegistry.BLOCK_OF_FROSTED_CHOCOLATE.get(),
                ACBlockRegistry.BLOCK_OF_FROSTING.get()});
    }

    /**
     * The swirled frosting colour, sampled from a Voronoi field at the block's position.
     *
     * <p>26.2 multiplies the tint into the quad colour with {@link ARGB#multiply}, which multiplies the ALPHA
     * channel too -- and {@code calculateFrostingColor} returns a bare RGB, so without {@link ARGB#opaque} the
     * tint would erase the face rather than colour it. Same trap as the item tints and the siren light's lens.</p>
     */
    public static final BlockTintSource FROSTING = new BlockTintSource() {
        @Override
        public int color(BlockState state) {
            // No position -- matches the null-BlockPos branch of the helper, i.e. plain white. This is what the
            // inventory/held block model resolves to, which is also what 1.21.1 showed there.
            return ARGB.opaque(FrostedChocolateBlock.calculateFrostingColor(null));
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return ARGB.opaque(FrostedChocolateBlock.calculateFrostingColor(pos));
        }
    };
}
