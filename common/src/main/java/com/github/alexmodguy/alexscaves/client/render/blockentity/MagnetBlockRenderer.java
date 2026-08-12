package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.server.block.MagnetBlock;
import com.github.alexmodguy.alexscaves.server.block.blockentity.MagnetBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * The magnet draws two unrelated things:
 * <ul>
 *   <li><b>The magnet itself, but only while POWERED.</b> {@code powered=true} maps to
 *       {@code alexscaves:block/active_magnet} in both magnet blockstates
 *       ({@code assets/alexscaves/blockstates/scarlet_magnet.json:9-14},
 *       {@code azure_magnet.json:9-14}), and {@code models/block/active_magnet.json} has NO {@code elements} --
 *       it is an empty model that bakes to zero quads. So the chunk mesh contributes nothing for a powered
 *       magnet and this renderer IS the whole visual: it re-draws the {@code powered=false} variant with a small
 *       per-tick jitter, which is what makes an energised magnet visibly buzz in place. With the port left as a
 *       stub, a powered magnet was completely invisible (unpowered ones still drew, from the chunk mesh).</li>
 *   <li><b>The range box.</b> While the client player holds a neodymium ingot, the block entity fades
 *       {@code rangeVisuality} in (MagnetBlockEntity.java:57-65) and the magnet's pull volume is outlined; if the
 *       held ingot would actually extend/retract the range, a second, fainter box previews the new size.</li>
 * </ul>
 * Porting notes beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit} split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick, no Level -- so the
 *       jitter phase, both outline shapes, the colour flag and the fade are all extracted up front onto
 *       {@link MagnetRenderState}. The held-item checks in particular need the player and the block entity
 *       together, so they cannot be deferred to submit.</li>
 *   <li>{@code BlockRenderDispatcher#renderSingleBlock} is gone. The 26.2 equivalent for "draw one block state
 *       at the current pose" is {@code SubmitNodeCollector#submitMovingBlock} via a
 *       {@link MovingBlockRenderState} (see {@code PistonHeadRenderer}, and {@code CrushedBlockRenderer} in this
 *       mod). {@code MovingBlockFeatureRenderer} builds its {@code ModelBlockRenderer} with {@code cull=false}
 *       (MovingBlockFeatureRenderer.java:30), so every face is drawn exactly as {@code renderSingleBlock} did,
 *       and because {@code MagnetBlock} declares {@code lightLevel(3)} the AO branch is skipped
 *       (ModelBlockRenderer.java:60) -- it takes the flat-lit path, again as before. The old call passed
 *       {@code combinedLightIn}, which for this block was full-bright anyway: {@code MagnetBlock} sets
 *       {@code emissiveRendering(state -> true)} (MagnetBlock.java:82) and
 *       {@code LightCoordsUtil#getLightCoords} short-circuits emissive states to 15728880
 *       (LightCoordsUtil.java:101-103). So the lighting is unchanged too.</li>
 *   <li>{@code LevelRenderer.renderLineBox} is gone (it took a VertexConsumer). The replacement is
 *       {@code SubmitNodeCollector#submitShapeOutline}, which walks {@code VoxelShape#forAllEdges} and emits the
 *       same 12 line segments (ShapeOutlineFeatureRenderer.java:26-30). It wants a VoxelShape and an ARGB int
 *       instead of an AABB and four floats, hence {@code Shapes.create(...)} and {@code ARGB.colorFromFloat}.</li>
 *   <li>The original translated the pose by {@code -blockPos} so it could hand {@code renderLineBox} the
 *       world-space AABB straight out of {@code getRangeBB}. That is not reproduced literally: the pose stack a
 *       BER is handed sits at {@code blockPos - cameraPos} (LevelRenderer.java:672-673), so translating by
 *       {@code -blockPos} lands on {@code -cameraPos} and pushes the whole box through a float matrix at raw
 *       world magnitude, which visibly jitters far from spawn. Moving the AABB by {@code -blockPos} instead is
 *       arithmetically identical, happens in doubles, and leaves the pose alone.</li>
 * </ul>
 */
public class MagnetBlockRenderer<T extends MagnetBlockEntity> implements BlockEntityRenderer<T, MagnetBlockRenderer.MagnetRenderState> {

    /** Amplitude, in blocks, of the powered magnet's buzz. Was a local {@code twitch} in the 1.20.1 renderer. */
    private static final float TWITCH = 0.01F;

    public MagnetBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public MagnetRenderState createRenderState() {
        return new MagnetRenderState();
    }

    @Override
    public void extractRenderState(T magnet, MagnetRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(magnet, state, partialTicks, cameraPos, breakProgress);
        BlockState blockState = magnet.getBlockState();
        // hasProperty guards the frame in which the block is already gone but the block entity is not yet removed.
        boolean powered = blockState.hasProperty(MagnetBlock.POWERED) && blockState.getValue(MagnetBlock.POWERED);
        // The 1.20.1 renderer multiplied the tick counter by 3 once and reused it for both the buzz and the
        // preview-box pulse; keep the single pre-multiplied value so both stay in the original phase relation.
        state.ageInTicks = (magnet.age + partialTicks) * 3.0F;
        state.rangeVisuality = magnet.getRangeVisuality(partialTicks);
        state.azure = magnet.isAzure();
        state.unpoweredBlock = powered ? extractUnpoweredBlock(magnet, blockState) : null;
        state.rangeShape = null;
        state.previewShape = null;
        if (state.rangeVisuality > 0.0F) {
            extractRangeShapes(magnet, state);
        }
    }

    /**
     * Snapshots the {@code powered=false} block state for the jittered draw. A fresh
     * {@link MovingBlockRenderState} per extract on purpose: {@code submitMovingBlock} keeps a reference to it
     * and only reads it at draw time, so a shared/reused instance would let one magnet's draw see another's
     * state (the same deferral hazard as posing a shared model before submitting).
     */
    @Nullable
    private static MovingBlockRenderState extractUnpoweredBlock(MagnetBlockEntity magnet, BlockState blockState) {
        BlockState unpowered = blockState.setValue(MagnetBlock.POWERED, Boolean.FALSE);
        // submitMovingBlock draws nothing for anything but RenderShape.MODEL; MagnetBlock returns MODEL
        // (MagnetBlock.java:120-122), but keep vanilla's guard so a datapack/state oddity degrades quietly.
        if (unpowered.getRenderShape() != RenderShape.MODEL) {
            return null;
        }
        MovingBlockRenderState movingBlock = new MovingBlockRenderState();
        BlockPos pos = magnet.getBlockPos();
        movingBlock.randomSeedPos = pos;
        movingBlock.blockPos = pos;
        movingBlock.blockState = unpowered;
        if (magnet.getLevel() instanceof ClientLevel level) {
            movingBlock.biome = level.getBiome(pos);
            movingBlock.cardinalLighting = level.cardinalLighting();
            movingBlock.lightEngine = level.getLightEngine();
        }
        return movingBlock;
    }

    /**
     * Builds the range outline and, when the held ingot would actually change the range, the preview outline.
     * Both are stored relative to the magnet's own block position (see the class comment).
     */
    private static void extractRangeShapes(MagnetBlockEntity magnet, MagnetRenderState state) {
        BlockPos pos = magnet.getBlockPos();
        int effectiveRange = magnet.getEffectiveRange();
        state.rangeShape = relativeShape(magnet.getRangeBB(effectiveRange, false).inflate(-0.001F), pos);
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        // Sweeps 0..1 and back, so the preview box slides one block out (extender) or one block in (retracter)
        // and the player can see which way the held ingot moves the boundary. The 0.04F multiplier is applied to
        // the already-tripled tick counter, exactly as in 1.20.1.
        float advance = (float) (Math.sin(state.ageInTicks * 0.04F) * 0.5F + 0.5F);
        AABB previewBox = null;
        if (magnet.isExtenderItem(player.getMainHandItem()) || magnet.isExtenderItem(player.getOffhandItem())) {
            previewBox = magnet.getRangeBB(effectiveRange + advance, false).inflate(-0.002F);
        }
        // Deliberately a second if, not an else-if: an ingot that is an extender for one magnet colour is the
        // retracter for the other, so at most one of these can match and the original relied on that.
        if (magnet.isRetracterItem(player.getMainHandItem()) || magnet.isRetracterItem(player.getOffhandItem())) {
            previewBox = magnet.getRangeBB(effectiveRange - advance, false).inflate(-0.002F);
        }
        // The (canAddRange() || canRemoveRange()) guard is an OR in the original -- it hides the preview only
        // once the magnet is pinned at both ends (i.e. out of ingot slots), not per-direction. Kept as-is.
        if (previewBox != null && (magnet.canAddRange() || magnet.canRemoveRange())) {
            state.previewShape = relativeShape(previewBox, pos);
        }
    }

    /**
     * World-space AABB -> block-relative VoxelShape. {@code Shapes.create} yields {@code empty()} for a box that
     * has collapsed or inverted (Shapes.java:61,93-95), which is what a fully retracted preview box does; the
     * 1.20.1 code would have drawn a degenerate line box there instead. Nothing else changes.
     */
    private static VoxelShape relativeShape(AABB worldBox, BlockPos pos) {
        return Shapes.create(worldBox.move(-pos.getX(), -pos.getY(), -pos.getZ()));
    }

    @Override
    public void submit(MagnetRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (state.unpoweredBlock != null) {
            float ageInTicks = state.ageInTicks;
            poseStack.pushPose();
            // Verbatim from 1.20.1, including its quirk: cos(t - PI/2) is just sin(t), so X and Y always carry
            // the same offset and only Z is a quarter-turn out of phase. The magnet therefore circles in the
            // diagonal plane spanned by (1,1,0) and Z rather than in a horizontal one. Left as written -- this
            // is a 1cm buzz and "correcting" it would change the look.
            poseStack.translate(
                    Math.sin(ageInTicks) * TWITCH,
                    Math.cos(ageInTicks - Math.PI / 2) * TWITCH,
                    -Math.cos(ageInTicks) * TWITCH);
            submitNodeCollector.submitMovingBlock(poseStack, state.unpoweredBlock, 0);
            poseStack.popPose();
        }
        if (state.rangeShape != null) {
            // Scarlet magnets pull, azure ones push; the box is tinted to match the block, as before.
            float r = state.azure ? 0.2F : 1.0F;
            float g = 0.2F;
            float b = state.azure ? 1.0F : 0.2F;
            // 26.2 packs colour+alpha into one ARGB int: a bare RGB constant here would be fully transparent.
            // The two alphas (0.6 and 0.3 of the fade) are the originals.
            float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
            if (state.previewShape != null) {
                submitNodeCollector.submitShapeOutline(poseStack, state.previewShape, RenderTypes.lines(),
                        ARGB.colorFromFloat(0.3F * state.rangeVisuality, r, g, b), width, false);
            }
            submitNodeCollector.submitShapeOutline(poseStack, state.rangeShape, RenderTypes.lines(),
                    ARGB.colorFromFloat(0.6F * state.rangeVisuality, r, g, b), width, false);
        }
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against
     * this box and its default is the block's unit cube, but the range outline runs up to 64 blocks away from
     * the magnet -- without this the whole box blinks out the moment the magnet's own cube leaves the frustum
     * (i.e. as soon as you look along the box instead of at the block). Same volume the pre-26.2
     * {@code MagnetBlockEntity#getRenderBoundingBox} (MagnetBlockEntity.java:254-256) returned; 26.2 moved the
     * hook off BlockEntity, so that one is now dead code. Deliberately NOT annotated {@code @Override}: the
     * method does not exist on Fabric, where this is simply an unused method.
     */
    public AABB getRenderBoundingBox(T magnet) {
        return magnet.getRangeBB(magnet.getEffectiveRange() + 2, true);
    }

    public static class MagnetRenderState extends BlockEntityRenderState {
        /** Tick counter already multiplied by 3, as the 1.20.1 renderer did before using it. */
        public float ageInTicks;
        public float rangeVisuality;
        public boolean azure;
        /** The {@code powered=false} block state to jitter-draw; null when the magnet is not powered. */
        @Nullable
        public MovingBlockRenderState unpoweredBlock;
        /** Range outline, relative to {@link BlockEntityRenderState#blockPos}; null when fully faded out. */
        @Nullable
        public VoxelShape rangeShape;
        /** Fainter extend/retract preview outline, same space; null when no ingot in hand applies. */
        @Nullable
        public VoxelShape previewShape;
    }
}
