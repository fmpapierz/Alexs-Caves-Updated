package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.CandicornModel;
import com.github.alexmodguy.alexscaves.client.render.entity.CandicornRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CandicornRiderLayer extends RenderLayer<LivingEntityRenderState, CandicornModel> {

    public CandicornRiderLayer(CandicornRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-render the mounted passenger on the Candicorn. The old render() positioned the passenger
        // via getParentModel().translateToSaddle then dispatched the passenger renderer. Passenger sub-rendering now goes
        // through the submit pipeline; needs entity data (passenger list, bodyRot) on a custom RenderState.
    }
}
