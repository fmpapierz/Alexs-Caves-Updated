package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.MagnetronModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.MagnetronEntity;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;


public class MagnetronRenderer extends MobRenderer<MagnetronEntity, LivingEntityRenderState, MagnetronModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron.png");
    private static final Identifier TEXTURE_GLOW_RED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron_glow_red.png");
    private static final Identifier TEXTURE_GLOW_BLUE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron_glow_blue.png");
    private static final Identifier TEXTURE_GLOW_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron_glow_eyes.png");
    private Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();

    public MagnetronRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new MagnetronModel(), 0.8F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    // TODO(26.2-render): the old render() override drove the entire multipart body:
    //   - rendered each MagnetronPartEntity's visual BlockState via BlockRenderer.renderSingleBlock with per-joint rotations
    //     (HorizontalDirectionalBlock.FACING, BlockStateProperties.FACING, MAGNETRON_WEAPONS hand pose), and
    //   - drew Citadel LightningRender bolts between shoulders/elbows/hands/knees/feet/head.
    // The submit pipeline replaces renderToBuffer/MultiBufferSource and per-entity model setupAnim; this needs a custom
    // render state carrying part transforms + lightning offsets, then a SubmitNodeCollector-based reimplementation.
    // The lightning helper methods + lightningRenderMap are intentionally retained for that runtime pass.

    private LightningRender getLightingRender(UUID uuid) {
        if (lightningRenderMap.get(uuid) == null) {
            lightningRenderMap.put(uuid, new LightningRender());
        }
        return lightningRenderMap.get(uuid);
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, MagnetronModel> {

        public LayerGlow() {
            super(MagnetronRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            float ageInTicks = state.ageInTicks;
            float alpha1 = (float) (Math.sin(ageInTicks * 0.1F)) * 0.5F + 0.5F;
            submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW_BLUE), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha1), null, state.outlineColor, null);
            float alpha2 = (float) (Math.cos(ageInTicks * 0.1F)) * 0.5F + 0.5F;
            submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW_RED), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha2), null, state.outlineColor, null);
            submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, RenderTypes.eyes(TEXTURE_GLOW_EYES), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), -1, null, state.outlineColor, null);
        }
    }
}
