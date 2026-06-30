package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BrainiacModel;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.BrainiacBackBarrelLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.BrainiacEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class BrainiacRenderer extends MobRenderer<BrainiacEntity, LivingEntityRenderState, BrainiacModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/brainiac.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/brainiac_glow.png");

    public BrainiacRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new BrainiacModel(), 0.25F);
        this.addLayer(new BrainiacBackBarrelLayer(this));
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
        matrixStackIn.scale(0.9F, 0.9F, 0.9F);
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, BrainiacModel> {

        public LayerGlow() {
            super(BrainiacRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): submit glowing eyes overlay (RenderType.eyes(TEXTURE_EYES)) via submitNodeCollector
        }
    }
}
