package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.LanternfishModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.LanternfishEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class LanternfishRenderer extends MobRenderer<LanternfishEntity, LivingEntityRenderState, LanternfishModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/lanternfish.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/lanternfish_glow.png");

    public LanternfishRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new LanternfishModel(), 0.25F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, LanternfishModel> {

        public LayerGlow() {
            super(LanternfishRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            float alpha = 1.0F;
            // submitModel draws Model#root(), which is empty on a Citadel model — this layer compiled and drew
            // nothing. Citadel geometry has to go through custom geometry.
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_GLOW),
                    this.getParentModel(), state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
        }
    }
}
