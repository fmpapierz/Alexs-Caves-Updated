package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.TremorzillaBeamModel;
import com.github.alexmodguy.alexscaves.client.model.TremorzillaModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.TremorzillaRiderLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashMap;

public class TremorzillaRenderer extends MobRenderer<TremorzillaEntity, LivingEntityRenderState, TremorzillaModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla.png");
    private static final Identifier TEXTURE_RETRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro.png");
    private static final Identifier TEXTURE_TECTONIC = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_glow.png");
    private static final Identifier TEXTURE_RETRO_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_glow.png");
    private static final Identifier TEXTURE_TECTONIC_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_glow.png");
    private static final Identifier TEXTURE_GLOW_POWERED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_glow_powered.png");
    private static final Identifier TEXTURE_RETRO_GLOW_POWERED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_glow_powered.png");
    private static final Identifier TEXTURE_TECTONIC_GLOW_POWERED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_glow_powered.png");
    private static final Identifier TEXTURE_BEAM_INNER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_inner.png");
    private static final Identifier TEXTURE_RETRO_BEAM_INNER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_inner.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_INNER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_inner.png");
    private static final Identifier TEXTURE_BEAM_OUTER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_outer.png");
    private static final Identifier TEXTURE_RETRO_BEAM_OUTER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_outer.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_OUTER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_outer.png");
    private static final Identifier TEXTURE_BEAM_END_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_end_0.png");
    private static final Identifier TEXTURE_RETRO_BEAM_END_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_end_0.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_END_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_end_0.png");
    private static final Identifier TEXTURE_BEAM_END_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_end_1.png");
    private static final Identifier TEXTURE_RETRO_BEAM_END_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_end_1.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_END_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_end_1.png");
    private static final Identifier TEXTURE_BEAM_END_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_end_2.png");
    private static final Identifier TEXTURE_RETRO_BEAM_END_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_end_2.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_END_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_end_2.png");
    private static final HashMap<Integer, Vec3> mouthParticlePositions = new HashMap<>();
    private static final Vec3 MOUTH_TRANSFORM_POS = new Vec3(0, 1F, -1F);
    private static final TremorzillaBeamModel BEAM_END_MODEL = new TremorzillaBeamModel();
    private boolean sepia;
    public TremorzillaRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new TremorzillaModel(), 4.0F);
        this.addLayer(new LayerGlow());
        this.addLayer(new TremorzillaRiderLayer(this));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (was entity.getAltSkin(): 2=tectonic, 1=retro, else default).
        return TEXTURE;
    }

    // TODO(26.2-render): the old render() override set model.straighten = sepia, scaled the shadow by entity scale,
    //   then (after super.render) drew the radiation beam from the mouth to the client beam-end position (renderBeam,
    //   with an optional irradiated glow pass) and cached the mouth particle position. This requires a custom Tremorzilla
    //   render state carrying beamProgress / beamEnd / altSkin / scale, plus re-expressing renderBeam through the
    //   SubmitNodeCollector pipeline. The renderBeam/getEndBeamTexture helpers are retained (commented) below for recovery.

    public static Vec3 getMouthPositionFor(int entityId) {
        return mouthParticlePositions.get(entityId);
    }

    @Nullable
    protected RenderType getRenderType(LivingEntityRenderState state, boolean normal, boolean translucent, boolean outline) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (translucent) {
            // TODO(26.2-render): RenderType.itemEntityTranslucentCull was removed; using entityTranslucentCullItemTarget as nearest equivalent.
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (normal) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityTranslucent(resourcelocation);
        } else {
            return outline ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    /* TODO(26.2-render): beam rendering preserved for the runtime render pass; depends on the removed
       MODEL.renderToBuffer / direct VertexConsumer pipeline and entity data.
    private void renderBeam(TremorzillaEntity entity, PoseStack poseStack, MultiBufferSource source, float partialTicks, float width, float length, boolean inner, boolean glowSecondPass) {
        poseStack.pushPose();
        int vertices;
        VertexConsumer vertexconsumer;
        float speed;
        float startAlpha = 1.0F;
        float endAlpha = 1.0F;
        if (inner) {
            vertices = 4;
            Identifier resourceLocation = entity.getAltSkin() == 2 ? TEXTURE_TECTONIC_BEAM_INNER : entity.getAltSkin() == 1 ? TEXTURE_RETRO_BEAM_INNER : TEXTURE_BEAM_INNER;
            if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get() && glowSecondPass) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
                vertexconsumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(resourceLocation, true));
                endAlpha = 0.5F;
            } else {
                vertexconsumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(resourceLocation, false));
            }
            speed = 0.5F;
        } else {
            vertices = 8;
            Identifier resourceLocation = entity.getAltSkin() == 2 ? TEXTURE_TECTONIC_BEAM_OUTER : entity.getAltSkin() == 1 ? TEXTURE_RETRO_BEAM_OUTER : TEXTURE_BEAM_OUTER;
            if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
                vertexconsumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(resourceLocation, true));
            } else {
                vertexconsumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(resourceLocation, false));
            }
            width += 0.25F;
            speed = 1F;
            endAlpha = 0.0F;
        }

        float v = ((float) entity.tickCount + partialTicks) * -0.25F * speed;
        float v1 = v + length * (inner ? 0.5F : 0.15F);
        float f4 = -width;
        float f5 = 0;
        float f6 = 0.0F;
        PoseStack.Pose posestack$pose = poseStack.last();
        Matrix4f matrix4f = posestack$pose.pose();
        for (int j = 0; j <= vertices; ++j) {
            Matrix3f matrix3f = posestack$pose.normal();
            float f7 = Mth.cos((float) Math.PI + (float) j * ((float) Math.PI * 2F) / (float) vertices) * width;
            float f8 = Mth.sin((float) Math.PI + (float) j * ((float) Math.PI * 2F) / (float) vertices) * width;
            float f9 = (float) j + 1;
            vertexconsumer.addVertex(matrix4f, f4 * 0.55F, f5 * 0.55F, 0.0F).setColor(1.0F, 1.0F, 1.0F, startAlpha).setUv(f6, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1.0F, 0.0F);
            vertexconsumer.addVertex(matrix4f, f4, f5, length).setColor(1.0F, 1.0F, 1.0F, endAlpha).setUv(f6, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1F, 0.0F);
            vertexconsumer.addVertex(matrix4f, f7, f8, length).setColor(1.0F, 1.0F, 1.0F, endAlpha).setUv(f9, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1F, 0.0F);
            vertexconsumer.addVertex(matrix4f, f7 * 0.55F, f8 * 0.55F, 0.0F).setColor(1.0F, 1.0F, 1.0F, startAlpha).setUv(f9, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1.0F, 0.0F);
            f4 = f7;
            f5 = f8;
            f6 = f9;
        }
        if(inner){
            VertexConsumer endVertexConsumer;
            if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get() && glowSecondPass) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
                endVertexConsumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(getEndBeamTexture(entity), true));
            } else {
                endVertexConsumer = source.getBuffer(ACRenderTypes.getTremorzillaBeam(getEndBeamTexture(entity), false));
            }
            poseStack.pushPose();
            poseStack.translate(0, 0, length - 1.5F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(45));
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.scale(width, width, width);
            BEAM_END_MODEL.resetToDefaultPose();
            BEAM_END_MODEL.renderToBuffer(poseStack, endVertexConsumer, 240, OverlayTexture.NO_OVERLAY, -1);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private Identifier getEndBeamTexture(TremorzillaEntity entity) {
        int time = entity.tickCount / 2 % 3;
        switch (time){
            case 0:
                return entity.getAltSkin() == 2 ? TEXTURE_TECTONIC_BEAM_END_0 : entity.getAltSkin() == 1 ? TEXTURE_RETRO_BEAM_END_0 : TEXTURE_BEAM_END_0;
            case 1:
                return entity.getAltSkin() == 2 ? TEXTURE_TECTONIC_BEAM_END_1 : entity.getAltSkin() == 1 ? TEXTURE_RETRO_BEAM_END_1 : TEXTURE_BEAM_END_1;
            case 2:
                return entity.getAltSkin() == 2 ? TEXTURE_TECTONIC_BEAM_END_2 : entity.getAltSkin() == 1 ? TEXTURE_RETRO_BEAM_END_2 : TEXTURE_BEAM_END_2;
        }
        return entity.getAltSkin() == 2 ? TEXTURE_TECTONIC_BEAM_END_0 : entity.getAltSkin() == 1 ? TEXTURE_RETRO_BEAM_END_0 : TEXTURE_BEAM_END_0;
    }
    */

    public boolean shouldRender(TremorzillaEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            for (PartEntity part : entity.getMultiParts()) {
                if (camera.isVisible(part.getBoundingBox())) {
                    return true;
                }
            }
            if(entity.isFiring()){
                Vec3 endBeam = entity.getClientBeamEndPosition(1.0F);
                if (endBeam != null) {
                    Vec3 vec3 = entity.getBeamShootFrom(1.0F);
                    return camera.isVisible(new AABB(endBeam.x, endBeam.y, endBeam.z, vec3.x, vec3.y, vec3.z));
                }
            }
            return false;
        }
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, TremorzillaModel> {

        public LayerGlow() {
            super(TremorzillaRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): emissive glow layer. Was: draw the glow texture (powered/retro/tectonic variants via
            // entity.isPowered()/getAltSkin()) with ACRenderTypes.getEyesAlphaEnabled, alpha = sin(ageInTicks*0.2)*0.15+0.5,
            // plus an extra spike-glow pass driven by entity.getClientSpikeDownAmount(pt) (showSpikesBasedOnProgress /
            // showAllSpikes). Re-express via a custom render state + SubmitNodeCollector model submission.
        }
    }
}

