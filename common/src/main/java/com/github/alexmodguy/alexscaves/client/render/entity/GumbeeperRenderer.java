package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GumbeeperModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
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

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
    }

    @Override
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
            GumbeeperModel model = this.getParentModel();
            // submitCustomGeometry DEFERS both draws below, and the parent model is one instance shared by every
            // gumbeeper on screen: without re-posing inside the deferred lambda they would all draw with the last
            // one's pose. This is what submitModel does for vanilla models (ModelFeatureRenderer calls setupAnim
            // right before renderToBuffer).
            Runnable pose = () -> model.setupAnim(state);
            // 1.21.1 drew the glass with entityTranslucentCull; 26.2 has no culled entity-translucent type outside
            // the item-entity target (RenderTypes.entityTranslucentCullItemTarget, a different output buffer), so
            // this is the no-cull variant. Same blend, same sorting; only backface rejection is lost.
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                    sepia ? ACRenderTypes.getBookWidget(TEXTURE_GLASS, true) : RenderTypes.entityTranslucent(TEXTURE_GLASS),
                    model, state, lightCoords, -1, pose, null);
            GumbeeperEntity entity = ACEntityRenderHelper.source(state, GumbeeperEntity.class);
            float explodeProgress = entity == null ? 0.0F : entity.getExplodeProgress(ACEntityRenderHelper.partialTick(state));
            float alpha = (float) (Math.sin(state.ageInTicks * 1.2F) + 1F) * 0.5F * explodeProgress * 0.8F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                    ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EXPLODE), model, state, lightCoords,
                    ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha), pose, null);
        }
    }
}
