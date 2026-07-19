package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GumbeeperModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.GumbeeperEnergySwirlLayer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.LicowitchPossessionLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.GumbeeperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class GumbeeperRenderer extends MobRenderer<GumbeeperEntity, LivingEntityRenderState, GumbeeperModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumbeeper.png");
    private static final Identifier TEXTURE_GLASS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumbeeper_glass.png");
    private static final Identifier TEXTURE_EXPLODE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumbeeper_explode.png");
    private static final Identifier TEXTURE_POSSESSED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumbeeper_possessed.png");
    private boolean sepia = false;

    public GumbeeperRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GumbeeperModel(0.0F), 0.8F);
        this.addLayer(new LayerGlow());
        this.addLayer(new GumbeeperEnergySwirlLayer(this));
        this.addLayer(new LicowitchPossessionLayer<>(this, state -> TEXTURE_EXPLODE));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(LivingEntityRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (forceTransparent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (isBodyVisible) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityCutout(resourcelocation);
        } else {
            return appearGlowing ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, GumbeeperModel> {

        public LayerGlow() {
            super(GumbeeperRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, sepia ? ACRenderTypes.getBookWidget(TEXTURE_GLASS, true) : RenderTypes.entityTranslucent(TEXTURE_GLASS), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), -1, null, state.outlineColor, null);
            // TODO(26.2-render): explode alpha used entity.getExplodeProgress(partialTick); approximate via ageInTicks until a custom render state carries it
            float alpha = (float)(Math.sin(state.ageInTicks * 1.2F) + 1F) * 0.5F * 0.8F;
            submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EXPLODE), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha), null, state.outlineColor, null);
        }
    }
}
