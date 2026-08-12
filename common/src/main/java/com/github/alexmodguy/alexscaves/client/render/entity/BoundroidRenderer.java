package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BoundroidModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.BoundroidEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class BoundroidRenderer extends MobRenderer<BoundroidEntity, BoundroidRenderer.RenderState, BoundroidModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid.png");
    private static final Identifier TEXTURE_SCARED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid_scared.png");

    public BoundroidRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new BoundroidModel(), 0.8F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(BoundroidEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.scared = entity.isScared();
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.scared ? TEXTURE_SCARED : TEXTURE;
    }

    @Override
    protected boolean isShaking(RenderState state) {
        return state.scared || super.isShaking(state);
    }

    public static class RenderState extends LivingEntityRenderState {
        public boolean scared;
    }

    class LayerGlow extends RenderLayer<RenderState, BoundroidModel> {

        public LayerGlow() {
            super(BoundroidRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            BoundroidModel model = this.getParentModel();
            float alpha = (float) (1F + Math.sin(state.ageInTicks * 0.1F + 2F)) * 0.1F + 0.5F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                    ACRenderTypes.getEyesAlphaEnabled(BoundroidRenderer.this.getTextureLocation(state)), model, state,
                    lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha), model::hideChains, model::showChains);
        }
    }
}
