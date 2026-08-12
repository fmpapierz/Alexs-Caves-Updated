package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.BrainiacModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.entity.BrainiacRenderer;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.entity.living.BrainiacEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public class BrainiacBackBarrelLayer extends RenderLayer<BrainiacRenderer.RenderState, BrainiacModel> {

    public BrainiacBackBarrelLayer(BrainiacRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, BrainiacRenderer.RenderState state, float yRot, float xRot) {
        if (!state.hasBarrel) {
            return;
        }
        // The 26.2 replacement for BlockRenderDispatcher#renderSingleBlock (submitMovingBlock) needs the level
        // and block position the drum is lit/tinted at, which only exist on the entity, so the source entity is
        // read back off the render state here; everything the transform needs is on the state itself.
        BrainiacEntity brainiac = ACEntityRenderHelper.source(state, BrainiacEntity.class);
        if (brainiac == null) {
            return;
        }
        boolean hand = state.barrelInHand;
        poseStack.pushPose();
        getParentModel().translateToArmOrChest(poseStack, hand);
        poseStack.translate(-0.5F, -0.7F, 1.01F);
        if (hand) {
            poseStack.translate(1.25F, 2.1F, -1.5F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90));
        } else {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90));
        }
        ACEntityRenderHelper.submitBlock(submitNodeCollector, poseStack, ACBlockRegistry.WASTE_DRUM.get().defaultBlockState(), brainiac, state.outlineColor);
        poseStack.popPose();
    }
}
