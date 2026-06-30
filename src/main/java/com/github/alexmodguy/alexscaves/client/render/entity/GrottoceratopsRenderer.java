package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GrottoceratopsModel;
import com.github.alexmodguy.alexscaves.server.entity.living.GrottoceratopsEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class GrottoceratopsRenderer extends MobRenderer<GrottoceratopsEntity, LivingEntityRenderState, GrottoceratopsModel> {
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
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (altSkin 0/1/2 + isBaby) — copy into a custom render state during extractRenderState
        return TEXTURE;
    }
}
