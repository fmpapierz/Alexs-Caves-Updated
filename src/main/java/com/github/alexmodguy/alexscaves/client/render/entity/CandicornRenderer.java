package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CandicornModel;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.CandicornRiderLayer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.LicowitchPossessionLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.CandicornEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class CandicornRenderer extends MobRenderer<CandicornEntity, LivingEntityRenderState, CandicornModel> {
    private static final Identifier TEXTURE_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_0.png");
    private static final Identifier TEXTURE_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_1.png");
    private static final Identifier TEXTURE_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_2.png");
    private static final Identifier TEXTURE_3 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_3.png");
    private static final Identifier TEXTURE_4 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_4.png");

    public CandicornRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new CandicornModel(), 0.8F);
        this.addLayer(new CandicornRiderLayer(this));
        this.addLayer(new LicowitchPossessionLayer(this));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (was entity.getVariant() 0-4)
        return TEXTURE_0;
    }
}
