package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.MineGuardianModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.MineGuardianEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class MineGuardianRenderer extends MobRenderer<MineGuardianEntity, MineGuardianRenderer.RenderState, MineGuardianModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian.png");
    private static final Identifier TEXTURE_SLEEPING = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_sleeping.png");
    private static final Identifier TEXTURE_EYE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_eye.png");
    private static final Identifier TEXTURE_EXPLODE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_explode.png");


    public MineGuardianRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new MineGuardianModel(), 0.8F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(MineGuardianEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.eyeClosed = entity.isEyeClosed();
        state.exploding = entity.isExploding();
        state.alive = entity.isAlive();
        state.scanProgress = entity.getScanProgress(partialTicks);
        state.explodeProgress = entity.getExplodeProgress(partialTicks);
    }

    @Override
    protected void scale(RenderState state, PoseStack poseStack) {
        poseStack.scale(1.5F, 1.5F, 1.5F);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.eyeClosed ? TEXTURE_SLEEPING : TEXTURE;
    }

    private static void shineOriginVertex(VertexConsumer consumer, PoseStack.Pose pose) {
        consumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(230, 0, 0, 230);
    }

    private static void shineLeftCornerVertex(VertexConsumer consumer, PoseStack.Pose pose, float length, float width) {
        consumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(255, 0, 0, 0);
    }

    private static void shineRightCornerVertex(VertexConsumer consumer, PoseStack.Pose pose, float length, float width) {
        consumer.addVertex(pose, ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(255, 0, 0, 0);
    }

    /**
     * The red scan cone, drawn from the eye toward whatever the guardian is scanning. The 1.21.1 original drew it
     * from {@code render(...)} after {@code super.render(...)}; the pose stack is at the entity origin at the same
     * point here, so the transform chain is carried over unchanged.
     */
    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        float scanProgress = state.scanProgress;
        if (scanProgress > 0F && state.alive && !state.exploding) {
            // ageInTicks is tickCount + partialTicks, i.e. exactly the original's `ticks`; bodyRot is the
            // yBodyRotO -> yBodyRot rotLerp the original computed by hand.
            float ticks = state.ageInTicks;
            float length = (float) (scanProgress * (4 + Math.sin(ticks * 0.2F + 2)));
            float width = scanProgress * scanProgress * 1F;
            float extraX = (float) (scanProgress * (Math.sin(ticks * 0.1F) * 3));
            poseStack.pushPose();
            poseStack.translate(0, 0.5F, 0);
            poseStack.mulPose(Axis.YN.rotationDegrees(state.bodyRot));
            poseStack.translate(extraX * 0.5F / 16F, 0.25F, 0.75F);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) (Math.sin(ticks * 0.1F) * 32 * scanProgress)));
            // translateToEye reads the model boxes, so the shared model must hold THIS entity's pose right now:
            // submitCustomGeometry captures the matrix eagerly even though it emits the vertices later.
            this.model.setupAnim(state);
            this.model.translateToEye(poseStack);
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.mulPose(Axis.YP.rotationDegrees(90));
            poseStack.translate(0F, -0.5F, 0F);
            // submarine_lights is POSITION_COLOR, so position + colour is the whole vertex; the fourth vertex
            // repeats the left corner because the type draws QUADS (as in the 1.21.1 original).
            submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getSubmarineLights(), (pose, vertexConsumer) -> {
                shineOriginVertex(vertexConsumer, pose);
                shineLeftCornerVertex(vertexConsumer, pose, length, width);
                shineRightCornerVertex(vertexConsumer, pose, length, width);
                shineLeftCornerVertex(vertexConsumer, pose, length, width);
            });
            poseStack.popPose();
            poseStack.popPose();
        }
    }

    public static class RenderState extends LivingEntityRenderState {
        public boolean eyeClosed;
        public boolean exploding;
        public boolean alive;
        public float scanProgress;
        public float explodeProgress;
    }

    class LayerGlow extends RenderLayer<RenderState, MineGuardianModel> {

        public LayerGlow() {
            super(MineGuardianRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            MineGuardianModel model = this.getParentModel();
            if (!state.eyeClosed) {
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_EYE),
                        model, state, lightCoords, -1);
            }
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EXPLODE),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, state.explodeProgress));
        }
    }
}
