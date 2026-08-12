package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.citadel.client.model.basic.BasicEntityModel;
import com.github.alexmodguy.alexscaves.client.model.SauropodBaseModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.blockentity.AmberMonolithBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)} / {@code renderEntityInAmber(...)}.
 * <p>
 * The amber monolith block DOES have its own block model ({@code assets/alexscaves/models/block/amber_monolith.json},
 * a hollow translucent amber cube), so the block was never invisible -- what the unported stub lost was the mob
 * frozen inside it. This renderer draws only that mob: the block entity's upcoming spawn type, posed at rest,
 * tinted dark amber, slowly spinning and bobbing inside the cube.
 * <p>
 * Three things had to change beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit}
 * split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no Level, no partialTick -- and the
 *       display entity is needed to build the drawable. So the whole "which mob, which model, which texture,
 *       what pose" question is answered in {@link #extractDisplayEntity} and stashed on
 *       {@link AmberMonolithRenderState}.</li>
 *   <li>1.20's {@code LivingEntityRenderer#getModel()} + {@code Model#setupAnim(entity, limbSwing, …)} +
 *       {@code Model#renderToBuffer} + {@code MultiBufferSource} are gone. The equivalent is to extract the
 *       display entity's {@link LivingEntityRenderState} (a fresh object per call -- see
 *       {@code EntityRenderer#createRenderState(T, float)}), blank the fields the original blanked on the live
 *       entity, and submit the model against that state.</li>
 *   <li>Most AC mobs use Citadel models, whose geometry lives in {@code AdvancedModelBox}es behind an EMPTY
 *       vanilla {@code root} ModelPart, so {@code submitModel} would compile and draw nothing (see
 *       {@code LivingEntityRendererModelMixin}, which forces the same detour for living entities). Citadel
 *       models therefore go through {@link ACEntityRenderHelper#submit} ({@code submitCustomGeometry});
 *       vanilla models keep the normal {@code submitModel} path.</li>
 * </ul>
 */
public class AmberMonolithBlockRenderer<T extends AmberMonolithBlockEntity> implements BlockEntityRenderer<T, AmberMonolithBlockRenderer.AmberMonolithRenderState> {

    /**
     * The pre-26.2 draw passed a bare {@code 240} as packedLight, i.e. block light 15 / sky light 0.
     * {@code pack} spells that out.
     */
    private static final int AMBER_LIGHT = LightCoordsUtil.pack(15, 0);

    /**
     * The dark amber tint the original passed to {@code renderToBuffer(…, 0.3F, 0.16F, 0.2F, transparency)} with
     * {@code transparency == 1.0F}. 26.2 takes one packed ARGB int instead of four floats, and a bare RGB
     * constant would be alpha 0 (i.e. invisible), so the alpha is written explicitly.
     */
    private static final int AMBER_TINT = ARGB.colorFromFloat(1.0F, 0.3F, 0.16F, 0.2F);

    /** The original's frozen {@code setupAnim(living, 0, 0, -0.1F, 0, 0)} age. */
    private static final float FROZEN_AGE_IN_TICKS = -0.1F;

    public AmberMonolithBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public AmberMonolithRenderState createRenderState() {
        return new AmberMonolithRenderState();
    }

    @Override
    public void extractRenderState(T amber, AmberMonolithRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(amber, state, partialTicks, cameraPos, breakProgress);
        state.ageInTicks = amber.tickCount + partialTicks;
        state.spin = amber.getRotation(partialTicks);
        // Render states are reused frame to frame, so every display field is cleared before it is re-derived.
        state.displayEntityState = null;
        state.displayModel = null;
        state.displayTexture = null;
        state.fitScale = 0.45F;
        state.entityScale = 1.0F;
        extractDisplayEntity(amber, state, partialTicks);
    }

    /**
     * Extracts the mob the monolith is about to spawn so {@code submit()} can draw it inside the amber.
     * <p>
     * Only {@link LivingEntityRenderer} exposes {@code getModel()}, and a Model is what drawing with an explicit
     * RenderType needs -- so, exactly as the pre-26.2 original did (it drew nothing unless
     * {@code entityIn instanceof LivingEntity} AND {@code render instanceof LivingEntityRenderer}), a monolith
     * whose spawn type is not a living entity shows plain empty amber.
     */
    private static void extractDisplayEntity(AmberMonolithBlockEntity amber, AmberMonolithRenderState state, float partialTicks) {
        Level level = amber.getLevel();
        if (level == null) {
            return;
        }
        // The original read Minecraft.getInstance().level here; inside a BER the block entity's own level IS the
        // client level, and it cannot be null at this point unlike the Minecraft-wide field.
        Entity display = amber.getDisplayEntity(level);
        if (!(display instanceof LivingEntity living)) {
            return;
        }
        // 26.2: Entity.getId() THROWS ("Tried to access entity ID before ID assignment") while the id is still
        // its default 0 (Entity.java:381-387), and LivingEntityRenderer.extractRenderState always reaches it via
        // ItemModelResolver.updateForLiving, which uses it as the held-item model's random seed. The display
        // entity is created by AmberMonolithBlockEntity#getDisplayEntity and never added to a level, so it is
        // never assigned an id and EVERY extract would throw -- the same trap HologramProjectorBlockRenderer hit
        // and documents. In 1.20 getId() simply returned the 0. Nothing looks this entity up by id (it is not in
        // the level), so any stable non-zero value serves; derive it from the monolith so it does not change
        // per frame and re-roll the item model seed.
        display.setId(displaySeedId(amber));
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        // getRenderer is a plain map lookup and can return null; instanceof covers that too.
        if (!(dispatcher.getRenderer(display) instanceof LivingEntityRenderer<?, ?, ?> livingRenderer)) {
            return;
        }
        Model<?> model = livingRenderer.getModel();
        if (model == null) {
            return;
        }
        EntityRenderState extracted;
        try {
            extracted = dispatcher.extractEntity(display, partialTicks);
        } catch (Throwable throwable) {
            // extractEntity rethrows anything as a ReportedException -- a hard crash report, not a null
            // (EntityRenderDispatcher.java:132-145). The display entity is never added to the level or ticked,
            // which is an input a third-party renderer may not expect, so a failure here drops the figure
            // instead of the game. The pre-26.2 code built a crash report at DRAW time for the same reason;
            // in the submit pipeline the risky work is all here.
            return;
        }
        if (!(extracted instanceof LivingEntityRenderState livingState)) {
            return;
        }
        Identifier texture = textureFor(livingRenderer, livingState);
        if (texture == null) {
            return;
        }
        // The original zeroed the live entity's rotation fields (xRot/yRot/yHeadRot/yBodyRot) around the draw and
        // restored them afterwards. In 26.2 the equivalent is to zero the EXTRACTED state, which is a private
        // copy and safe to edit -- the entity itself is never touched.
        livingState.lightCoords = AMBER_LIGHT;
        livingState.outlineColor = EntityRenderState.NO_OUTLINE;
        livingState.nameTag = null;
        livingState.scoreText = null;
        livingState.displayFireAnimation = false;
        livingState.shadowRadius = 0.0F;
        livingState.shadowPieces.clear();
        // setupAnim(living, 0.0F, 0.0F, -0.1F, 0.0F, 0.0F): limbSwing, limbSwingAmount, ageInTicks, netHeadYaw,
        // headPitch. The AC bridge maps netHeadYaw <- yRot and headPitch <- xRot (see
        // SauropodBaseModel#setupAnim(T)), so the mapping below is exact.
        livingState.walkAnimationPos = 0.0F;
        livingState.walkAnimationSpeed = 0.0F;
        livingState.ageInTicks = FROZEN_AGE_IN_TICKS;
        livingState.bodyRot = 0.0F;
        livingState.yRot = 0.0F;
        livingState.xRot = 0.0F;
        // Was `humanoidModel.crouching = false` -- 26.2 moved the flag off HumanoidModel onto HumanoidRenderState.
        // model.young / model.riding / model.attackTime moved the same way (isBaby / isPassenger / attackTime) and
        // are already filled in correctly by the extract above, so they are left alone as the original left them.
        if (livingState instanceof HumanoidRenderState humanoidState) {
            humanoidState.isCrouching = false;
        }
        state.displayEntityState = livingState;
        state.displayModel = model;
        state.displayTexture = texture;
        state.entityScale = living.getScale();
        // Shrink to fit inside the 1x1x1 amber cube, exactly as the original did.
        float fit = 0.45F;
        float largestSide = Math.max(display.getBbWidth(), display.getBbHeight());
        if ((double) largestSide > 1.0D) {
            fit /= largestSide * 1.5F;
        }
        state.fitScale = fit;
    }

    /** Stable, non-zero stand-in entity id for the display entity (see extractDisplayEntity). */
    private static int displaySeedId(AmberMonolithBlockEntity amber) {
        int seed = amber.getBlockPos().hashCode();
        return seed == 0 ? 1 : seed;
    }

    // The cast is unchecked but sound: the state came from the same dispatcher lookup that produced this
    // renderer, so it is exactly the S that getTextureLocation expects. A mismatched pair would only surface as
    // a ClassCastException at draw time, far from here.
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Nullable
    private static Identifier textureFor(LivingEntityRenderer<?, ?, ?> renderer, LivingEntityRenderState state) {
        try {
            return ((LivingEntityRenderer) renderer).getTextureLocation(state);
        } catch (Throwable throwable) {
            return null;
        }
    }

    @Override
    public void submit(AmberMonolithRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        LivingEntityRenderState displayState = state.displayEntityState;
        Model<?> model = state.displayModel;
        Identifier texture = state.displayTexture;
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.65F, 0.5F);
        if (displayState != null && model != null && texture != null) {
            // Copied into locals: the deferred geometry lambda must not reach back into the block entity's
            // render state, which is overwritten on the next extract.
            final float fit = state.fitScale;
            final float entityScale = state.entityScale;
            poseStack.translate(0.0F, fit * 1.5F - 1.25F + (float) (Math.cos(state.ageInTicks * 0.05) * 0.05F), 0.0F);
            poseStack.scale(fit, fit, fit);
            poseStack.mulPose(Axis.YP.rotationDegrees(state.spin));
            poseStack.pushPose();
            // As the original: flip onto the model's Y-down axis and apply the entity's own scale.
            poseStack.scale(entityScale, -entityScale, entityScale);
            submitInAmber(submitNodeCollector, poseStack, model, displayState, texture);
            poseStack.popPose();
        }
        poseStack.popPose();
        // The original ended renderEntityInAmber with Minecraft.getInstance().getMainRenderTarget().bindWrite(false),
        // a 1.20-era guard against a renderer having left a different framebuffer bound mid-draw. submit() only
        // records draw commands -- nothing binds a render target here -- so it has no 26.2 equivalent and is dropped.
    }

    /**
     * Draws the model with the amber tint. Citadel models must NOT go through {@code submitModel}: their
     * geometry hangs off {@code AdvancedModelBox}es while {@code Model#root()} is empty
     * ({@code BasicEntityModel} line 35), so {@code submitModel} would draw nothing at all.
     * <p>
     * On that path the pose has to be applied inside the deferred lambda: the model instance is the one owned by
     * the entity's real renderer and is shared with every live mob of that type in view, and
     * {@code submitCustomGeometry} defers the draw -- posing it here would let the last poser win.
     * {@code submitModel} has the same hazard and solves it the same way (it calls {@code setupAnim(state)} at
     * draw time), which is why the vanilla branch needs nothing extra.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void submitInAmber(SubmitNodeCollector collector, PoseStack poseStack, Model<?> model, LivingEntityRenderState displayState, Identifier texture) {
        // 1.20's ForgeRenderTypes.getUnlitTranslucent(texture) has no 26.2/NeoForge equivalent; the port's house
        // substitute is RenderTypes.entityTranslucent (see VoidBeingEyeParticle:104-107), with the "unlit" half
        // covered by forcing the lightmap to AMBER_LIGHT -- the same 240 the original passed as packedLight.
        RenderType renderType = RenderTypes.entityTranslucent(texture);
        if (model instanceof BasicEntityModel<?> citadelModel) {
            ACEntityRenderHelper.submit(collector, poseStack, renderType, citadelModel, AMBER_LIGHT,
                    OverlayTexture.NO_OVERLAY, AMBER_TINT, () -> poseFrozen(citadelModel, displayState));
        } else {
            collector.submitModel((Model) model, displayState, poseStack, renderType, AMBER_LIGHT,
                    OverlayTexture.NO_OVERLAY, AMBER_TINT, null, EntityRenderState.NO_OUTLINE, null);
        }
    }

    /**
     * Poses a Citadel model for the frozen-in-amber draw. {@code straighten} is the flag
     * {@link SauropodBaseModel} exposes to skip its leg-IK and neck/tail part chains, which read live per-tick
     * state off the entity -- the display entity is never ticked, so the original set it for exactly this draw
     * and cleared it again. It only affects {@code setupAnim}, so clearing it immediately afterwards (still
     * before the geometry is captured) leaves the real, in-world sauropods untouched.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void poseFrozen(BasicEntityModel<?> model, LivingEntityRenderState displayState) {
        boolean sauropod = model instanceof SauropodBaseModel<?>;
        if (sauropod) {
            ((SauropodBaseModel) model).straighten = true;
        }
        ((Model) model).setupAnim(displayState);
        if (sauropod) {
            ((SauropodBaseModel) model).straighten = false;
        }
    }

    /*
     * No getRenderBoundingBox override, and none is needed: the drawn figure stays inside the monolith's own
     * block. The vertical terms cancel -- the base translate is 1.65, the fit translate adds fit*1.5 - 1.25, and
     * the model root's own 24/16 rotation point subtracts 1.5*fit, leaving the mob's feet at y = 0.4 for every
     * entity size; the fit factor caps the figure at 0.45 blocks tall (0.3 for anything larger than one block)
     * and 0.45 wide, so the top lands near y = 0.9 including the +/-0.05 bob. NeoForge's default box for a block
     * entity is exactly that unit cube, so nothing is ever culled early. AmberMonolithBlockEntity carries no
     * getRenderBoundingBox of its own, so there is no dead 1.20-era override left behind on it either.
     */

    public static class AmberMonolithRenderState extends BlockEntityRenderState {
        /** {@code tickCount + partialTicks}; drives the vertical bob only. */
        public float ageInTicks;
        /** {@code AmberMonolithBlockEntity#getRotation(partialTicks)}, in degrees. */
        public float spin;
        /** Shrink-to-fit factor for the amber cube; 0.45 unless the mob is bigger than one block. */
        public float fitScale = 0.45F;
        /** The display entity's own {@code LivingEntity#getScale()}. */
        public float entityScale = 1.0F;
        /** Display mob, extracted in extractRenderState (submit() has no BlockEntity/Level/partialTick). */
        @Nullable
        public LivingEntityRenderState displayEntityState;
        @Nullable
        public Model<?> displayModel;
        @Nullable
        public Identifier displayTexture;
    }
}
