package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.RelicheirusModel;
import com.github.alexmodguy.alexscaves.client.render.entity.RelicheirusRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class RelicheirusHeldTrilocarisLayer extends RenderLayer<LivingEntityRenderState, RelicheirusModel> {

    public RelicheirusHeldTrilocarisLayer(RelicheirusRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-render the held Trilocaris in the Relicheirus's mouth during ANIMATION_EAT_TRILOCARIS.
        // The old render() read RelicheirusEntity#getHeldMob, positioned it via getParentModel().translateToMouth, then
        // dispatched the held mob's renderer. Held-mob sub-rendering now goes through the submit pipeline; needs entity
        // data (held mob, animation state, body rotations) on a custom RenderState.
    }
}
