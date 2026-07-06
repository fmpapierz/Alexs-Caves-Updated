package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.RaycatModel;
import com.github.alexmodguy.alexscaves.server.entity.living.RaycatEntity;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class RaycatRenderer extends MobRenderer<RaycatEntity, LivingEntityRenderState, RaycatModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raycat.png");
    private static final Identifier TEXTURE_BODY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raycat_body.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raycat_eyes.png");

    private boolean sepia;

    public RaycatRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new RaycatModel(), 0.4F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Nullable
    @Override
    protected RenderType getRenderType(LivingEntityRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        // TODO(26.2-render): restore Raycat's custom render types (itemEntityTranslucentCull when translucent,
        //  ACRenderTypes.getRadiationGlow / ACRenderTypes.entityTranslucent for the body honoring the sepia/book flag,
        //  and the radiationGlowEffect client config). For now delegate to the base resolution.
        return super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
    }

    public void renderTriggerEffects() {
        if (!sepia && AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
            PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
        }
    }

    // TODO(26.2-render): the old render() override triggered the irradiated post shader and drew a green
    //  absorb-beam cone (ACRenderTypes.getNucleeperLights) toward the absorb target. Re-add via the submit
    //  pipeline using per-entity absorb-amount / absorb-target state.

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE_BODY;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    boolean isSepia() {
        return this.sepia;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, RaycatModel> {

        public LayerGlow() {
            super(RaycatRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): re-submit the body layer (book-widget TEXTURE when sepia else entityCutoutNoCull(TEXTURE))
            //  and the glowing eyes (book-widget TEXTURE_EYES when sepia else ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EYES)).
        }
    }
}
