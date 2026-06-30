package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.client.model.TremorsaurusModel;
import com.github.alexmodguy.alexscaves.client.render.entity.TremorsaurusRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class TremorsaurusHeldMobLayer extends RenderLayer<LivingEntityRenderState, TremorsaurusModel> {

    public TremorsaurusHeldMobLayer(TremorsaurusRenderer render) {
        super(render);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-implement held-mob rendering on the new submit pipeline.
        // 1.21.1 logic fetched TremorsaurusEntity.getHeldMob(), translated to the mouth (getParentModel().translateToMouth),
        // oriented the held entity (sideways for tall mobs, extra Subterranodon fly offset), then rendered the held
        // entity via the EntityRenderDispatcher. The held mob and its per-entity transform data are not available on a
        // LivingEntityRenderState, and the dispatcher's render(entity,...) path was removed in 26.2; needs a custom
        // render-state carrying the held mob plus 26.2 submit-based nested entity rendering.
    }
}
