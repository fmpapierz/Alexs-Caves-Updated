package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BrainiacModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.BrainiacBackBarrelLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.BrainiacEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class BrainiacRenderer extends MobRenderer<BrainiacEntity, BrainiacRenderer.RenderState, BrainiacModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/brainiac.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/brainiac_glow.png");

    public BrainiacRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new BrainiacModel(), 0.25F);
        this.addLayer(new BrainiacBackBarrelLayer(this));
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(BrainiacEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.hasBarrel = entity.hasBarrel();
        state.barrelInHand = (entity.getAnimation() == BrainiacEntity.ANIMATION_THROW_BARREL || entity.getAnimation() == BrainiacEntity.ANIMATION_DRINK_BARREL) && entity.getAnimationTick() > 10;
    }

    @Override
    protected void scale(RenderState state, PoseStack matrixStackIn) {
        matrixStackIn.scale(0.9F, 0.9F, 0.9F);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends LivingEntityRenderState {
        /** BrainiacEntity#hasBarrel — whether the waste drum layer draws at all. */
        public boolean hasBarrel;
        /** True once the throw/drink animation has lifted the drum off the back and into the left arm. */
        public boolean barrelInHand;
    }

    class LayerGlow extends RenderLayer<RenderState, BrainiacModel> {

        public LayerGlow() {
            super(BrainiacRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            float alpha = 1.0F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_EYES),
                    this.getParentModel(), state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
        }
    }
}
