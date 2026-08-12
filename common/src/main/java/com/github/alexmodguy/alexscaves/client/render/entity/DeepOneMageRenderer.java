package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.DeepOneMageModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.DeepOneMageEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class DeepOneMageRenderer extends MobRenderer<DeepOneMageEntity, DeepOneMageRenderer.RenderState, DeepOneMageModel> implements CustomBookEntityRenderer{
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_mage.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_mage_glow.png");

    private boolean sepia;
    public DeepOneMageRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new DeepOneMageModel(), 0.45F);
        this.addLayer(new LayerGlow());
        this.addLayer(new DeepOneRenderer.DeepOneItemInHandLayer<>(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(DeepOneMageEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // MobRenderer does not fill the held-item halves of an ArmedEntityRenderState (only HumanoidMobRenderer
        // does), so the mage's own extract has to, or DeepOneItemInHandLayer would find both hands empty.
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
        state.summoned = entity.isSummoned();
        state.summonProgress = entity.getSummonProgress(partialTicks);
    }

    @Override
    protected void scale(RenderState state, PoseStack matrixStackIn) {
        if (state.summoned) {
            matrixStackIn.translate(0, (state.boundingBoxHeight + 1F) * (1F - state.summonProgress), 0);
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE_GLOW;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean normal, boolean translucent, boolean outline) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (translucent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (normal) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : ACRenderTypes.getTeslaBulb(resourcelocation);
        } else {
            return outline ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    public static class RenderState extends ArmedEntityRenderState {
        /** DeepOneBaseEntity#isSummoned() — conch-summoned deep ones rise out of the floor. */
        public boolean summoned;
        /** DeepOneBaseEntity#getSummonProgress(partialTick): 0 while still buried, 1 once fully risen. */
        public float summonProgress;
    }

    class LayerGlow extends RenderLayer<RenderState, DeepOneMageModel> {

        public LayerGlow() {
            super(DeepOneMageRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            if (!state.isInvisible) {
                float alpha = 1.0F;
                // Deliberately inverted against the body pass: the mage's body draws TEXTURE_GLOW through
                // getTeslaBulb and this overlay draws the flat TEXTURE. Unlike its siblings' glow layers this
                // one uses the state's own light, exactly as the 1.21.1 original used packedLightIn.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                        sepia ? ACRenderTypes.getBookWidget(TEXTURE, true) : ACRenderTypes.getGhostly(TEXTURE),
                        this.getParentModel(), state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
            }
        }
    }
}
