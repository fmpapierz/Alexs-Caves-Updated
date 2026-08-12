package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.NucleeperModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.NucleeperEnergySwirlLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.NucleeperEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class NucleeperRenderer extends MobRenderer<NucleeperEntity, LivingEntityRenderState, NucleeperModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_glow.png");
    private static final Identifier TEXTURE_GLASS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_glass.png");
    private static final Identifier TEXTURE_BUTTONS_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_buttons_0.png");
    private static final Identifier TEXTURE_BUTTONS_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_buttons_1.png");
    private static final Identifier TEXTURE_BUTTONS_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_buttons_2.png");
    private static final Identifier TEXTURE_EXPLODE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_explode.png");


    public NucleeperRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new NucleeperModel(0.0F), 0.8F);
        this.addLayer(new LayerGlow());
        this.addLayer(new NucleeperEnergySwirlLayer(this));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    /**
     * The green siren-light double cone, drawn while the head is closing. The 1.21.1 original did this in a
     * {@code render()} override before {@code super.render}, in the un-flipped, un-scaled entity frame -- so it
     * stays here rather than moving into a layer (layers run inside super.submit, after the Y flip and the
     * -1.501 translate).
     *
     * <p>The entity comes off the render state's stored source rather than a custom state subclass: this renderer's
     * NucleeperEnergySwirlLayer is an EnergySwirlLayer, whose bound {@code M extends EntityModel<S>} is invariant,
     * and NucleeperModel is typed on LivingEntityRenderState -- so S cannot be narrowed here without re-typing the
     * model, which is not this task's file.
     */
    @Override
    public void submit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        NucleeperEntity entity = ACEntityRenderHelper.source(state, NucleeperEntity.class);
        if (entity != null) {
            float closeProgress = entity.getCloseProgress(ACEntityRenderHelper.partialTick(state));
            if (closeProgress > 0F && entity.isAlive() && !entity.isExploding()) {
                float sq = Mth.sqrt(closeProgress);
                float length = sq * 3;
                float width = (1F - sq) * 1.25F;
                // getSirenPosition reads the model's live pose, and the model is one instance shared by every
                // nucleeper on screen, so pose it for this one first. (super.submit only does that further down,
                // right before it runs the layers.)
                this.model.setupAnim(state);
                Vec3 modelOffset = this.model.getSirenPosition(new Vec3(0, -0.5F, 0));
                poseStack.pushPose();
                poseStack.translate(modelOffset.x, modelOffset.y, modelOffset.z);
                poseStack.mulPose(Axis.YP.rotationDegrees(entity.getSirenAngle(ACEntityRenderHelper.partialTick(state))));
                // The original captured PoseStack.Pose once, drew, then mulPose'd ZN(180) and drew the second cone
                // through that very same (mutated) matrix reference -- so cone two really is at ZN 270, opposite
                // the first. Two pushes express that without relying on the aliasing; submitCustomGeometry
                // snapshots the pose per call.
                poseStack.pushPose();
                poseStack.mulPose(Axis.ZN.rotationDegrees(90));
                submitSirenCone(submitNodeCollector, poseStack, length, width);
                poseStack.popPose();
                poseStack.pushPose();
                poseStack.mulPose(Axis.ZN.rotationDegrees(270));
                submitSirenCone(submitNodeCollector, poseStack, length, width);
                poseStack.popPose();
                poseStack.popPose();
            }
        }
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    /**
     * One shine cone: a QUAD whose last vertex repeats the left corner, i.e. a triangle fading from the opaque
     * origin out to transparent corners. ACRenderTypes.getNucleeperLights() is POSITION_COLOR, so the original's
     * unused xOffset/yOffset parameters and the uv/overlay/normal calls carry no data and are dropped.
     */
    private static void submitSirenCone(SubmitNodeCollector collector, PoseStack poseStack, float length, float width) {
        collector.submitCustomGeometry(poseStack, ACRenderTypes.getNucleeperLights(), (pose, vertexConsumer) -> {
            vertexConsumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(0, 255, 0, 230);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 255, 0, 0);
            vertexConsumer.addVertex(pose, ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 255, 0, 0);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 255, 0, 0);
        });
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, NucleeperModel> {

        public LayerGlow() {
            super(NucleeperRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            NucleeperEntity entity = ACEntityRenderHelper.source(state, NucleeperEntity.class);
            if (entity == null) {
                return;
            }
            NucleeperModel model = this.getParentModel();
            // submitCustomGeometry DEFERS every draw below, and the parent model is one instance shared by every
            // nucleeper on screen: without re-posing inside the deferred lambda they would all draw with the last
            // one's pose. This is what submitModel does for vanilla models (ModelFeatureRenderer calls setupAnim
            // right before renderToBuffer).
            Runnable pose = () -> model.setupAnim(state);
            float alpha = (float) (1F + Math.sin(state.ageInTicks * 0.3F)) * 0.25F + 0.5F;
            float explodeProgress = entity.getExplodeProgress(ACEntityRenderHelper.partialTick(state));
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha), pose, null);
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(TEXTURE_GLASS),
                    model, state, lightCoords, -1, pose, null);
            Identifier buttons;
            int buttonDiv = entity.tickCount / 5 % 6;
            if (entity.isCharged()) {
                buttonDiv = entity.tickCount / 2 % 6;
            }
            if (buttonDiv < 2) {
                buttons = TEXTURE_BUTTONS_0;
            } else if (buttonDiv < 4) {
                buttons = TEXTURE_BUTTONS_1;
            } else {
                buttons = TEXTURE_BUTTONS_2;
            }
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(buttons),
                    model, state, lightCoords, -1, pose, null);
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EXPLODE),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, explodeProgress), pose, null);
        }
    }
}
