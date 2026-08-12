package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.DeepOneKnightModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.DeepOneKnightEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class DeepOneKnightRenderer extends MobRenderer<DeepOneKnightEntity, DeepOneKnightRenderer.RenderState, DeepOneKnightModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_knight.png");
    private static final Identifier TEXTURE_NOON = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_knight_noon.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_knight_glow.png");

    public DeepOneKnightRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new DeepOneKnightModel(), 0.45F);
        this.addLayer(new LayerGlow());
        this.addLayer(new DeepOneRenderer.DeepOneItemInHandLayer<>(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(DeepOneKnightEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // MobRenderer does not fill the held-item halves of an ArmedEntityRenderState (only HumanoidMobRenderer
        // does), so the knight's own extract has to, or DeepOneItemInHandLayer would find both hands empty.
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
        state.summoned = entity.isSummoned();
        state.summonProgress = entity.getSummonProgress(partialTicks);
        state.noon = entity.isNoon();
    }

    @Override
    protected void scale(RenderState state, PoseStack matrixStackIn) {
        if (state.summoned) {
            matrixStackIn.translate(0, (state.boundingBoxHeight + 1F) * (1F - state.summonProgress), 0);
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.noon ? TEXTURE_NOON : TEXTURE;
    }

    public static class RenderState extends ArmedEntityRenderState {
        /** DeepOneBaseEntity#isSummoned() — conch-summoned deep ones rise out of the floor. */
        public boolean summoned;
        /** DeepOneBaseEntity#getSummonProgress(partialTick): 0 while still buried, 1 once fully risen. */
        public float summonProgress;
        /** DeepOneKnightEntity#isNoon() — the name-tag easter egg skin, which has no glowing eyes. */
        public boolean noon;
    }

    class LayerGlow extends RenderLayer<RenderState, DeepOneKnightModel> {

        public LayerGlow() {
            super(DeepOneKnightRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            if (!state.isInvisible && !state.noon) {
                float alpha = 1.0F;
                // Full-bright 240 is the original's own constant here, not a 26.2 stand-in for lost lighting.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_GLOW),
                        this.getParentModel(), state, 240, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
            }
        }
    }
}
