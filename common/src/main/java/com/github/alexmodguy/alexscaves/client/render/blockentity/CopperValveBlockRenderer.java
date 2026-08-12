package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CopperValveModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.CopperValveBlock;
import com.github.alexmodguy.alexscaves.server.block.blockentity.CopperValveBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * {@code CopperValveBlock#getRenderShape} returns {@link net.minecraft.world.level.block.RenderShape#INVISIBLE}
 * (CopperValveBlock.java:143-145), so this renderer IS the whole visual -- the unported stub left a block with a
 * selection outline and collision but nothing drawn inside it.
 * <p>
 * Beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit} split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick -- so the mounting
 *       direction and the interpolated wheel travel are copied onto {@link CopperValveRenderState} up front.</li>
 *   <li>{@link CopperValveModel} is a Citadel {@code AdvancedEntityModel}: its geometry lives in
 *       {@code AdvancedModelBox}es behind an EMPTY vanilla {@code root} ModelPart (see
 *       {@code citadel.client.model.basic.BasicEntityModel:35}, which passes {@code new ModelPart(List.of(), Map.of())}
 *       to super). {@code SubmitNodeCollector#submitModel} draws {@code Model#root()}, so submitting this model
 *       that way compiles and draws nothing; geometry goes through {@link ACEntityRenderHelper#submit}
 *       ({@code submitCustomGeometry}) instead.</li>
 *   <li>{@code MODEL} is a shared static and {@code submitCustomGeometry} DEFERS the draw, so the
 *       {@code setupAnim} call is handed over as the helper's {@code beforeRender} hook. Posing here would let
 *       every valve in view draw with the last valve's wheel position.</li>
 * </ul>
 */
public class CopperValveBlockRenderer<T extends CopperValveBlockEntity> implements BlockEntityRenderer<T, CopperValveBlockRenderer.CopperValveRenderState> {

    private static final CopperValveModel MODEL = new CopperValveModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/copper_valve.png");

    public CopperValveBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public CopperValveRenderState createRenderState() {
        return new CopperValveRenderState();
    }

    @Override
    public void extractRenderState(T valve, CopperValveRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(valve, state, partialTicks, cameraPos, breakProgress);
        BlockState blockState = valve.getBlockState();
        // BlockEntityRenderState#blockState is private with no getter in 26.2, so facing is copied out here.
        // hasProperty guards the frame in which the block is already gone but the block entity is not yet removed.
        state.facing = blockState.hasProperty(CopperValveBlock.FACING) ? blockState.getValue(CopperValveBlock.FACING) : Direction.UP;
        // 0 (fully raised) .. 1 (fully turned down); CopperValveBlockEntity#getDownAmount does the partial-tick
        // interpolation and the 0.1F scaling itself.
        state.downAmount = valve.getDownAmount(partialTicks);
    }

    @Override
    public void submit(CopperValveRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        Direction dir = state.facing;
        // Copied into a local: the deferred geometry lambda must not reach back into the state object, which is
        // pooled and re-extracted every frame.
        final float downAmount = state.downAmount;
        final Runnable pose = () -> MODEL.setupAnim(null, 0.0F, 0.0F, downAmount, 0.0F, 0.0F);

        poseStack.pushPose();
        // Unchanged from the pre-26.2 renderer: put the model's origin on the mounting face, then let
        // Direction#getRotation both orient the valve and perform the Y-down model flip (the flip is implicit --
        // for FACING=UP the rotation is DOWN.getRotation(), i.e. a 180-degree turn about X, exactly what
        // ACItemstackRenderer:177-178 does for the copper valve item).
        if (dir == Direction.UP) {
            poseStack.translate(0.5F, 1.5F, 0.5F);
        } else if (dir == Direction.DOWN) {
            poseStack.translate(0.5F, -0.5F, 0.5F);
        } else if (dir == Direction.NORTH) {
            poseStack.translate(0.5F, 0.5F, -0.5F);
        } else if (dir == Direction.EAST) {
            poseStack.translate(1.5F, 0.5F, 0.5F);
        } else if (dir == Direction.SOUTH) {
            poseStack.translate(0.5F, 0.5F, 1.5F);
        } else if (dir == Direction.WEST) {
            poseStack.translate(-0.5F, 0.5F, 0.5F);
        }
        poseStack.mulPose(dir.getOpposite().getRotation());
        // 26.2 renamed 1.20's entityCutoutNoCull to entityCutout (the culled variant is now entityCutoutCull), so
        // this is the same render type the original used. Colour -1 is ARGB opaque white == the original's
        // (1.0F, 1.0F, 1.0F, 1) tint.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1, pose);
        poseStack.popPose();
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against this
     * box and its default is the block's own unit cube. At rest the valve fits that cube (the 14x14 wheel plate is
     * +-7/16 around the block centre), but mid-turn the wheel spins about the pipe axis and its corners sweep out
     * to 7*sqrt(2)/16 == 0.619 from the centre, i.e. ~0.12 outside the cube -- enough to be clipped at the very
     * edge of the frustum while turning. A quarter-block of slack covers the sweep. 26.2 moved this off
     * BlockEntity; CopperValveBlockEntity never had one, so nothing dead is left behind there. Deliberately NOT
     * annotated {@code @Override}: the method does not exist on Fabric, where this is simply an unused method.
     */
    public AABB getRenderBoundingBox(T valve) {
        BlockPos pos = valve.getBlockPos();
        return new AABB(pos).inflate(0.25D);
    }

    public int getViewDistance() {
        return 256;
    }

    public static class CopperValveRenderState extends BlockEntityRenderState {
        public Direction facing = Direction.UP;
        public float downAmount;
    }
}
