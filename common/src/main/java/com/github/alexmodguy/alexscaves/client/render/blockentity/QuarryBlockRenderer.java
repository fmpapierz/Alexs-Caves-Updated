package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.QuarryGrinderModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.QuarryBlock;
import com.github.alexmodguy.alexscaves.server.block.blockentity.QuarryBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * The quarry's own block model ({@code assets/alexscaves/models/block/quarry.json}) is a real, non-empty
 * model -- a four-walled metal frame with a floor and an open top -- so the unported stub still showed a
 * block. What was missing is the grinder drum this renderer draws INSIDE that frame: the machine looked
 * like an empty hopper.
 * <p>
 * Faithfulness notes on the pose, which reads oddly but is exactly the original's:
 * <ul>
 *   <li>The per-facing translate moves one block along {@code FACING} ({@code z-1} for NORTH, {@code x+1}
 *       for EAST, and so on) and {@code dir.getOpposite().getRotation()} then rotates the model's +Y axis
 *       back down that same direction. The two cancel: the drum's rotation point (0, 16, -1) lands at
 *       (0.5, 0.5625, 0.5) of the quarry's OWN block for all four facings, with the drum's 12-pixel long
 *       axis running across the frame, perpendicular to {@code FACING}. Verified by hand against
 *       {@code Direction#getRotation} (mc262-ref net/minecraft/core/Direction.java:136-145), whose four
 *       horizontal quaternions are unchanged from 1.20.1.</li>
 *   <li>The model is never flipped onto the usual Y-down entity axis (no {@code scale(-1,-1,1)}); that is
 *       what the {@code getRotation()} quaternion is standing in for here.</li>
 * </ul>
 */
public class QuarryBlockRenderer<T extends QuarryBlockEntity> implements BlockEntityRenderer<T, QuarryBlockRenderer.QuarryRenderState> {

    private static final QuarryGrinderModel GRINDER_MODEL = new QuarryGrinderModel();
    private static final Identifier GRINDER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/quarry_grinder.png");

    public QuarryBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public QuarryRenderState createRenderState() {
        return new QuarryRenderState();
    }

    @Override
    public void extractRenderState(T quarry, QuarryRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(quarry, state, partialTicks, cameraPos, breakProgress);
        BlockState blockState = quarry.getBlockState();
        // BlockEntityRenderState#blockState is private with no getter in 26.2, so facing is copied out here.
        // hasProperty guards the frame in which the block is already gone but the block entity is not yet removed.
        state.facing = blockState.hasProperty(QuarryBlock.FACING) ? blockState.getValue(QuarryBlock.FACING) : Direction.NORTH;
        // submit() gets no partialTick, so the interpolation has to happen now.
        state.grindRotation = quarry.getGrindRotation(partialTicks);
    }

    @Override
    public void submit(QuarryRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        Direction dir = state.facing;
        // Copied into a local: the deferred geometry lambda must not reach back into the state object, which
        // the extract pass reuses for the next frame.
        final float spin = state.grindRotation;
        final Runnable pose = () -> GRINDER_MODEL.setupAnim(null, spin, 0, 0, 0, 0);

        poseStack.pushPose();
        if (dir == Direction.NORTH) {
            poseStack.translate(0.5, 0.5F, -0.5F);
        } else if (dir == Direction.EAST) {
            poseStack.translate(1.5F, 0.5F, 0.5F);
        } else if (dir == Direction.SOUTH) {
            poseStack.translate(0.5, 0.5F, 1.5F);
        } else if (dir == Direction.WEST) {
            poseStack.translate(-0.5F, 0.5F, 0.5F);
        }
        poseStack.mulPose(dir.getOpposite().getRotation());
        // QuarryGrinderModel is a Citadel AdvancedEntityModel: its geometry lives in AdvancedModelBoxes behind an
        // EMPTY vanilla root ModelPart (BasicEntityModel's super(new ModelPart(List.of(), Map.of()), ...)), so
        // SubmitNodeCollector#submitModel -- which draws Model#root() -- would compile and draw nothing. Geometry
        // therefore goes through ACEntityRenderHelper#submit (submitCustomGeometry).
        //
        // The pose runs in the helper's beforeRender hook rather than here: GRINDER_MODEL is a shared static and
        // submitCustomGeometry DEFERS the draw, so posing up-front would let every quarry in view draw with the
        // LAST quarry's spin angle.
        //
        // 26.2 renamed 1.20's entityCutoutNoCull to entityCutout (the culled variant is now entityCutoutCull), so
        // this is the same render type the original used. Colour is -1, i.e. opaque white ARGB == the original's
        // renderToBuffer(..., 1.0F, 1.0F, 1.0F, 1).
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(GRINDER_TEXTURE),
                GRINDER_MODEL, state.lightCoords, OverlayTexture.NO_OVERLAY, -1, pose);
        poseStack.popPose();
    }

    // No getRenderBoundingBox override, deliberately: unlike the nuclear furnace / hologram projector, the drum
    // stays inside the quarry's own block. Its box is 12x8x8 with a 0.5 inflate, i.e. half-extents
    // (0.40625, 0.28125, 0.28125), centred at (0.5, 0.5625, 0.5) of the block; even at the worst spin angle
    // (45 degrees, where the two 0.28125 extents combine to 0.3977) it spans y 0.165-0.960 and never leaves the
    // unit cube, which is exactly the default box NeoForge frustum-tests against. QuarryBlockEntity has no
    // getRenderBoundingBox of its own, so there is no dead 1.20.1 leftover to clean up either.

    public static class QuarryRenderState extends BlockEntityRenderState {
        public Direction facing = Direction.NORTH;
        public float grindRotation;
    }
}
