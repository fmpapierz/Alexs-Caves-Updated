package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.TeslaBulbModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.block.TeslaBulbBlock;
import com.github.alexmodguy.alexscaves.server.block.blockentity.TeslaBulbBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * The block's own block model is {@code alexscaves:block/galena_spire_3} (a cross-shaped spire, see
 * {@code assets/alexscaves/blockstates/tesla_bulb.json}), so unlike the nuclear furnace the block was never
 * fully invisible while this renderer was stubbed -- what was missing is everything this renderer draws: the
 * three stacked spinning rings and the pulsing energy orb floating between them.
 * <p>
 * Three things had to change beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit}
 * split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick -- so the DOWN blockstate
 *       flag, the explosion progress and the age are all extracted up front onto {@link TeslaBulbRenderState}.
 *       {@code BlockEntityRenderState#blockState} is private with no getter in 26.2
 *       ({@code net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState:19}), which is why DOWN
 *       is copied out rather than read at submit time.</li>
 *   <li>{@link TeslaBulbModel} is a Citadel {@code AdvancedEntityModel}: its geometry lives in
 *       {@code AdvancedModelBox}es behind an EMPTY vanilla {@code root} ModelPart (see
 *       {@code citadel.client.model.basic.BasicEntityModel:35}). {@code SubmitNodeCollector#submitModel} draws
 *       {@code Model#root()}, so submitting this model that way compiles and draws nothing. Geometry therefore
 *       goes through {@link ACEntityRenderHelper#submit} ({@code submitCustomGeometry}).</li>
 *   <li>{@code MODEL} is a shared static instance and {@code submitCustomGeometry} DEFERS the draw, so the
 *       {@code setupAnim} call is handed over as the helper's {@code beforeRender} hook. Posing up-front would
 *       let every bulb in view draw with the LAST bulb's pose -- very visible here, since the pose is a
 *       continuous per-bulb animation and tesla bulbs generate in clusters.</li>
 * </ul>
 */
public class TelsaBulbBlockRenderer<T extends TeslaBulbBlockEntity> implements BlockEntityRenderer<T, TelsaBulbBlockRenderer.TeslaBulbRenderState> {

    private static final TeslaBulbModel MODEL = new TeslaBulbModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tesla_bulb.png");

    public TelsaBulbBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public TeslaBulbRenderState createRenderState() {
        return new TeslaBulbRenderState();
    }

    @Override
    public void extractRenderState(T teslaBulb, TeslaBulbRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(teslaBulb, state, partialTicks, cameraPos, breakProgress);
        BlockState blockState = teslaBulb.getBlockState();
        // hasProperty guards the frame in which the block is already gone (the bulb replaces itself with air at
        // the end of the explosion, TeslaBulbBlockEntity:45) but the block entity is not yet removed.
        state.down = blockState.hasProperty(TeslaBulbBlock.DOWN) && blockState.getValue(TeslaBulbBlock.DOWN);
        state.explodeProgress = teslaBulb.getExplodeProgress(partialTicks);
        state.ageInTicks = teslaBulb.age + partialTicks;
    }

    @Override
    public void submit(TeslaBulbRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // Copied into locals: the deferred pose lambda must not reach back into the state object, which is
        // reused and re-extracted for other bulbs before the draw actually happens.
        final float explodeProgress = state.explodeProgress;
        final float ageInTicks = state.ageInTicks;
        final Runnable pose = () -> MODEL.setupAnim(null, 0.0F, explodeProgress, ageInTicks, 0.0F, 0.0F);

        poseStack.pushPose();
        if (state.down) {
            // Ceiling bulb: the model is already Y-down, so it hangs from the block with no flip.
            poseStack.translate(0.5F, -0.51F, 0.5F);
        } else {
            // Floor bulb: flip onto the model's Y-down axis, exactly as the pre-26.2 renderer did.
            poseStack.translate(0.5F, 1.51F, 0.5F);
            poseStack.mulPose(Axis.ZN.rotationDegrees(180));
        }
        // -1 is opaque white ARGB, i.e. the r=g=b=a=1 the pre-26.2 renderToBuffer passed. 26.2 colours are ARGB
        // and a bare 0xFFFFFF would draw fully transparent.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getTeslaBulb(TEXTURE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1, pose);
        poseStack.popPose();
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against
     * this box and its default is the block's unit cube. The orb's explosion pulse scales it past the block's
     * own bounds ({@code TeslaBulbModel:69} takes the outer box up to ~2.1x, i.e. ~0.5 blocks beyond the cube),
     * and the rings ride up and down on the idle animation. 26.2 moved this off BlockEntity, which is why
     * {@code TeslaBulbBlockEntity#getRenderBoundingBox} (still present at TeslaBulbBlockEntity:109) no longer
     * has any effect -- this reproduces the same 3x3x3 box it asks for. Deliberately NOT annotated
     * {@code @Override}: the method does not exist on Fabric, where this is simply an unused method.
     */
    public AABB getRenderBoundingBox(T teslaBulb) {
        BlockPos pos = teslaBulb.getBlockPos();
        BlockPos min = pos.offset(-1, -1, -1);
        BlockPos max = pos.offset(2, 2, 2);
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ());
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    public static class TeslaBulbRenderState extends BlockEntityRenderState {
        /** TeslaBulbBlock.DOWN: true for a ceiling-mounted bulb, which hangs instead of standing. */
        public boolean down;
        public float explodeProgress;
        public float ageInTicks;
    }
}
