package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BeholderModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.blockentity.BeholderBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * {@code BeholderBlock#getRenderShape} is {@link net.minecraft.world.level.block.RenderShape#INVISIBLE}
 * (BeholderBlock.java:73-75), so this renderer IS the whole visual: the stand, the crossed banner planes and the
 * floating eye. That is why the unported stub left a selection outline around nothing.
 * <p>
 * Three things had to change beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit}
 * split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick, no camera entity -- so
 *       the interpolated eye rotations, the age used for the eye bob and the first-person flag are all extracted
 *       up front onto {@link BeholderRenderState}.</li>
 *   <li>{@link BeholderModel} is a Citadel {@code AdvancedEntityModel}: its geometry lives in
 *       {@code AdvancedModelBox}es drawn by {@code BasicEntityModel#render}
 *       (citadel/client/model/basic/BasicEntityModel.java:42-44) behind an EMPTY vanilla {@code root} ModelPart
 *       (same file, line 35). {@code SubmitNodeCollector#submitModel} draws {@code Model#root()}, so submitting
 *       this model that way compiles and draws nothing; geometry goes through {@link ACEntityRenderHelper#submit}
 *       ({@code submitCustomGeometry}) instead.</li>
 *   <li>{@code MODEL} is a shared static instance and {@code submitCustomGeometry} DEFERS the draw, so both the
 *       animation AND {@code hideEye} are handed over as a {@code beforeRender} Runnable. {@code hideEye} in
 *       particular is sticky: it sets {@code AdvancedModelBox#showModel}, which
 *       {@code AdvancedModelBox#resetToDefaultPose} (AdvancedModelBox.java:169-181) does NOT restore -- posing
 *       up front would let every beholder in view draw with the last one's eye rotation and eye visibility.</li>
 * </ul>
 */
public class BeholderBlockRenderer<T extends BeholderBlockEntity> implements BlockEntityRenderer<T, BeholderBlockRenderer.BeholderRenderState> {

    private static final BeholderModel MODEL = new BeholderModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/beholder.png");
    private static final Identifier TEXTURE_EYE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/beholder_eye.png");

    public BeholderBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BeholderRenderState createRenderState() {
        return new BeholderRenderState();
    }

    @Override
    public void extractRenderState(T beholder, BeholderRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(beholder, state, partialTicks, cameraPos, breakProgress);
        state.eyeXRot = beholder.getEyeXRot(partialTicks);
        state.eyeYRot = beholder.getEyeYRot(partialTicks);
        state.ageInTicks = beholder.age + partialTicks;
        // 26.2 made Minecraft#cameraEntity private; getCameraEntity() is the 1.20 field's replacement. The eye is
        // hidden while the player is looking THROUGH this beholder's eye entity, so it does not fill the screen.
        state.firstPersonView = beholder.isFirstPersonView(Minecraft.getInstance().getCameraEntity());
    }

    @Override
    public void submit(BeholderRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // Copied into locals: the deferred geometry lambda must not reach back into the state object, which is
        // recycled for the next block entity.
        final float eyeXRot = state.eyeXRot;
        final float eyeYRot = state.eyeYRot;
        final float ageInTicks = state.ageInTicks;
        final boolean firstPersonView = state.firstPersonView;
        final Runnable pose = () -> {
            MODEL.hideEye(firstPersonView);
            MODEL.setupAnim(null, eyeXRot, eyeYRot, ageInTicks, 0, 0);
        };

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-180));
        // Base pass. 26.2 renamed 1.20's entityCutoutNoCull to entityCutout (the culled variant is now
        // entityCutoutCull, RenderTypes.java:443/451), so this is the same type the original used. Colour -1 is
        // 0xFFFFFFFF, the packed-ARGB form of the original's (1F, 1F, 1F, 1) white/opaque tint.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1, pose);
        // Emissive overlay pass, vanilla RenderTypes.eyes exactly as the original (NOT
        // ACRenderTypes.getEyesAlphaEnabled -- the original never used AC's custom eye type here). It blends, so
        // submitCustomGeometry files it under translucent geometry while the base pass lands in solid; the phase
        // order guarantees the glow draws after the geometry it sits on, which matters because the eyes pipeline
        // does not write depth. The original passed combinedLightIn here too, so lightCoords is reused.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_EYE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1, pose);
        poseStack.popPose();
    }

    /*
     * No getRenderBoundingBox override, deliberately: with the translate(0.5, 1.5, 0.5) + 180-degree X flip above,
     * the model occupies exactly the block's own unit cube. main sits at rotationPoint y=24 -> world y 0.0
     * (block bottom) and the tallest geometry, the 14px banner planes at model y=-16, tops out at world y 1.0
     * (block top); the planes are 16px deep/wide about the block centre, i.e. flush with the 0..1 x/z faces, and
     * the eye is a 5px cube near the centre whose sin() bob moves it 0.03 blocks. Nothing leaves the unit cube,
     * which is already NeoForge's default frustum box, and BeholderBlockEntity carries no (now-dead)
     * getRenderBoundingBox to clean up.
     */

    @Override
    public int getViewDistance() {
        return 128;
    }

    public static class BeholderRenderState extends BlockEntityRenderState {
        public float eyeXRot;
        public float eyeYRot;
        public float ageInTicks;
        public boolean firstPersonView;
    }
}
