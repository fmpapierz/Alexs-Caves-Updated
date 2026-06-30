package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.WatcherModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.living.WatcherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class WatcherRenderer extends MobRenderer<WatcherEntity, LivingEntityRenderState, WatcherModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher.png");
    private static final Identifier TEXTURE_MOTH = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher_moth.png");
    private static final Identifier TEXTURE_EYESPOTS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher_eyespots.png");

    public WatcherRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new WatcherModel(), 0.5F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
    }

    // TODO(26.2-render): the old render() override drove translucency from getShadeAmount/getWatcherTransparency
    // and forced entityTranslucent render type. Reimplement via extractRenderState + a custom RenderState once the
    // submit pipeline is wired. For COMPILE-FIRST the base submit() handles drawing.

    @Nullable
    protected RenderType getRenderType(LivingEntityRenderState state, boolean visible, boolean invisible, boolean glowing) {
        Identifier resourcelocation = this.getTextureLocation(state);
        return RenderTypes.entityTranslucent(resourcelocation);
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, WatcherModel> {

        public LayerGlow() {
            super(WatcherRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): re-add moth + eyespot glow overlays (TEXTURE_MOTH cutoutNoCull, TEXTURE_EYESPOTS
            // ACRenderTypes.getEyesAlphaEnabled) via submitNodeCollector.submitModel once the submit pipeline is verified.
        }
    }
}
