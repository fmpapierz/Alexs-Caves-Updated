package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SweetishFishModel;
import com.github.alexmodguy.alexscaves.server.entity.living.SweetishFishEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class SweetishFishRenderer extends MobRenderer<SweetishFishEntity, LivingEntityRenderState, SweetishFishModel> {
    private static final Identifier TEXTURE_RED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sweetish_fish_red.png");
    private static final Identifier TEXTURE_GREEN = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sweetish_fish_green.png");
    private static final Identifier TEXTURE_YELLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sweetish_fish_yellow.png");
    private static final Identifier TEXTURE_BLUE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sweetish_fish_blue.png");
    private static final Identifier TEXTURE_PINK = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sweetish_fish_pink.png");

    public SweetishFishRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new SweetishFishModel(), 0.35F);
    }

    // TODO(26.2-render): original empty scale(entity, PoseStack, partialTick) override removed.

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (was entity.getGummyColor() -> RED/GREEN/YELLOW/BLUE/PINK).
        return TEXTURE_RED;
    }
}

