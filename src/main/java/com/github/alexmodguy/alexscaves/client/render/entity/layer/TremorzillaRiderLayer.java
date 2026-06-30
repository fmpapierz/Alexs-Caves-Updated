package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.TremorzillaModel;
import com.github.alexmodguy.alexscaves.client.render.entity.TremorzillaRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class TremorzillaRiderLayer extends RenderLayer<LivingEntityRenderState, TremorzillaModel> {

    public TremorzillaRiderLayer(TremorzillaRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-implement rider/passenger rendering on the new submit pipeline.
        // 1.21.1 logic translated to the neck (getParentModel().translateToNeck), applied swim/beam offsets derived from
        // TremorzillaEntity (getSwimAmount/getBeamProgress), skipped the first-person local player, then rendered each
        // passenger through the EntityRenderDispatcher. Passenger data and the dispatcher's render(entity,...) entry are
        // no longer reachable from a LivingEntityRenderState; needs a render-state carrying passenger data plus 26.2
        // submit-based nested entity rendering.
    }
}
