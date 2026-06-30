package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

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
    private RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent;

    public ACPotionEffectLayer(RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent) {
        super(parent);
        this.parent = parent;
    }

    public static void renderBubbledFirstPerson(PoseStack poseStack) {
        // TODO(26.2-render): the first-person bubble overlay used the removed immediate-mode shader API
        // (RenderSystem.setShader/setShaderTexture/setShaderColor, GameRenderer::getPositionTexShader,
        // BufferUploader.drawWithShader). Reimplement against the 26.2 render-pipeline / RenderType system.
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-add the AC potion effect overlays driven from the entity:
        //  - IRRADIATED radiation glow (ACRenderTypes.getRadiationGlow / getBlueRadiationGlow + IRRADIATED_SHADER post effect)
        //  - BUBBLED water bubble shell (renderBubble below, biome water color)
        //  - DARKNESS_INCARNATE black translucent overlay (DarknessIncarnateEffect.getIntensity)
        //  - SUGAR_RUSH cutout overlay (HumanoidModel only)
        // All of these read live LivingEntity effect/animation data which is no longer available at submit time;
        // they must be driven from a custom RenderState and submitted via submitNodeCollector.submitModel.
    }

    // --- geometry helpers retained for recovery; not currently invoked ---

    private static void renderBubble(LivingEntity entity, float partialTicks, PoseStack poseStack,
            VertexConsumer consumer, float size, int packedLight, float textureScaleXZ, float textureScaleY,
            float uvOffset, boolean water) {
        Matrix4f cubeAt = poseStack.last().pose();
        Matrix3f matrix3f = poseStack.last().normal();
        float cubeStart = size * -0.5F;
        float cubeEnd = size * 0.5F;
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeStart, cubeEnd, cubeEnd,
                cubeEnd, cubeEnd, cubeEnd, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeEnd, cubeStart,
                cubeStart, cubeStart, cubeStart, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeEnd, cubeEnd, cubeEnd, cubeStart, cubeStart,
                cubeEnd, cubeEnd, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeStart, cubeStart, cubeEnd,
                cubeStart, cubeEnd, cubeEnd, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeStart, cubeStart,
                cubeStart, cubeStart, cubeEnd, cubeEnd, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeEnd, cubeEnd, cubeEnd,
                cubeEnd, cubeStart, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
    }

    private static void renderCubeFace(LivingEntity entity, Matrix4f matrix4f, Matrix3f matrix3f,
            VertexConsumer vertexConsumer, int packedLightIn, float f1, float f2, float f3, float f4, float f5,
            float f6, float f7, float f8, float textureScaleXZ, float textureScaleY, float uvOffset, boolean water) {
        int overlayCoords = OverlayTexture.NO_OVERLAY;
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
        vertexConsumer.addVertex(matrix4f, f1, f3, f5).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) 0, (float) textureScaleY + uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f3, f6).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) textureScaleXZ, (float) textureScaleY + uvOffset).setOverlay(overlayCoords)
                .setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f4, f7).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) textureScaleXZ, (float) uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f1, f4, f8).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) 0, (float) uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
    }
}
