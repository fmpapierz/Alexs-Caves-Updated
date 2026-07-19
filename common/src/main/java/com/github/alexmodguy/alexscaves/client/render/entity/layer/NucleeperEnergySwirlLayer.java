package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.NucleeperModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class NucleeperEnergySwirlLayer extends EnergySwirlLayer<LivingEntityRenderState, NucleeperModel> {
    private static final Identifier POWER_LOCATION = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_charged.png");
    private final NucleeperModel model = new NucleeperModel(1.0F);

    public NucleeperEnergySwirlLayer(RenderLayerParent<LivingEntityRenderState, NucleeperModel> renderer) {
        super(renderer);
    }

    @Override
    protected boolean isPowered(LivingEntityRenderState state) {
        // TODO(26.2-render): pick from render state (was NucleeperEntity powered/charged flag)
        return false;
    }

    @Override
    protected float xOffset(float f) {
        return f * 0.01F;
    }

    @Override
    protected Identifier getTextureLocation() {
        return POWER_LOCATION;
    }

    @Override
    protected NucleeperModel model() {
        return this.model;
    }
}
