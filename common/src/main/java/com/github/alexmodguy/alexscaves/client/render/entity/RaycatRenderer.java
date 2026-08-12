package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.RaycatModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.living.RaycatEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

public class RaycatRenderer extends MobRenderer<RaycatEntity, RaycatRenderer.RenderState, RaycatModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raycat.png");
    private static final Identifier TEXTURE_BODY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raycat_body.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raycat_eyes.png");

    private boolean sepia;

    public RaycatRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new RaycatModel(), 0.4F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    /**
     * The absorb beam is aimed at another entity, so every input to it (the absorb amount, the target and its
     * interpolated position) lives on the entity and has to be resolved into the render state here -- {@code submit}
     * only sees the state. The angles/length/width are exactly the 1.21.1 maths, just evaluated one phase earlier.
     */
    @Override
    public void extractRenderState(RaycatEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.absorbBeam = false;
        float absorbAmount = entity.getAbsorbAmount(partialTicks);
        Entity absorbTarget = entity.getAbsorbTarget();
        if (absorbAmount > 0F && entity.isAlive() && absorbTarget != null) {
            Vec3 to = absorbTarget.getPosition(partialTicks).add(0, absorbTarget.getBbHeight() * 0.5F, 0);
            Vec3 toTranslate = to.subtract(entity.getPosition(partialTicks).add(0, entity.getBbHeight() * 0.5F, 0));
            state.absorbBeam = true;
            state.absorbBeamYRot = ((float) Mth.atan2(toTranslate.x, toTranslate.z)) * 180.0F / (float) Math.PI;
            state.absorbBeamXRot = -(float) (Mth.atan2(toTranslate.y, toTranslate.horizontalDistance()) * (double) (180F / (float) Math.PI));
            state.absorbBeamLength = (float) toTranslate.length() * absorbAmount;
            state.absorbBeamWidth = absorbAmount * 0.8F;
        }
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        Identifier texture = this.getTextureLocation(state);
        if (forceTransparent) {
            return RenderTypes.entityTranslucentCullItemTarget(texture);
        } else if (isBodyVisible) {
            // In the book the body is left to LayerGlow's sepia pass; in world it is the irradiated glow type when
            // the radiation glow effect is on, plain entity translucent when it is off.
            return sepia ? null : AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()
                    ? ACRenderTypes.getRadiationGlow(texture) : RenderTypes.entityTranslucent(texture);
        } else {
            return appearGlowing ? RenderTypes.outline(texture) : null;
        }
    }

    public void renderTriggerEffects() {
        if (!sepia && AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
            PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
        }
    }

    /**
     * The 1.21.1 {@code render()} override, in submit form: arm the irradiated post effect, then draw the green
     * absorb-beam cone toward the absorb target before the body, in the un-flipped, un-scaled entity frame (the
     * cone must stay here rather than move into a layer -- layers run inside super.submit, after the Y flip and the
     * -1.501 translate).
     */
    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        renderTriggerEffects();
        if (state.absorbBeam) {
            float length = state.absorbBeamLength;
            float width = state.absorbBeamWidth;
            poseStack.pushPose();
            poseStack.translate(0, state.boundingBoxHeight * 0.5F, 0);
            poseStack.mulPose(Axis.XP.rotationDegrees(state.absorbBeamXRot));
            poseStack.mulPose(Axis.YP.rotationDegrees(state.absorbBeamYRot - 90));
            poseStack.pushPose();
            poseStack.mulPose(Axis.XN.rotationDegrees(90));
            poseStack.mulPose(Axis.ZN.rotationDegrees(90));
            // A QUAD whose last vertex repeats the left corner, i.e. a triangle fading from the opaque green origin
            // out to transparent corners. getNucleeperLights() is POSITION_COLOR, so there is nothing else to set.
            submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getNucleeperLights(), (pose, vertexConsumer) -> {
                Matrix4f matrix4f = pose.pose();
                shineOriginVertex(vertexConsumer, matrix4f);
                shineLeftCornerVertex(vertexConsumer, matrix4f, length, width);
                shineRightCornerVertex(vertexConsumer, matrix4f, length, width);
                shineLeftCornerVertex(vertexConsumer, matrix4f, length, width);
            });
            poseStack.popPose();
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private static void shineOriginVertex(VertexConsumer vertexConsumer, Matrix4f matrix4f) {
        vertexConsumer.addVertex(matrix4f, 0.0F, 0.0F, 0.0F).setColor(0, 255, 0, 255);
    }

    private static void shineLeftCornerVertex(VertexConsumer vertexConsumer, Matrix4f matrix4f, float length, float width) {
        vertexConsumer.addVertex(matrix4f, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 255, 0, 0);
    }

    private static void shineRightCornerVertex(VertexConsumer vertexConsumer, Matrix4f matrix4f, float length, float width) {
        vertexConsumer.addVertex(matrix4f, ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 255, 0, 0);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE_BODY;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    boolean isSepia() {
        return this.sepia;
    }

    public static class RenderState extends LivingEntityRenderState {
        public boolean absorbBeam;
        public float absorbBeamXRot;
        public float absorbBeamYRot;
        public float absorbBeamLength;
        public float absorbBeamWidth;
    }

    class LayerGlow extends RenderLayer<RenderState, RaycatModel> {

        public LayerGlow() {
            super(RaycatRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            RaycatModel model = this.getParentModel();
            // submitCustomGeometry DEFERS both draws below and the parent model is one instance shared by every
            // raycat on screen, so it is re-posed inside each deferred lambda -- what submitModel does for vanilla
            // models (ModelFeatureRenderer calls setupAnim right before renderToBuffer).
            Runnable pose = () -> model.setupAnim(state);
            boolean useSepia = RaycatRenderer.this.sepia;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                    useSepia ? ACRenderTypes.getBookWidget(TEXTURE, true) : RenderTypes.entityCutout(TEXTURE),
                    model, state, lightCoords, -1, pose, null);
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                    useSepia ? ACRenderTypes.getBookWidget(TEXTURE_EYES, true) : ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EYES),
                    model, state, lightCoords, -1, pose, null);
        }
    }
}
