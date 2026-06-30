package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GumWormModel;
import com.github.alexmodguy.alexscaves.server.entity.living.GumWormEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class GumWormRenderer extends MobRenderer<GumWormEntity, LivingEntityRenderState, GumWormModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gum_worm.png");

    public GumWormRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GumWormModel(), 1.2F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    @Override
    protected void setupRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        if (this.isShaking(state)) {
            bodyRot += (float)(Math.cos(state.ageInTicks * 3.25D) * Math.PI * (double)0.4F);
        }

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        poseStack.translate(0F, 1F, 0);
        // TODO(26.2-render): use entity getViewXRot (pitch) from a custom render state; state.xRot is head pitch only
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.xRot));
        poseStack.translate(0F, -1F, 0);

        if (state.isUpsideDown) {
            poseStack.translate(0.0F, state.boundingBoxHeight + 0.1F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
