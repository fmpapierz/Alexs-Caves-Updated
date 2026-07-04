package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.ForsakenModel;
import com.github.alexmodguy.alexscaves.client.render.entity.ForsakenRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ForsakenHeldMobLayer extends RenderLayer<LivingEntityRenderState, ForsakenModel> {

    public ForsakenHeldMobLayer(ForsakenRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-render the held mob in the Forsaken's hand. The old render() read ForsakenEntity#getHeldMob,
        // positioned it via getParentModel().getHandPosition (left/right pickup animation), then dispatched the held mob's
        // renderer. Held-mob sub-rendering now goes through the submit pipeline; needs entity data (held mob, animation
        // state, body rotations) on a custom RenderState.
    }
}
