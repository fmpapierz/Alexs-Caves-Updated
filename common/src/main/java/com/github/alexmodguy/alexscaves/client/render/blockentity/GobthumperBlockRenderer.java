package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GobthumperModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.blockentity.GobthumperBlockEntity;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * {@code GobthumperBlock#getRenderShape} returns {@link net.minecraft.world.level.block.RenderShape#INVISIBLE}
 * and {@code assets/alexscaves/models/block/gobthumper.json} has no elements, so this renderer IS the whole
 * visual: a mallet on a thin stick that squashes and bounces on top of the block. That is why the unported stub
 * left a selection outline with nothing inside it.
 * <p>
 * Faithful to the original two-pass draw: the opaque body in {@code entityCutoutNoCull} (renamed
 * {@code RenderTypes.entityCutout} in 26.2 -- the culled variant is now {@code entityCutoutCull}), then the same
 * geometry again in {@code entityTranslucent} with the jelly texture on top.
 * <p>
 * Two things had to change beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit}
 * split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick -- so the single animation
 *       input, {@code getThumpTime(partialTicks)}, is extracted up front onto {@link GobthumperRenderState}.</li>
 *   <li>{@link GobthumperModel} is a Citadel {@code AdvancedEntityModel}, whose geometry lives in
 *       {@code AdvancedModelBox}es behind an EMPTY vanilla {@code root} ModelPart (see
 *       {@code citadel.client.model.basic.BasicEntityModel}, which passes
 *       {@code new ModelPart(List.of(), Map.of())} to super). {@code SubmitNodeCollector.submitModel} draws
 *       {@code Model#root()}, so submitting this model that way compiles and draws nothing. Geometry therefore
 *       goes through {@link ACEntityRenderHelper#submit} ({@code submitCustomGeometry}), the same route
 *       {@code ACItemstackRenderer} uses for the gobthumper item form.</li>
 * </ul>
 * The pose step is handed to the helper's {@code beforeRender} hook rather than run here: {@code MODEL} is a
 * shared static instance and {@code submitCustomGeometry} defers the draw, so posing up-front would let every
 * gobthumper in view draw with the LAST one's thump phase -- and, because both passes below share the model,
 * the second pass would also overwrite the first's pose before either had drawn.
 */
public class GobthumperBlockRenderer<T extends GobthumperBlockEntity> implements BlockEntityRenderer<T, GobthumperBlockRenderer.GobthumperRenderState> {

    private static final GobthumperModel MODEL = new GobthumperModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gobthumper.png");
    private static final Identifier TEXTURE_JELLY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gobthumper_jelly.png");

    /**
     * ARGB opaque white. 26.2 replaced the four {@code float r,g,b,a} arguments of {@code renderToBuffer} with a
     * single packed ARGB int, and it no longer fixes alpha up: the original's {@code (1F, 1F, 1F, 1)} is
     * {@code 0xFFFFFFFF}, whereas a bare {@code 0xFFFFFF} would draw the whole model fully transparent.
     */
    private static final int WHITE = -1;

    public GobthumperBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public GobthumperRenderState createRenderState() {
        return new GobthumperRenderState();
    }

    @Override
    public void extractRenderState(T gobthumper, GobthumperRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(gobthumper, state, partialTicks, cameraPos, breakProgress);
        state.thumpTime = gobthumper.getThumpTime(partialTicks);
    }

    @Override
    public void submit(GobthumperRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // Copied into a local: the deferred geometry lambdas must not reach back into the state object, which is
        // pooled and re-extracted for another gobthumper before these draws run.
        final float thumpTime = state.thumpTime;
        final Runnable pose = () -> MODEL.setupAnim(null, 0.0F, 0.0F, thumpTime, 0, 0);

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-180));
        // Base pass: the mallet body/stick, lit by the block's own light (was combinedLightIn).
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack,
                RenderTypes.entityCutout(TEXTURE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, WHITE, pose);
        // Jelly pass: the same geometry again with the translucent gum skin over it. entityTranslucent sorts into
        // the translucent phase, so it draws after the cutout pass regardless of submit order here.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack,
                RenderTypes.entityTranslucent(TEXTURE_JELLY), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, WHITE, pose);
        poseStack.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    /*
     * No getRenderBoundingBox override (and none to remove from GobthumperBlockEntity, which never had one on
     * either 1.20.1 or 26.2): every vertex stays inside the block's own unit cube, so NeoForge's default box is
     * already correct. Worst case, with both jiggles at 1: the model spans y 11..24 in model pixels, which the
     * translate(0.5, 1.5, 0.5) + X-180 flip maps to block-local y 0.0..0.8125, and the widest part -- upper_gel
     * at scale 2 on X/Z -- reaches only +-4px, i.e. block-local 0.25..0.75.
     */

    public static class GobthumperRenderState extends BlockEntityRenderState {
        /** {@code GobthumperBlockEntity#getThumpTime(partialTicks)} -- the only animation input the model takes. */
        public float thumpTime;
    }
}
