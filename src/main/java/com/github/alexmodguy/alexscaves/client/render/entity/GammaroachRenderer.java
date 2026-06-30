package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GammaroachModel;
import com.github.alexmodguy.alexscaves.server.entity.living.GammaroachEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class GammaroachRenderer extends MobRenderer<GammaroachEntity, LivingEntityRenderState, GammaroachModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gammaroach.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gammaroach_eyes.png");

    public GammaroachRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GammaroachModel(), 0.5F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
    }

    @Override
    protected float getFlipDegrees() {
        return 180.0F;
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, GammaroachModel> {

        public LayerGlow() {
            super(GammaroachRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): draw the eyes glow layer (RenderType.eyes(TEXTURE_EYES)) via the
            // submit pipeline. Old layer rendered the parent model with full alpha at the eyes texture.
        }
    }
}
