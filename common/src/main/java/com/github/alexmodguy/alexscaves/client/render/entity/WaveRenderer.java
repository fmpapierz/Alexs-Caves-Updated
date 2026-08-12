package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.WaveModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.WaveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class WaveRenderer extends EntityRenderer<WaveEntity, WaveRenderer.RenderState> {

    private static final Identifier TEXTURE_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_0.png");
    private static final Identifier TEXTURE_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_1.png");
    private static final Identifier TEXTURE_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_2.png");
    private static final Identifier TEXTURE_3 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_3.png");
    private static final Identifier OVERLAY_TEXTURE_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_overlay_0.png");
    private static final Identifier OVERLAY_TEXTURE_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_overlay_1.png");
    private static final Identifier OVERLAY_TEXTURE_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_overlay_2.png");
    private static final Identifier OVERLAY_TEXTURE_3 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/wave_overlay_3.png");
    private static final WaveModel MODEL = new WaveModel();

    public WaveRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(WaveEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.activeWaveTicks = entity.activeWaveTicks;
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        WaveEntity entity = ACEntityRenderHelper.source(state, WaveEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        if (entity.isInvisible()) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick(state);
        int packedLight = state.lightCoords;
        poseStack.pushPose();
        poseStack.translate(0.0D, (double) 1.5F, 0.0D);
        poseStack.mulPose(Axis.YN.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) + 180.0F));
        float ageInTicks = state.activeWaveTicks + partialTicks;
        float f = ageInTicks / 10F;
        poseStack.translate(0.0D, -0.1F + (1 - f) * -1, -(double) 0.5);
        poseStack.scale(1F, -(0.2F + f * 0.9F), 1F);
        // MODEL is a shared static and submitCustomGeometry defers the draw, so the pose has to be re-applied
        // inside each draw or every wave in view renders with the last one's.
        Runnable poseModel = () -> MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);
        int waterColorAt = entity.level().getBiome(entity.blockPosition()).value().getWaterColor();
        float colorR = (waterColorAt >> 16 & 255) / 255F;
        float colorG = (waterColorAt >> 8 & 255) / 255F;
        float colorB = (waterColorAt & 255) / 255F;
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(getWaveTexture(state.activeWaveTicks)), MODEL,
                packedLight, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1.0F, colorR, colorG, colorB), poseModel);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(getOverlayTexture(state.activeWaveTicks)), MODEL,
                packedLight, OverlayTexture.NO_OVERLAY, -1, poseModel);
        poseStack.popPose();
    }

    /**
     * Not an override — {@code EntityRenderer} has no {@code getTextureLocation} in 26.2. Kept because the
     * 1.21.1 original had it, and it is now honest: the frame index it used to read off the entity rides on
     * the render state.
     */
    public Identifier getTextureLocation(RenderState state) {
        return getWaveTexture(state.activeWaveTicks);
    }

    private Identifier getWaveTexture(int tickCount) {
        int j = tickCount % 12 / 3;
        switch (j) {
            case 0:
                return TEXTURE_0;
            case 1:
                return TEXTURE_1;
            case 2:
                return TEXTURE_2;
            default:
                return TEXTURE_3;
        }
    }

    private Identifier getOverlayTexture(int tickCount) {
        int j = tickCount % 12 / 3;
        switch (j) {
            case 0:
                return OVERLAY_TEXTURE_0;
            case 1:
                return OVERLAY_TEXTURE_1;
            case 2:
                return OVERLAY_TEXTURE_2;
            default:
                return OVERLAY_TEXTURE_3;
        }
    }

    public static class RenderState extends EntityRenderState {
        public int activeWaveTicks;
    }
}
