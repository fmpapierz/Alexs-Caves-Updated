package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.AtlatitanModel;
import com.github.alexmodguy.alexscaves.client.render.entity.AtlatitanRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class AtlatitanRiderLayer extends RenderLayer<LivingEntityRenderState, AtlatitanModel> {

    public AtlatitanRiderLayer(AtlatitanRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-render mounted passengers on the Atlatitan. The old render() positioned each passenger
        // via getParentModel().getRiderPosition (with ANIMATION_STOMP offset), then dispatched the passenger renderer.
        // Passenger sub-rendering now goes through the submit pipeline (no EntityRenderer#render); needs entity data on
        // a custom RenderState (passenger list, bodyRot, animation state).
    }
}
