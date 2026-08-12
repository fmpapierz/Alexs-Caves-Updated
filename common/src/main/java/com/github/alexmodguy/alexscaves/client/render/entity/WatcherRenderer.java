package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.WatcherModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.WatcherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class WatcherRenderer extends MobRenderer<WatcherEntity, WatcherRenderer.RenderState, WatcherModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher.png");
    private static final Identifier TEXTURE_MOTH = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher_moth.png");
    private static final Identifier TEXTURE_EYESPOTS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher_eyespots.png");

    public WatcherRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new WatcherModel(), 0.5F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(WatcherEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.transparency = getWatcherTransparency(entity, partialTicks);
    }

    @Override
    protected void scale(RenderState state, PoseStack poseStack) {
    }

    /**
     * The 1.21.1 renderer overrode the whole of {@code render(...)} purely to swap the body's colour for
     * {@code ColorUtil.packColor(1, 1, 1, flag1 ? 0.15F * transparency : transparency)}. In 26.2 that hook is
     * {@code getModelTint}: {@code LivingEntityRenderer.submit} draws the body with
     * {@code ARGB.multiply(forceTransparent ? 0x27FFFFFF : -1, getModelTint(state))}, and {@code 0x27FFFFFF} is
     * alpha 39/255 = 0.153 — i.e. vanilla already applies the old {@code flag1} 0.15 factor for us.
     */
    @Override
    protected int getModelTint(RenderState state) {
        return ColorUtil.packColor(1.0F, 1.0F, 1.0F, state.transparency);
    }

    private static float getWatcherTransparency(WatcherEntity entity, float partialTicks) {
        return (1F - entity.getShadeAmount(partialTicks)) * 0.8F + 0.2F;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean visible, boolean invisible, boolean glowing) {
        Identifier resourcelocation = this.getTextureLocation(state);
        return RenderTypes.entityTranslucent(resourcelocation);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends LivingEntityRenderState {
        public float transparency = 1.0F;
    }

    class LayerGlow extends RenderLayer<RenderState, WatcherModel> {

        public LayerGlow() {
            super(WatcherRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            WatcherModel model = this.getParentModel();
            // 26.2 renamed entityCutoutNoCull to entityCutout (entityCutoutCull is the culled variant).
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE_MOTH),
                    model, state, lightCoords, -1);
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EYESPOTS),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, 0.66F));
        }
    }
}
