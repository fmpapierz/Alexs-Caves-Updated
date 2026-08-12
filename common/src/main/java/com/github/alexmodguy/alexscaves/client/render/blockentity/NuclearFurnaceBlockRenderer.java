package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.NuclearFurnaceModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.block.NuclearFurnaceBlock;
import com.github.alexmodguy.alexscaves.server.block.blockentity.NuclearFurnaceBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * The furnace block's own block model is empty -- this renderer IS the whole 2x2x2 visual, which is why the
 * unported stub left an outline with nothing inside it.
 * <p>
 * Two things had to change beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit}
 * split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick -- so facing, criticality,
 *       age, waste scale and the fission flag are all extracted up front onto {@link NuclearFurnaceRenderState}.</li>
 *   <li>The model is a Citadel {@code AdvancedEntityModel}, whose geometry lives in {@code AdvancedModelBox}es
 *       behind an EMPTY vanilla {@code root} ModelPart (see
 *       {@code citadel.client.model.basic.BasicEntityModel}). {@code SubmitNodeCollector.submitModel} draws
 *       {@code Model#root()}, so submitting this model that way compiles and draws nothing. Geometry therefore
 *       goes through {@link ACEntityRenderHelper#submit} ({@code submitCustomGeometry}), the same route
 *       {@code LivingEntityRendererModelMixin} forces for Citadel models on living entities.</li>
 * </ul>
 * The pose step is handed to the helper's {@code beforeRender} hook rather than run here: {@code MODEL} is a
 * shared static instance and {@code submitCustomGeometry} defers the draw, so posing up-front would let every
 * furnace in view draw with the LAST furnace's pose.
 */
public class NuclearFurnaceBlockRenderer<T extends NuclearFurnaceBlockEntity> implements BlockEntityRenderer<T, NuclearFurnaceBlockRenderer.NuclearFurnaceRenderState> {

    private static final NuclearFurnaceModel MODEL = new NuclearFurnaceModel();
    private static final Identifier OFF_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_off.png");
    private static final Identifier ON_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_on.png");
    private static final Identifier SUBCRITICAL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_subcritical.png");
    private static final Identifier CRITICAL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_critical.png");
    private static final Identifier SUPERCRITICAL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_supercritical.png");

    private static final Identifier OFF_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_off_glow.png");
    private static final Identifier ON_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_on_glow.png");
    private static final Identifier SUBCRITICAL_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_subcritical_glow.png");
    private static final Identifier CRITICAL_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_critical_glow.png");
    private static final Identifier SUPERCRITICAL_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_supercritical_glow.png");

    /**
     * The pre-26.2 glow pass passed a bare {@code 240}, i.e. block light 15 / sky light 0; {@code pack} spells
     * that out. The value only reaches the vertex data -- the eyes pipeline is EMISSIVE and does not sample the
     * lightmap -- so this exists to stay faithful to the original rather than to change any pixel.
     */
    private static final int GLOW_LIGHT = LightCoordsUtil.pack(15, 0);

    public NuclearFurnaceBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public NuclearFurnaceRenderState createRenderState() {
        return new NuclearFurnaceRenderState();
    }

    @Override
    public void extractRenderState(T furnace, NuclearFurnaceRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(furnace, state, partialTicks, cameraPos, breakProgress);
        BlockState blockState = furnace.getBlockState();
        // BlockEntityRenderState#blockState is private with no getter in 26.2, so facing is copied out here.
        // hasProperty guards the frame in which the block is already gone but the block entity is not yet removed.
        state.facing = blockState.hasProperty(NuclearFurnaceBlock.FACING) ? blockState.getValue(NuclearFurnaceBlock.FACING) : Direction.NORTH;
        state.criticality = furnace.getCriticality();
        state.ageInTicks = furnace.age + partialTicks;
        state.wasteScale = furnace.getWasteScale();
        state.undergoingFission = furnace.isUndergoingFission();
    }

    @Override
    public void submit(NuclearFurnaceRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // Copied into locals: the deferred geometry lambdas must not reach back into the state object.
        final float modelYRot = state.facing.toYRot() - 180.0F;
        final float criticality = state.criticality;
        final float ageInTicks = state.ageInTicks;
        final float wasteScale = state.wasteScale;
        final Runnable pose = () -> MODEL.setupAnim(null, modelYRot, criticality, ageInTicks, wasteScale, 0.0F);

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZN.rotationDegrees(180));
        poseStack.translate(0.0F, -1.5F, 0.0F);
        // Base pass: opaque cutout, lit by the block's own light (was combinedLightIn).
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack,
                getRenderTypeFor(state.criticality, state.undergoingFission, false), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1, pose);
        // Glow pass: emissive overlay. It blends, so submitCustomGeometry files it under
        // translucentCustomGeometry while the base pass lands in solid -- the phase order guarantees the glow
        // draws after the geometry it sits on, which matters because the eyes pipeline does not write depth.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack,
                getRenderTypeFor(state.criticality, state.undergoingFission, true), MODEL,
                GLOW_LIGHT, OverlayTexture.NO_OVERLAY, -1, pose);
        poseStack.popPose();
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against
     * this box and its default is the block's unit cube, but only the CORNER block carries the block entity
     * while the model spans the whole 2x2x2 -- so without this the furnace pops out of view as soon as its
     * corner block leaves the frustum. 26.2 moved this off BlockEntity, which is why
     * NuclearFurnaceBlockEntity#getRenderBoundingBox no longer has any effect. Deliberately NOT annotated
     * {@code @Override}: the method does not exist on Fabric, where this is simply an unused method.
     */
    public AABB getRenderBoundingBox(T furnace) {
        BlockPos pos = furnace.getBlockPos();
        return new AABB(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2);
    }

    /**
     * 26.2 renamed 1.20's {@code entityCutoutNoCull} to {@code entityCutout} (the culled variant is now
     * {@code entityCutoutCull}), so the base types are the same ones the original used.
     */
    private RenderType getRenderTypeFor(int criticality, boolean undergoingFission, boolean glow) {
        if (!undergoingFission && criticality <= 0) {
            return glow ? ACRenderTypes.getEyesAlphaEnabled(OFF_TEXTURE_GLOW) : RenderTypes.entityCutout(OFF_TEXTURE);
        } else {
            if (criticality == 1) {
                return glow ? ACRenderTypes.getEyesAlphaEnabled(SUBCRITICAL_TEXTURE_GLOW) : RenderTypes.entityCutout(SUBCRITICAL_TEXTURE);
            } else if (criticality == 2) {
                return glow ? ACRenderTypes.getEyesAlphaEnabled(CRITICAL_TEXTURE_GLOW) : RenderTypes.entityCutout(CRITICAL_TEXTURE);
            } else if (criticality >= 3) {
                return glow ? ACRenderTypes.getEyesAlphaEnabled(SUPERCRITICAL_TEXTURE_GLOW) : RenderTypes.entityCutout(SUPERCRITICAL_TEXTURE);
            }
            return glow ? ACRenderTypes.getEyesAlphaEnabled(ON_TEXTURE_GLOW) : RenderTypes.entityCutout(ON_TEXTURE);
        }
    }

    public static class NuclearFurnaceRenderState extends BlockEntityRenderState {
        public Direction facing = Direction.NORTH;
        public int criticality;
        public float ageInTicks;
        public float wasteScale;
        public boolean undergoingFission;
    }
}
