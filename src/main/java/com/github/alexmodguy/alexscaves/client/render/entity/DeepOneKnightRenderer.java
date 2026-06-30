package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.DeepOneKnightModel;
import com.github.alexmodguy.alexscaves.server.entity.living.DeepOneKnightEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class DeepOneKnightRenderer extends MobRenderer<DeepOneKnightEntity, LivingEntityRenderState, DeepOneKnightModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_knight.png");
    private static final Identifier TEXTURE_NOON = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_knight_noon.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_knight_glow.png");

    public DeepOneKnightRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new DeepOneKnightModel(), 0.45F);
        this.addLayer(new LayerGlow());
        // TODO(26.2-render): re-add ItemInHandLayer. ItemInHandLayer<S, M> now requires
        // S extends ArmedEntityRenderState; this renderer uses LivingEntityRenderState, so a custom
        // ArmedEntityRenderState-based render state is needed before the held-item layer can be added.
        // Old: this.addLayer(new ItemInHandLayer<>(this, renderManagerIn.getItemInHandRenderer()));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
        // TODO(26.2-render): translate up while summoning. Old logic (needs per-entity state):
        //   if (mob.isSummoned()) matrixStack.translate(0, (bbHeight+1) * (1 - summonProgress), 0);
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (entity.isNoon() ? TEXTURE_NOON : TEXTURE).
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, DeepOneKnightModel> {

        public LayerGlow() {
            super(DeepOneKnightRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): draw the eyes glow (RenderType.eyes(TEXTURE_GLOW)) at light 240 when the
            // entity is not invisible and not noon. The noon flag needs per-entity render state.
        }
    }
}
