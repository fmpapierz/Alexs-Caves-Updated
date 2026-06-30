package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.MineGuardianModel;
import com.github.alexmodguy.alexscaves.server.entity.living.MineGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class MineGuardianRenderer extends MobRenderer<MineGuardianEntity, LivingEntityRenderState, MineGuardianModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian.png");
    private static final Identifier TEXTURE_SLEEPING = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_sleeping.png");
    private static final Identifier TEXTURE_EYE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_eye.png");
    private static final Identifier TEXTURE_EXPLODE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_explode.png");


    public MineGuardianRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new MineGuardianModel(), 0.8F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
        poseStack.scale(1.5F, 1.5F, 1.5F);
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (entity.isEyeClosed() -> TEXTURE_SLEEPING else TEXTURE)
        return TEXTURE;
    }

    // TODO(26.2-render): the old render() override drew a red scan-cone (ACRenderTypes.getSubmarineLights) projected
    //  from the eye while scanning. Re-add this geometry via the submit pipeline using per-entity scan-progress state.

    class LayerGlow extends RenderLayer<LivingEntityRenderState, MineGuardianModel> {

        public LayerGlow() {
            super(MineGuardianRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): re-submit eye glow (RenderType.eyes(TEXTURE_EYE) when not sleeping) and the
            //  explode overlay (ACRenderTypes.getEyesAlphaEnabled(TEXTURE_EXPLODE) tinted by explode progress).
        }
    }
}
