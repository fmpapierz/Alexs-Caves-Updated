package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.DeepOneMageModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.living.DeepOneMageEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class DeepOneMageRenderer extends MobRenderer<DeepOneMageEntity, LivingEntityRenderState, DeepOneMageModel> implements CustomBookEntityRenderer{
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_mage.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_mage_glow.png");

    private boolean sepia;
    public DeepOneMageRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new DeepOneMageModel(), 0.45F);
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
        return TEXTURE_GLOW;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(LivingEntityRenderState state, boolean normal, boolean translucent, boolean outline) {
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

    class LayerGlow extends RenderLayer<LivingEntityRenderState, DeepOneMageModel> {

        public LayerGlow() {
            super(DeepOneMageRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): draw the glow overlay (sepia ? ACRenderTypes.getBookWidget(TEXTURE,true)
            // : ACRenderTypes.getGhostly(TEXTURE)) via the submit pipeline when the entity is not invisible.
        }
    }
}
