package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GummyBearModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.GummyBearHeldMobLayer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.LicowitchPossessionLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.GummyBearEntity;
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

public class GummyBearRenderer extends MobRenderer<GummyBearEntity, LivingEntityRenderState, GummyBearModel> implements CustomBookEntityRenderer {
    public static final GummyBearModel OUTSIDE_MODEL = new GummyBearModel(0.0F);
    private static final Identifier TEXTURE_RED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_red.png");
    private static final Identifier TEXTURE_GREEN = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_green.png");
    private static final Identifier TEXTURE_YELLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_yellow.png");
    private static final Identifier TEXTURE_BLUE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_blue.png");
    private static final Identifier TEXTURE_PINK = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_pink.png");
    private static final Identifier TEXTURE_INNARDS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_innards.png");
    private boolean sepia = false;

    public GummyBearRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GummyBearModel(-1.8F), 0.85F);
        this.addLayer(new LayerOutside());
        // TODO(26.2-render): ItemInHandLayer now requires S extends ArmedEntityRenderState and M implements ArmedModel<S>;
        // GummyBear uses LivingEntityRenderState. Re-add once the model/renderer are migrated to the armed render-state.
        this.addLayer(new GummyBearHeldMobLayer(this));
        this.addLayer(new LicowitchPossessionLayer<>(this, new GummyBearModel(0.0F), this::getOutsideTextureLocation));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }


    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
        // TODO(26.2-render): stomach color (r,g,b,alpha) came from the entity; copy into a custom render state and call model.setColor in the runtime pass
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE_INNARDS;
    }


    @Nullable
    protected RenderType getRenderType(LivingEntityRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (forceTransparent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (isBodyVisible) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityTranslucent(resourcelocation);
        } else {
            return appearGlowing ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    public Identifier getOutsideTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from gummy color (RED/GREEN/YELLOW/BLUE/PINK) via a custom render state
        return TEXTURE_RED;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    class LayerOutside extends RenderLayer<LivingEntityRenderState, GummyBearModel> {


        public LayerOutside() {
            super(GummyBearRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            if (!state.isInvisible) {
                // TODO(26.2-render): old layer copied props to OUTSIDE_MODEL and re-ran setupAnim(entity,...); re-wire with model.setupAnim(state) in the runtime pass
                Identifier outside = getOutsideTextureLocation(state);
                submitNodeCollector.submitModel(OUTSIDE_MODEL, state, poseStack, sepia ? ACRenderTypes.getBookWidget(outside, true) : RenderTypes.entityTranslucent(outside), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), -1, null, state.outlineColor, null);
            }
        }
    }
}
