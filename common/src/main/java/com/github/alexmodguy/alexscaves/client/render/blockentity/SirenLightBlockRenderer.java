package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SirenLightModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.block.SirenLightBlock;
import com.github.alexmodguy.alexscaves.server.block.blockentity.SirenLightBlockEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * {@link SirenLightBlock#getRenderShape} is {@code INVISIBLE} and {@code models/block/siren_light.json} carries
 * nothing but a particle texture, so this renderer IS the whole visual -- which is why the unported stub left a
 * selectable, collidable but completely invisible block.
 * <p>
 * What it draws, in the original's order:
 * <ol>
 *   <li>the lamp housing, opaque cutout, white;</li>
 *   <li>while the light is switching on/fully on, two opposed translucent cones sweeping out of the rotating
 *       siren bulb, tinted by the block entity's dye colour;</li>
 *   <li>the housing again with the colour mask texture, translucent and tinted by the same colour, forced to
 *       block light 15 while powered so the lens looks lit.</li>
 * </ol>
 * Notes on the port:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick -- so facing, colour,
 *       siren angle, on-progress and the powered flag are all extracted up front onto
 *       {@link SirenLightRenderState}.</li>
 *   <li>{@link SirenLightModel} is a Citadel {@code AdvancedEntityModel}: its geometry lives in
 *       {@code AdvancedModelBox}es behind an EMPTY vanilla {@code root} ModelPart, and
 *       {@code SubmitNodeCollector#submitModel} draws {@code Model#root()} -- submitting it that way compiles
 *       and draws nothing. Geometry therefore goes through {@link ACEntityRenderHelper#submit}
 *       ({@code submitCustomGeometry}), exactly as {@code NuclearFurnaceBlockRenderer} does.</li>
 *   <li>{@code MODEL} is a shared static and {@code submitCustomGeometry} DEFERS the draw, so the siren angle is
 *       handed over as a {@code beforeRender} Runnable; posing here would make every siren light in view draw
 *       with the last one's angle.</li>
 * </ul>
 */
public class SirenLightBlockRenderer<T extends SirenLightBlockEntity> implements BlockEntityRenderer<T, SirenLightBlockRenderer.SirenLightRenderState> {

    private static final SirenLightModel MODEL = new SirenLightModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/siren_light.png");
    private static final Identifier COLOR_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/siren_light_color.png");

    /**
     * The pre-26.2 colour pass passed a bare {@code 240} for the powered lens, i.e. block light 15 / sky light 0;
     * {@code pack} spells that out. Same value the original's cone vertices carried in {@code uv2}, which the
     * nucleeper-lights format (POSITION_COLOR, no lightmap) discards -- hence no light argument on the cones.
     */
    private static final int POWERED_LIGHT = LightCoordsUtil.pack(15, 0);

    public SirenLightBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public SirenLightRenderState createRenderState() {
        return new SirenLightRenderState();
    }

    @Override
    public void extractRenderState(T light, SirenLightRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(light, state, partialTicks, cameraPos, breakProgress);
        BlockState blockState = light.getBlockState();
        // BlockEntityRenderState#blockState is private with no getter in 26.2, so the two properties the draw
        // needs are copied out here. hasProperty guards the frame in which the block is already gone but the
        // block entity is not yet removed.
        state.facing = blockState.hasProperty(SirenLightBlock.FACING) ? blockState.getValue(SirenLightBlock.FACING) : Direction.UP;
        state.powered = blockState.hasProperty(SirenLightBlock.POWERED) && blockState.getValue(SirenLightBlock.POWERED);
        state.color = light.getColor();
        state.sirenRotation = light.getSirenRotation(partialTicks);
        state.onProgress = light.getOnProgress(partialTicks);
    }

    @Override
    public void submit(SirenLightRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // Copied into locals: the deferred geometry lambdas must not reach back into the state object.
        final float rotation = state.sirenRotation;
        final Runnable pose = () -> MODEL.setupAnim(null, rotation, 0, 0, 0, 0);
        // 26.2 colours are ARGB ints; a bare rgb constant would be fully transparent. getColor() returns rgb
        // only (0x00FF00 when the block has never been dyed), so opaque() supplies the alpha the original passed
        // as a literal 1.0F.
        final int tint = ARGB.opaque(state.color);
        final int coneR = ARGB.red(tint);
        final int coneG = ARGB.green(tint);
        final int coneB = ARGB.blue(tint);

        poseStack.pushPose();
        switch (state.facing) {
            case UP -> poseStack.translate(0.5F, 1.5F, 0.5F);
            case DOWN -> poseStack.translate(0.5F, -0.5F, 0.5F);
            case NORTH -> poseStack.translate(0.5F, 0.5F, -0.5F);
            case EAST -> poseStack.translate(1.5F, 0.5F, 0.5F);
            case SOUTH -> poseStack.translate(0.5F, 0.5F, 1.5F);
            case WEST -> poseStack.translate(-0.5F, 0.5F, 0.5F);
        }
        // Doubles as the standard entity-model Y flip: for FACING=UP this is DOWN.getRotation(), a 180 deg turn
        // about X.
        poseStack.mulPose(state.facing.getOpposite().getRotation());

        // Housing. 26.2 renamed 1.20's entityCutoutNoCull to entityCutout (the culled variant is now
        // entityCutoutCull), so this is the same type the original used.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1, pose);

        float f = state.onProgress;
        if (f > 0.0F) {
            final float length = f * 1.25F;
            final float width = f * f * 0.5F;
            poseStack.pushPose();
            // In the flipped frame +Y points down, so this drops the cone origin to the middle of the spinning
            // bulb, and the YP turn spins with the bulb (offset 90 deg, as the original).
            poseStack.translate(0, 1.125F, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(rotation + 90));
            // The original captured PoseStack.Pose once, drew, then mulPose'd ZN(180) and drew again through the
            // very same (mutated) matrix reference -- so the second cone really is at ZN 270, i.e. opposite the
            // first. Two pushes express that without relying on aliasing, and submitCustomGeometry snapshots the
            // pose per call (SubmitNodeCollection#submitCustomGeometry does poseStack.last().copy()).
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZN.rotationDegrees(90));
            submitCone(submitNodeCollector, poseStack, length, width, coneR, coneG, coneB);
            poseStack.popPose();
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZN.rotationDegrees(270));
            submitCone(submitNodeCollector, poseStack, length, width, coneR, coneG, coneB);
            poseStack.popPose();
            poseStack.popPose();
        }

        // Colour mask over the housing, tinted by the dye colour. It blends, so it lands in the
        // translucentCustomGeometry phase alongside the cones and after the opaque housing -- the original's order.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(COLOR_TEXTURE), MODEL,
                state.powered ? POWERED_LIGHT : state.lightCoords, OverlayTexture.NO_OVERLAY, tint, pose);
        poseStack.popPose();
    }

    /**
     * One shine cone: a QUAD whose last vertex repeats the left corner, i.e. a triangle fading from the opaque
     * bulb out to transparent corners. ACRenderTypes.getNucleeperLights() is POSITION_COLOR (see the pre-26.2
     * definition), so the original's uv/overlay/uv2/normal calls carried no data and are dropped here.
     */
    private static void submitCone(SubmitNodeCollector collector, PoseStack poseStack, float length, float width, int r, int g, int b) {
        collector.submitCustomGeometry(poseStack, ACRenderTypes.getNucleeperLights(), (pose, vertexConsumer) -> {
            vertexConsumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(r, g, b, 255);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(r, g, b, 0);
            vertexConsumer.addVertex(pose, ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(r, g, b, 0);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(r, g, b, 0);
        });
    }

    public int getViewDistance() {
        return 128;
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against
     * this box and its default is the block's unit cube, but the shine cones reach 1.25 blocks out of the block
     * in a direction that sweeps as the bulb spins -- so without this a beam pointing at the camera is culled the
     * moment the lamp itself leaves the frustum. These are the same bounds
     * {@code SirenLightBlockEntity#getRenderBoundingBox} declared pre-26.2; 26.2 moved the hook off BlockEntity,
     * so that copy is now dead code (left in place, it is not this renderer's file to prune).
     * Deliberately NOT annotated {@code @Override}: the method does not exist on Fabric, where this is simply an
     * unused method.
     */
    public AABB getRenderBoundingBox(T light) {
        BlockPos pos = light.getBlockPos();
        BlockPos min = pos.offset(-3, -3, -3);
        BlockPos max = pos.offset(4, 4, 4);
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ());
    }

    public static class SirenLightRenderState extends BlockEntityRenderState {
        public Direction facing = Direction.UP;
        public boolean powered;
        /** RGB from SirenLightBlockEntity#getColor (already defaulted to 0x00FF00 when undyed); no alpha. */
        public int color = 0x00FF00;
        public float sirenRotation;
        public float onProgress;
    }
}
