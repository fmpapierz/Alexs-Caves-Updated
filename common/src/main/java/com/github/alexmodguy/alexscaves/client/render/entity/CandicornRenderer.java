package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CandicornModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.CandicornRiderLayer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.LicowitchPossessionLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.CandicornEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

public class CandicornRenderer extends MobRenderer<CandicornEntity, CandicornRenderer.RenderState, CandicornModel> {
    private static final Identifier TEXTURE_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_0.png");
    private static final Identifier TEXTURE_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_1.png");
    private static final Identifier TEXTURE_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_2.png");
    private static final Identifier TEXTURE_3 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_3.png");
    private static final Identifier TEXTURE_4 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candicorn_4.png");

    public CandicornRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new CandicornModel(), 0.8F);
        this.addLayer(new CandicornRiderLayer(this));
        // Raw on purpose: LicowitchPossessionLayer is still declared RenderLayer<LivingEntityRenderState, M>, so it
        // cannot be parameterised against this renderer's own render state. Do not "fix" this to a diamond.
        this.addLayer(new LicowitchPossessionLayer(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(CandicornEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.variant = entity.getVariant();
        state.passengers.clear();
        if (entity.isVehicle()) {
            for (Entity passenger : entity.getPassengers()) {
                ACNestedEntityRenderer.Nested nested = ACNestedEntityRenderer.extractNested(passenger, partialTicks);
                if (nested != null) {
                    state.passengers.add(nested);
                }
            }
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        switch (state.variant) {
            case 1:
                return TEXTURE_1;
            case 2:
                return TEXTURE_2;
            case 3:
                return TEXTURE_3;
            case 4:
                return TEXTURE_4;
            default:
                return TEXTURE_0;
        }
    }

    public static class RenderState extends LivingEntityRenderState {
        public int variant;
        public final List<ACNestedEntityRenderer.Nested> passengers = new ArrayList<>();
    }
}
