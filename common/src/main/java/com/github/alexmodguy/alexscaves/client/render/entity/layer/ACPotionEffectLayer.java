package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import com.github.alexmodguy.alexscaves.server.potion.IrradiatedEffect;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

/**
 * The AC potion-effect overlays, drawn on top of EVERY living entity — irradiated glow, the bubbled water
 * shell, the darkness-incarnate blackout, and the sugar-rush skin.
 *
 * <p>This layer is attached to renderers it knows nothing about, so it cannot use a custom render state: it
 * reads its source entity off the render-state duck, which is exactly what that escape hatch is for.</p>
 */
public class ACPotionEffectLayer extends RenderLayer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {

    private static final Identifier TEXTURE_BUBBLE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/entity/deep_one/bubble.png");
    private static final Identifier TEXTURE_WATER = Identifier.parse("textures/block/water_still.png");
    public static final Identifier INSIDE_BUBBLE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/misc/inside_bubble.png");
    public static final Identifier TEXTURE_DARKNESS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/entity/darkness_incarnate.png");
    public static final Identifier TEXTURE_SUGAR_RUSH = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/entity/sugar_rush.png");
    private final RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent;

    public ACPotionEffectLayer(RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent) {
        super(parent);
        this.parent = parent;
    }

    /**
     * NOTE(26.2-render): the bubbled effect also painted two fullscreen quads over the first-person view. That
     * used the immediate-mode shader API (RenderSystem.setShader/setShaderTexture/setShaderColor,
     * GameRenderer::getPositionTexShader, BufferUploader.drawWithShader), all of which 26.2 removed, and its
     * caller — {@code GameRendererMixin.ac_renderLevelAfterHand} — has no {@code SubmitNodeCollector} to submit
     * through either. Rebuilding it means a screen-space overlay pass of AC's own (the same missing hook the
     * submarine's first-person pass needs), not a translation of this method. The in-world bubble shell below
     * is unaffected and does draw.
     */
    public static void renderBubbledFirstPerson(PoseStack poseStack) {
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        LivingEntity living = ACEntityRenderHelper.source(state, LivingEntity.class);
        if (living == null) {
            // Worth knowing about, and rare — unlike the effect probe below, which would otherwise fire for
            // every living entity every frame (36,000 lines in 45 seconds on the first run).
            com.github.alexmodguy.alexscaves.client.render.ACRenderDebug.log("potionLayer/nullSource", "no source entity on the render state");
            return;
        }
        boolean anyEffect = living.hasEffect(ACEffectRegistry.IRRADIATED) || living.hasEffect(ACEffectRegistry.BUBBLED)
                || living.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE) || living.hasEffect(ACEffectRegistry.SUGAR_RUSH);
        if (anyEffect) {
            com.github.alexmodguy.alexscaves.client.render.ACRenderDebug.log("potionLayer/effect",
                    "entity=" + living.getType()
                            + " irradiated=" + living.hasEffect(ACEffectRegistry.IRRADIATED)
                            + " bubbled=" + living.hasEffect(ACEffectRegistry.BUBBLED)
                            + " darkness=" + living.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE)
                            + " sugarRush=" + living.hasEffect(ACEffectRegistry.SUGAR_RUSH)
                            + " glowCfg=" + AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get());
        }
        float partialTicks = ACEntityRenderHelper.partialTick(state);
        EntityModel<LivingEntityRenderState> model = this.getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        Identifier parentTexture = parentTexture(state);
        if (living.hasEffect(ACEffectRegistry.IRRADIATED) && AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
            PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
            int level = living.getEffect(ACEffectRegistry.IRRADIATED).getAmplifier() + 1;
            RenderType renderType = level >= IrradiatedEffect.BLUE_LEVEL
                    ? ACRenderTypes.getBlueRadiationGlow(parentTexture)
                    : ACRenderTypes.getRadiationGlow(parentTexture);
            float alpha = level >= IrradiatedEffect.BLUE_LEVEL ? 0.9F : Math.min(level * 0.33F, 1F);
            poseStack.pushPose();
            ACNestedEntityRenderer.submitEntityModel(submitNodeCollector.order(1), poseStack, model, state, renderType,
                    lightCoords, overlay, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha), null, null);
            poseStack.popPose();
        }
        // Both the MobEffect (local player) and the client-side visual tracker (remote entities).
        if ((living.hasEffect(ACEffectRegistry.BUBBLED) || AlexsCaves.PROXY.hasBubbledEffectVisual(living.getId())) && living.isAlive()) {
            float bodyYaw = Mth.rotLerp(partialTicks, living.yBodyRotO, living.yBodyRot);
            poseStack.pushPose();
            float size = (float) Math.ceil(Math.max(living.getBbHeight(), living.getBbWidth()));
            poseStack.translate(0, 1.4 - size * 0.5F, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
            poseStack.scale(1.1F, 1.1F, 1.1F);
            float waterAnimOffset = (float) (Math.round(state.ageInTicks * 0.4)) % 16.0F;
            submitBubble(submitNodeCollector, poseStack, ACRenderTypes.getBubbledCull(TEXTURE_WATER), living,
                    size - 0.1F, lightCoords, size * 0.5F, size * 0.5F * 0.0625F, -0.0625F * waterAnimOffset, true);
            submitBubble(submitNodeCollector, poseStack, ACRenderTypes.getBubbledNoCull(TEXTURE_BUBBLE), living,
                    size, lightCoords, 1, 1, 0, false);
            poseStack.popPose();
        }
        if (living.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE) && AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get() && living.isAlive()) {
            poseStack.pushPose();
            float alpha = DarknessIncarnateEffect.getIntensity(living, partialTicks, 25F);
            com.github.alexmodguy.alexscaves.client.render.ACRenderDebug.log("potionLayer/darkness",
                    "intensity=" + alpha + " texture=" + parentTexture);
            ACNestedEntityRenderer.submitEntityModel(submitNodeCollector.order(1), poseStack, model, state,
                    RenderTypes.entityTranslucent(parentTexture), 0, overlay,
                    ColorUtil.packColor(0.0F, 0.0F, 0.0F, alpha), null, null);
            poseStack.popPose();
        }
        if (living.hasEffect(ACEffectRegistry.SUGAR_RUSH) && model instanceof HumanoidModel<?>) {
            ACNestedEntityRenderer.submitEntityModel(submitNodeCollector.order(1), poseStack, model, state,
                    RenderTypes.entityCutout(TEXTURE_SUGAR_RUSH), lightCoords, overlay,
                    ColorUtil.packColor(1.0F, 1.0F, 1.0F, 1.0F), null, null);
        }
    }

    /**
     * The parent renderer's own texture, which the glow overlays re-draw the model with. 26.2's
     * {@code RenderLayerParent} exposes only {@code getModel()}; {@code getTextureLocation} lives on
     * {@code LivingEntityRenderer}, and every parent this layer is attached to is one.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private Identifier parentTexture(LivingEntityRenderState state) {
        return this.parent instanceof LivingEntityRenderer renderer
                ? ((LivingEntityRenderer) renderer).getTextureLocation(state)
                : TEXTURE_DARKNESS;
    }

    /** The bubbled effect's shell: a textured cube around the entity, drawn twice (water inside, bubble outside). */
    private static void submitBubble(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, RenderType renderType,
                                     LivingEntity entity, float size, int packedLight, float textureScaleXZ,
                                     float textureScaleY, float uvOffset, boolean water) {
        float cubeStart = size * -0.5F;
        float cubeEnd = size * 0.5F;
        int colorR = 255;
        int colorG = 255;
        int colorB = 255;
        int colorA = water ? 200 : 255;
        if (water) {
            int waterColorAt = entity.level().getBiome(entity.blockPosition()).value().getWaterColor();
            colorR = waterColorAt >> 16 & 255;
            colorG = waterColorAt >> 8 & 255;
            colorB = waterColorAt & 255;
        }
        final int r = colorR;
        final int g = colorG;
        final int b = colorB;
        final int a = colorA;
        submitNodeCollector.order(1).submitCustomGeometry(poseStack, renderType, (pose, vertexConsumer) -> {
            Matrix4f cubeAt = pose.pose();
            renderCubeFace(vertexConsumer, cubeAt, packedLight, r, g, b, a, cubeStart, cubeEnd, cubeStart, cubeEnd, cubeEnd, cubeEnd, cubeEnd, cubeEnd, textureScaleXZ, textureScaleY, uvOffset);
            renderCubeFace(vertexConsumer, cubeAt, packedLight, r, g, b, a, cubeStart, cubeEnd, cubeEnd, cubeStart, cubeStart, cubeStart, cubeStart, cubeStart, textureScaleXZ, textureScaleY, uvOffset);
            renderCubeFace(vertexConsumer, cubeAt, packedLight, r, g, b, a, cubeEnd, cubeEnd, cubeEnd, cubeStart, cubeStart, cubeEnd, cubeEnd, cubeStart, textureScaleXZ, textureScaleY, uvOffset);
            renderCubeFace(vertexConsumer, cubeAt, packedLight, r, g, b, a, cubeStart, cubeStart, cubeStart, cubeEnd, cubeStart, cubeEnd, cubeEnd, cubeStart, textureScaleXZ, textureScaleY, uvOffset);
            renderCubeFace(vertexConsumer, cubeAt, packedLight, r, g, b, a, cubeStart, cubeEnd, cubeStart, cubeStart, cubeStart, cubeStart, cubeEnd, cubeEnd, textureScaleXZ, textureScaleY, uvOffset);
            renderCubeFace(vertexConsumer, cubeAt, packedLight, r, g, b, a, cubeStart, cubeEnd, cubeEnd, cubeEnd, cubeEnd, cubeEnd, cubeStart, cubeStart, textureScaleXZ, textureScaleY, uvOffset);
        });
    }

    private static void renderCubeFace(VertexConsumer vertexConsumer, Matrix4f matrix4f, int packedLightIn,
                                       int colorR, int colorG, int colorB, int colorA,
                                       float f1, float f2, float f3, float f4, float f5, float f6, float f7, float f8,
                                       float textureScaleXZ, float textureScaleY, float uvOffset) {
        int overlayCoords = OverlayTexture.NO_OVERLAY;
        vertexConsumer.addVertex(matrix4f, f1, f3, f5).setColor(colorR, colorG, colorB, colorA)
                .setUv(0, textureScaleY + uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f3, f6).setColor(colorR, colorG, colorB, colorA)
                .setUv(textureScaleXZ, textureScaleY + uvOffset).setOverlay(overlayCoords)
                .setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f4, f7).setColor(colorR, colorG, colorB, colorA)
                .setUv(textureScaleXZ, uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f1, f4, f8).setColor(colorR, colorG, colorB, colorA)
                .setUv(0, uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
    }
}
