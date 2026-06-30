package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.GummyBearModel;
import com.github.alexmodguy.alexscaves.client.render.entity.GummyBearRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class GummyBearHeldMobLayer extends RenderLayer<LivingEntityRenderState, GummyBearModel> {

    public GummyBearHeldMobLayer(GummyBearRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-render the held mob in the GummyBear's right hand. The old render() read
        // GummyBearEntity#getHeldMob, positioned it via getParentModel().translateToHand(RIGHT) (scaled), then dispatched
        // the held mob's renderer. Held-mob sub-rendering now goes through the submit pipeline; needs entity data
        // (held mob, scale, body rotations) on a custom RenderState.
    }
}
