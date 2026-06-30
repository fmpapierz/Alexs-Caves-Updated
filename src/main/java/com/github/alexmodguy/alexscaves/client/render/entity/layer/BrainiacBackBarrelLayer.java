package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.BrainiacModel;
import com.github.alexmodguy.alexscaves.client.render.entity.BrainiacRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class BrainiacBackBarrelLayer extends RenderLayer<LivingEntityRenderState, BrainiacModel> {

    public BrainiacBackBarrelLayer(BrainiacRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-render the waste drum barrel on the Brainiac's back/hand (BrainiacEntity#hasBarrel,
        // ANIMATION_THROW_BARREL / ANIMATION_DRINK_BARREL). The old render() positioned via getParentModel()
        // .translateToArmOrChest then drew ACBlockRegistry.WASTE_DRUM via getBlockRenderer().renderSingleBlock.
        // Block sub-rendering and the barrel/animation flags now need a custom RenderState + the submit pipeline.
    }
}
