package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CandyCaneHookModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.CandyCaneHookEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.GumWormSegmentEntity;
import com.github.alexmodguy.alexscaves.server.item.CandyCaneHookItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
// TODO(26.2-render): MultiBufferSource removed in 26.2; licorice string must be re-submitted via SubmitNodeCollector.
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

public class CandyCaneHookRenderer extends EntityRenderer<CandyCaneHookEntity, CandyCaneHookRenderer.RenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candy_cane_hook.png");
    private static final CandyCaneHookModel MODEL = new CandyCaneHookModel();

    private static final float LICORICE_COLOR_1_R = 80 / 255F;
    private static final float LICORICE_COLOR_1_G = 0;
    private static final float LICORICE_COLOR_1_B = 104 / 255F;
    private static final float LICORICE_COLOR_2_R = 34 / 255F;
    private static final float LICORICE_COLOR_2_G = 0;
    private static final float LICORICE_COLOR_2_B = 45 / 255F;

    public CandyCaneHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    /**
     * The string's anchor at the player's hand depends on the camera (first person leans on the near plane and
     * the FOV) and on the swing animation, so it is resolved here and stored as an offset — exactly how vanilla's
     * own {@code FishingHookRenderer} handles the same problem in 26.2.
     */
    @Override
    public void extractRenderState(CandyCaneHookEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.lineOriginOffset = null;
        Player player = entity.getPlayerOwner();
        if (player == null) {
            return;
        }
        int i = 0;
        if (entity.getHandLaunchedFrom() == InteractionHand.MAIN_HAND) {
            i = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        } else if (entity.getHandLaunchedFrom() == InteractionHand.OFF_HAND) {
            i = player.getMainArm() == HumanoidArm.LEFT ? 1 : -1;
        }
        float f = player.getAttackAnim(partialTicks);
        float f1 = Mth.sin(Mth.sqrt(f) * (float) Math.PI);
        float f2 = Mth.lerp(partialTicks, player.yBodyRotO, player.yBodyRot) * ((float) Math.PI / 180F);
        boolean wormRiding = player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof CandyCaneHookItem
                && CandyCaneHookItem.isActive(player.getItemInHand(InteractionHand.MAIN_HAND))
                && player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof CandyCaneHookItem
                && CandyCaneHookItem.isActive(player.getItemInHand(InteractionHand.OFF_HAND))
                && player.getVehicle() instanceof GumWormSegmentEntity;
        float rightWiggle = -Math.min(player.xxa, 0F) * (float) Math.sin(player.tickCount + AlexsCaves.PROXY.getPartialTicks());
        float leftWiggle = Math.max(player.xxa, 0F) * (float) Math.sin(player.tickCount + AlexsCaves.PROXY.getPartialTicks());
        float wiggle = i == 1 ? rightWiggle : i == -1 ? leftWiggle : 0;
        double d0 = Mth.sin(f2);
        double d1 = Mth.cos(f2);
        double d2 = (double) i * (wormRiding ? 0.45D : 0.35D);
        double d4;
        double d5;
        double d6;
        float f3;
        if ((this.entityRenderDispatcher.options == null || this.entityRenderDispatcher.options.getCameraType().isFirstPerson()) && player == Minecraft.getInstance().player) {
            float fov = this.entityRenderDispatcher.options.fov().get().intValue();
            double d7 = 960.0D / fov;
            Vec3 vec3 = this.entityRenderDispatcher.camera.getNearPlane(fov).getPointOnPlane((float) i * 0.7F, -0.5F);
            vec3 = vec3.scale(d7);
            vec3 = vec3.yRot(f1 * 0.5F);
            vec3 = vec3.xRot(-f1 * 0.7F);
            d4 = Mth.lerp(partialTicks, player.xo, player.getX()) + vec3.x;
            d5 = Mth.lerp(partialTicks, player.yo, player.getY()) + vec3.y;
            d6 = Mth.lerp(partialTicks, player.zo, player.getZ()) + vec3.z;
            f3 = player.getEyeHeight();
        } else {
            double yDown = wormRiding ? -0.2D + 0.15D * wiggle : 0.55D;
            d4 = Mth.lerp(partialTicks, player.xo, player.getX()) - d1 * d2 - d0 * 0.45D;
            d5 = player.yo + (double) player.getEyeHeight() + (player.getY() - player.yo) * (double) partialTicks - yDown;
            d6 = Mth.lerp(partialTicks, player.zo, player.getZ()) - d0 * d2 + d1 * 0.45D;
            f3 = player.isCrouching() ? -0.1875F : 0.0F;
        }
        double d9 = Mth.lerp(partialTicks, entity.xo, entity.getX());
        double d10 = Mth.lerp(partialTicks, entity.yo, entity.getY()) + 0.25D;
        double d8 = Mth.lerp(partialTicks, entity.zo, entity.getZ());
        state.lineOriginOffset = new Vec3((float) (d4 - d9), (float) (d5 - d10) + f3, (float) (d6 - d8));
        state.lineEnd = new Vec3(0F, 0.15F, -0.45F)
                .xRot((float) Math.toRadians(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())))
                .yRot((float) Math.toRadians(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot())));
        // Verbatim from the 1.21.1 original, offsets and all: it sampled brightness at BlockPos.containing of
        // these two OFFSETS rather than of world positions, so the strand's light is effectively fixed near the
        // world origin. Kept as-is rather than silently changing how the string is lit.
        BlockPos fromPos = BlockPos.containing(state.lineOriginOffset);
        BlockPos toPos = BlockPos.containing(state.lineEnd);
        state.blockLightFrom = entity.level().getBrightness(LightLayer.BLOCK, fromPos);
        state.blockLightTo = entity.level().getBrightness(LightLayer.BLOCK, toPos);
        state.skyLightFrom = entity.level().getBrightness(LightLayer.SKY, fromPos);
        state.skyLightTo = entity.level().getBrightness(LightLayer.SKY, toPos);
    }

    @Override
    public boolean shouldRender(CandyCaneHookEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            Entity owner = entity.getOwner();
            if (owner != null) {
                Vec3 vec31 = entity.getPosition(1.0F);
                Vec3 vec32 = owner.getPosition(1.0F);
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec32.x, vec32.y, vec32.z));
            }
            return false;
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        CandyCaneHookEntity entity = ACEntityRenderHelper.source(state, CandyCaneHookEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick(state);
        // ---- hook model (ported verbatim from the 1.21.1 render()) ----
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XN.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));
        poseStack.translate(0.0D, 1.5F, -0.15D);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        float ageInTicks = entity.tickCount + partialTicks;
        // 26.2: RenderType.entityCutoutNoCull -> RenderTypes.entityCutout (no NoCull variant exists);
        // color -1 = plain white opaque, matching the original renderToBuffer(... -1). MODEL is a shared static
        // and submitCustomGeometry defers, so it is posed inside the draw.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1,
                () -> MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F));
        poseStack.popPose();

        if (state.lineOriginOffset != null) {
            poseStack.pushPose();
            renderLicoriceString(state, poseStack, submitNodeCollector);
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    /** The tapered, two-tone strand from the hook back to the player's hand. */
    private void renderLicoriceString(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        Vec3 fromVec = state.lineOriginOffset;
        poseStack.pushPose();
        poseStack.translate(fromVec.x, fromVec.y, fromVec.z);
        float f = (float) (state.lineEnd.x - fromVec.x);
        float f1 = (float) (state.lineEnd.y - fromVec.y);
        float f2 = (float) (state.lineEnd.z - fromVec.z);
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            for (int i1 = 0; i1 <= 32; ++i1) {
                float width = 0.07F - (i1 / 32F) * 0.035F;
                addLicoriceStringVertexPair(vertexConsumer, matrix4f, f, f1, f2, state.blockLightFrom, state.blockLightTo,
                        state.skyLightFrom, state.skyLightTo, 0.2F, width, width, width, i1);
            }
        });
        poseStack.popPose();
    }

    private static void addLicoriceStringVertexPair(VertexConsumer vertexConsumer, Matrix4f matrix4f, float x, float y, float z, int blockLightFrom, int blockLightTo, int skyLightFrom, int skyLightTo, float height, float yWidth, float xWidth, float zWidth, int vertIndex) {
        float f = (float) vertIndex / 32.0F;
        int i = (int) Mth.lerp(f, (float) blockLightFrom, (float) blockLightTo);
        int j = (int) Mth.lerp(f, (float) skyLightFrom, (float) skyLightTo);
        int k = LightCoordsUtil.pack(i, j);
        boolean colorScheme = vertIndex % 2 == 0;
        float f2 = colorScheme ? LICORICE_COLOR_1_R : LICORICE_COLOR_2_R;
        float f3 = colorScheme ? LICORICE_COLOR_1_G : LICORICE_COLOR_2_G;
        float f4 = colorScheme ? LICORICE_COLOR_1_B : LICORICE_COLOR_2_B;
        float f5 = x * f;
        float f6 = y < 0.0F ? y * f * f : y - y * (1.0F - f) * (1.0F - f);
        float f7 = z * f;
        vertexConsumer.addVertex(matrix4f, f5 - xWidth, f6 + yWidth, f7 + zWidth).setColor(f2, f3, f4, 1.0F).setLight(k);
        vertexConsumer.addVertex(matrix4f, f5 + xWidth, f6 + height - yWidth, f7 - zWidth).setColor(f2, f3, f4, 1.0F).setLight(k);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends EntityRenderState {
        /** Offset from the hook to the player's hand, or null when the hook has no player owner (no string). */
        public @Nullable Vec3 lineOriginOffset;
        public Vec3 lineEnd = Vec3.ZERO;
        public int blockLightFrom;
        public int blockLightTo;
        public int skyLightFrom;
        public int skyLightTo;
    }
}
