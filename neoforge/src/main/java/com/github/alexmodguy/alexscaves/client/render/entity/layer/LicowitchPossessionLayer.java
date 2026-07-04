package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.citadel.client.model.AdvancedEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

public class LicowitchPossessionLayer<M extends AdvancedEntityModel<LivingEntityRenderState>> extends RenderLayer<LivingEntityRenderState, M> {

    private AdvancedEntityModel<LivingEntityRenderState> replacementModel;
    // TODO(26.2-render): replacementTexture was Function<T entity, Identifier>; the entity is no longer available at
    // submit time, so this must become Function<LivingEntityRenderState, Identifier> backed by a custom RenderState.
    private Function<LivingEntityRenderState, Identifier> replacementTexture;

    public LicowitchPossessionLayer(RenderLayerParent<LivingEntityRenderState, M> renderLayerParent) {
        super(renderLayerParent);
    }

    public LicowitchPossessionLayer(RenderLayerParent<LivingEntityRenderState, M> renderLayerParent, Function<LivingEntityRenderState, Identifier> replacementTexture) {
        super(renderLayerParent);
        this.replacementTexture = replacementTexture;
    }

    public LicowitchPossessionLayer(RenderLayerParent<LivingEntityRenderState, M> renderLayerParent, AdvancedEntityModel<LivingEntityRenderState> replacementModel, Function<LivingEntityRenderState, Identifier> replacementTexture) {
        super(renderLayerParent);
        this.replacementModel = replacementModel;
        this.replacementTexture = replacementTexture;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        // TODO(26.2-render): re-render the licowitch possession overlay. The old render() checked
        // PossessedByLicowitch#getPossessedByLicowitchId, optionally swapped in a replacement model/texture, applied the
        // PURPLE_WITCH post shader, and drew the model twice (entityTranslucent + ACRenderTypes.getPurpleWitch) with a
        // pulsing alpha. Needs possession id + animation time on a custom RenderState, then submitNodeCollector.submitModel.
    }
}
