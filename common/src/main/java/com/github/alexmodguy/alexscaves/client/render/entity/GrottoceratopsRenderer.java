package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GrottoceratopsModel;
import com.github.alexmodguy.alexscaves.server.entity.living.GrottoceratopsEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class GrottoceratopsRenderer extends MobRenderer<GrottoceratopsEntity, GrottoceratopsRenderer.RenderState, GrottoceratopsModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops.png");
    private static final Identifier TEXTURE_BABY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops_baby.png");
    private static final Identifier TEXTURE_RETRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops_retro.png");
    private static final Identifier TEXTURE_RETRO_BABY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops_retro_baby.png");
    private static final Identifier TEXTURE_TECTONIC = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops_tectonic.png");
    private static final Identifier TEXTURE_TECTONIC_BABY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops_tectonic_baby.png");

    public GrottoceratopsRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GrottoceratopsModel(), 1.1F);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(GrottoceratopsEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.texture = entity.getAltSkin() == 1 ? entity.isBaby() ? TEXTURE_RETRO_BABY : TEXTURE_RETRO
                : entity.getAltSkin() == 2 ? entity.isBaby() ? TEXTURE_TECTONIC_BABY : TEXTURE_TECTONIC
                : entity.isBaby() ? TEXTURE_BABY : TEXTURE;
    }

    @Override
    protected void scale(RenderState state, PoseStack matrixStackIn) {
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.texture;
    }

    public static class RenderState extends LivingEntityRenderState {
        public Identifier texture = TEXTURE;
    }
}
