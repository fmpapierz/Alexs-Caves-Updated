package com.github.alexmodguy.alexscaves.client.render.entity;

import net.minecraft.world.phys.AABB;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GloomothModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.GloomothEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class GloomothRenderer extends MobRenderer<GloomothEntity, LivingEntityRenderState, GloomothModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,  "textures/entity/gloomoth.png");
    private static final Identifier TEXTURE_EYESPOTS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gloomoth_eyespots.png");

    public GloomothRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GloomothModel(), 0.35F);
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

    class LayerGlow extends RenderLayer<LivingEntityRenderState, GloomothModel> {

        public LayerGlow() {
            super(GloomothRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // submitModel draws Model#root(), which is empty on a Citadel model — the geometry has to go
            // through submitCustomGeometry or this layer compiles and draws nothing.
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EYESPOTS),
                    this.getParentModel(), state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, 0.33F));
        }
    }
    // 26.2 moved culling to the renderer; GloomothEntity#getBoundingBoxForCulling stopped overriding
    // anything on the port, so the model was culled against its bare hitbox. See TremorsaurusRenderer.
    @Override
    protected AABB getBoundingBoxForCulling(GloomothEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

}
