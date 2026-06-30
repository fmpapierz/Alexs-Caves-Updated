package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.SubterranodonModel;
import com.github.alexmodguy.alexscaves.client.render.entity.SubterranodonRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SubterranodonRiderLayer extends RenderLayer<LivingEntityRenderState, SubterranodonModel> {

    public SubterranodonRiderLayer(SubterranodonRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-implement rider/passenger rendering on the new submit pipeline.
        // 1.21.1 logic positioned passengers at the lerped leg position (getParentModel().getLegPosition(...))
        // applying flight/hover/roll offsets derived from SubterranodonEntity (getFlyProgress/getHoverProgress/
        // getFlightRoll), skipping the first-person local player, then rendered each passenger through the
        // EntityRenderDispatcher. The dispatcher's old render(entity,...) entry point and the per-entity data are
        // no longer reachable from a LivingEntityRenderState; needs a render-state carrying passenger data plus the
        // 26.2 submit-based nested entity rendering.
    }
}
