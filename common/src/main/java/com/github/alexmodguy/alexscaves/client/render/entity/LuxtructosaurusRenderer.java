package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.LuxtructosaurusModel;
import com.github.alexmodguy.alexscaves.client.model.SauropodBaseModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.LuxtructosaurusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;

import javax.annotation.Nullable;
import java.util.HashMap;

// 26.2: LuxtructosaurusModel currently extends SauropodBaseModel raw (model not yet parameterised), so we
// parameterise the renderer/layer over SauropodBaseModel<LivingEntityRenderState> to satisfy the
// M extends EntityModel<? super S> bound. TODO(26.2-render): once LuxtructosaurusModel is generic, switch back.
public class LuxtructosaurusRenderer extends MobRenderer<LuxtructosaurusEntity, LivingEntityRenderState, SauropodBaseModel<LivingEntityRenderState>> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/luxtructosaurus.png");
    private static final Identifier TEXTURE_ENRAGED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/luxtructosaurus_enraged.png");
    private static final Identifier TEXTURE_ENRAGED_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/luxtructosaurus_enraged_glow.png");

    private static final HashMap<Integer, Vec3> mouthParticlePositions = new HashMap<>();


    private boolean sepia = false;

    public LuxtructosaurusRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new LuxtructosaurusModel(), 4.0F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick TEXTURE_ENRAGED from render state (entity.isEnraged()) via a custom render state
        return TEXTURE;
    }

    @Nullable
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

    // TODO(26.2-render): old render() override set model.straighten = sepia and populated mouthParticlePositions
    // from model.getMouthPosition(Vec3.ZERO) after super.render(). Re-wire via extractRenderState / submit when doing the runtime pass.

    public static Vec3 getMouthPositionFor(int entityId) {
        return mouthParticlePositions.get(entityId);
    }

    public boolean shouldRender(LuxtructosaurusEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            for (PartEntity part : entity.getMultiParts()) {
                if (camera.isVisible(part.getBoundingBox())) {
                    return true;
                }
            }
            return false;
        }
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, SauropodBaseModel<LivingEntityRenderState>> {

        public LayerGlow() {
            super(LuxtructosaurusRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): enragedAlpha used entity.getEnragedProgress(partialTick); approximate via ageInTicks until a custom render state carries it
            float enragedAlpha = ((float) (Math.sin(state.ageInTicks * 0.2F)) * 0.15F + 0.85F);
            submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_ENRAGED_GLOW), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), ColorUtil.packColor(1.0F, 1.0F, 1.0F, enragedAlpha), null, state.outlineColor, null);
        }
    }
}
