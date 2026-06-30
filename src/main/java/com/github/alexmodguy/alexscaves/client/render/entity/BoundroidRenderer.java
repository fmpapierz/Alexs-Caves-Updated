package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BoundroidModel;
import com.github.alexmodguy.alexscaves.server.entity.living.BoundroidEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class BoundroidRenderer extends MobRenderer<BoundroidEntity, LivingEntityRenderState, BoundroidModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid.png");
    private static final Identifier TEXTURE_SCARED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid_scared.png");

    public BoundroidRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new BoundroidModel(), 0.8F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (was entity.isScared() -> TEXTURE_SCARED)
        return TEXTURE;
    }

    @Override
    protected boolean isShaking(LivingEntityRenderState state) {
        // TODO(26.2-render): was entity.isScared() || super.isShaking(entity)
        return super.isShaking(state);
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, BoundroidModel> {

        public LayerGlow() {
            super(BoundroidRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): submit pulsing glow overlay (ACRenderTypes.getEyesAlphaEnabled(getTextureLocation(state)))
            // with hideChains()/showChains() around the model submit and time-based alpha.
        }
    }
}
