package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BoundroidWinchModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.BoundroidWinchEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class BoundroidWinchRenderer extends MobRenderer<BoundroidWinchEntity, BoundroidWinchRenderer.RenderState, BoundroidWinchModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid_winch.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid_winch_glow.png");
    private static final Identifier TEXTURE_CHAIN = Identifier.withDefaultNamespace("textures/block/iron_chain.png");
    public static final int MAX_CHAIN_SEGMENTS = 256;

    public BoundroidWinchRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new BoundroidWinchModel(), 0.3F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(BoundroidWinchEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // The dangling chain is entity-derived; the model-space part of it (getChainPosition) can only be read
        // once the model has been posed, so it is finished off in submit().
        state.chainRenderFrom = entity.getPosition(partialTicks);
        state.chainFrom = entity.getChainFrom(partialTicks);
        state.chainTo = entity.getChainTo(partialTicks);
    }

    @Override
    public boolean shouldRender(BoundroidWinchEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            Entity weapon = entity.getHead();
            if (weapon != null) {
                Vec3 vec3 = entity.position();
                Vec3 vec31 = weapon.position();
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec3.x, vec3.y, vec3.z));
            }
            return false;
        }
    }

    @Override
    protected void setupRotations(RenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        // The 1.21.1 original replaced setupRotations outright (it never called super), so the winch applies no
        // body-yaw rotation at all -- only the Dinnerbone/Grumm flip. Kept verbatim, including the original's
        // un-scaled bounding-box height (vanilla 26.2 divides by entityScale here; the mod did not).
        if (state.isUpsideDown) {
            poseStack.translate(0.0F, state.boundingBoxHeight + 0.1F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        // Mirrors the original render(): the chain is drawn after super, at the un-rotated entity origin, and
        // getChainPosition reads the pose super.submit just applied (LivingEntityRenderer#submit -> setupAnim).
        Vec3 translateFrom = state.chainRenderFrom;
        Vec3 modelOffset = this.getModel().getChainPosition(new Vec3(0, 0.1F, 0));
        Vec3 chainTo = state.chainTo.subtract(translateFrom);
        Vec3 chainFrom = state.chainFrom.add(modelOffset).subtract(translateFrom).subtract(chainTo);
        int lightCoords = state.lightCoords;
        int overlayHurtEffect = LivingEntityRenderer.getOverlayCoords(state, this.getWhiteOverlayProgress(state));
        poseStack.pushPose();
        poseStack.translate(chainTo.x, chainTo.y, chainTo.z);
        // 26.2 renamed entityCutoutNoCull to entityCutout (entityCutoutCull is the culled variant), so this is the
        // render type the original used. The chain is raw quads rather than a model, so it goes through
        // submitCustomGeometry directly instead of ACEntityRenderHelper.
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE_CHAIN), (pose, buffer) -> {
            PoseStack chainStack = new PoseStack();
            chainStack.last().set(pose);
            renderChain(chainFrom, chainStack, buffer, lightCoords, overlayHurtEffect);
        });
        poseStack.popPose();
    }

    private double modifyVecAngle(double dimension) {
        float abs = (float) Math.abs(dimension);
        return Math.signum(dimension) * Mth.clamp(Math.pow(abs, 0.1), 0.01 * abs, abs);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static void renderChain(Vec3 to, PoseStack poseStack, VertexConsumer buffer, int packedLightIn, int overlayCoords) {
        double d = to.horizontalDistance();
        float rotY = (float) (Mth.atan2(to.x, to.z) * (double) (180F / (float) Math.PI));
        float rotX = (float) (-(Mth.atan2(to.y, d) * (double) (180F / (float) Math.PI))) - 90.0F;
        float chainWidth = 3F / 16F;
        float chainOffset = chainWidth * -0.5F;
        float chainLength = (float) to.length();
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        poseStack.mulPose(Axis.XP.rotationDegrees(rotX));
        poseStack.translate(0, -chainLength, 0);
        PoseStack.Pose posestack$pose = poseStack.last();
        Matrix4f matrix4f = posestack$pose.pose();
        //x links
        buffer.addVertex(matrix4f, chainOffset, 0, 0).setColor(255, 255, 255, 255).setUv((float) 0, (float) chainLength).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        buffer.addVertex(matrix4f, chainWidth + chainOffset, 0, 0).setColor(255, 255, 255, 255).setUv((float) chainWidth, (float) chainLength).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        buffer.addVertex(matrix4f, chainWidth + chainOffset, chainLength, 0).setColor(255, 255, 255, 255).setUv((float) chainWidth, (float) 0).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        buffer.addVertex(matrix4f, chainOffset, chainLength, 0).setColor(255, 255, 255, 255).setUv((float) 0, (float) 0).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        float pixelSkip = 2.5F / 16F;
        //z links
        buffer.addVertex(matrix4f, 0, pixelSkip, chainOffset).setColor(255, 255, 255, 255).setUv((float) chainWidth, (float) chainLength + pixelSkip).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        buffer.addVertex(matrix4f, 0, pixelSkip, chainWidth + chainOffset).setColor(255, 255, 255, 255).setUv((float) chainWidth * 2, (float) chainLength + pixelSkip).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        buffer.addVertex(matrix4f, 0, chainLength + pixelSkip, chainWidth + chainOffset).setColor(255, 255, 255, 255).setUv((float) chainWidth * 2, (float) pixelSkip).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        buffer.addVertex(matrix4f, 0, chainLength + pixelSkip, chainOffset).setColor(255, 255, 255, 255).setUv((float) chainWidth, (float) pixelSkip).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        poseStack.popPose();
    }

    public static class RenderState extends LivingEntityRenderState {
        /** Interpolated entity position, i.e. the original's {@code translateFrom}. */
        public Vec3 chainRenderFrom = Vec3.ZERO;
        /** World-space {@code BoundroidWinchEntity#getChainFrom}. */
        public Vec3 chainFrom = Vec3.ZERO;
        /** World-space {@code BoundroidWinchEntity#getChainTo}. */
        public Vec3 chainTo = Vec3.ZERO;
    }

    class LayerGlow extends RenderLayer<RenderState, BoundroidWinchModel> {

        public LayerGlow() {
            super(BoundroidWinchRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            float alpha = (float) (1F + Math.sin(state.ageInTicks * 0.1F + 2F)) * 0.1F + 0.5F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW),
                    this.getParentModel(), state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
        }
    }
}
