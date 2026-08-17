package com.github.alexmodguy.alexscaves.client.render.entity;

import net.minecraft.world.phys.AABB;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GumWormModel;
import com.github.alexmodguy.alexscaves.server.entity.living.GumWormEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class GumWormRenderer extends MobRenderer<GumWormEntity, GumWormRenderer.RenderState, GumWormModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gum_worm.png");

    public GumWormRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GumWormModel(), 1.2F);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(GumWormEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.viewXRot = entity.getViewXRot(partialTicks);
    }

    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    @Override
    protected void setupRotations(RenderState state, PoseStack poseStack, float bodyRot, float scale) {
        if (this.isShaking(state)) {
            bodyRot += (float)(Math.cos(Mth.floor(state.ageInTicks) * 3.25D) * Math.PI * (double)0.4F);
        }

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        poseStack.translate(0F, 1F, 0);
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.viewXRot));
        poseStack.translate(0F, -1F, 0);

        if (state.isUpsideDown) {
            poseStack.translate(0.0F, state.boundingBoxHeight + 0.1F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends LivingEntityRenderState {
        /**
         * {@link GumWormEntity#getViewXRot(float)} — the worm's interpolated dig pitch. The vanilla
         * {@code state.xRot} is {@code Entity#getXRot(partialTicks)}, i.e. lerped from {@code xRotO}, and the
         * worm never writes {@code xRotO}; its pitch lives in {@code digPitch}/{@code prevDigPitch}.
         */
        public float viewXRot;
    }
    // 26.2 moved culling to the renderer; GumWormEntity#getBoundingBoxForCulling stopped overriding
    // anything on the port, so the model was culled against its bare hitbox. See TremorsaurusRenderer.
    @Override
    protected AABB getBoundingBoxForCulling(GumWormEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

}
