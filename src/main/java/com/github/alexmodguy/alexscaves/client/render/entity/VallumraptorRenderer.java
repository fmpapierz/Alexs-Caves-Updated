package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.VallumraptorModel;
import com.github.alexmodguy.alexscaves.server.entity.living.VallumraptorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class VallumraptorRenderer extends MobRenderer<VallumraptorEntity, LivingEntityRenderState, VallumraptorModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor.png");
    private static final Identifier TEXTURE_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_elder.png");
    private static final Identifier TEXTURE_ALAN = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_alan.png");
    private static final Identifier TEXTURE_ALAN_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_alan_elder.png");
    private static final Identifier TEXTURE_RETRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_retro.png");
    private static final Identifier TEXTURE_RETRO_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_retro_elder.png");

    private static final Identifier TEXTURE_TECTONIC = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_tectonic.png");
    private static final Identifier TEXTURE_TECTONIC_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_tectonic_elder.png");

    public VallumraptorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new VallumraptorModel(), 0.3F);
        this.addLayer(new ItemLayer());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
        // TODO(26.2-render): was: if(mob.isElder()) scale(1.1F); model.setAlpha(1 - 0.9F*mob.getHideProgress(pt)).
        // Reapply using elder/hide-progress copied into a custom render state during the render pass.
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state. Was:
        //   custom name "alan" -> ALAN / ALAN_ELDER; altSkin 1 -> RETRO(_ELDER); altSkin 2 -> TECTONIC(_ELDER);
        //   else TEXTURE / TEXTURE_ELDER (elder variants when entity.isElder()).
        return TEXTURE;
    }

    @Nullable
    protected RenderType getRenderType(LivingEntityRenderState state, boolean defColor, boolean invis, boolean v) {
        // TODO(26.2-render): was: if(entity.getHideProgress(1.0F) > 0) return RenderType.entityTranslucent(texture).
        return super.getRenderType(state, defColor, invis, v);
    }

    class ItemLayer extends RenderLayer<LivingEntityRenderState, VallumraptorModel> {

        public ItemLayer() {
            super(VallumraptorRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): render the held main-hand item in the raptor's hand.
            // Original logic used entity.getMainHandItem()/isLeftHanded()/isBaby(), translateToHand(left),
            // and ItemInHandRenderer.renderItem(...). Re-express via render state + SubmitNodeCollector item submission.
        }
    }
}

