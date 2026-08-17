package com.github.alexmodguy.alexscaves.client.render.entity;

import net.minecraft.world.phys.AABB;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.TremorsaurusModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.TremorsaurusHeldMobLayer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.TremorsaurusRiderLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.SubterranodonEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorsaurusEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TremorsaurusRenderer extends MobRenderer<TremorsaurusEntity, TremorsaurusRenderer.RenderState, TremorsaurusModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorsaurus.png");
    private static final Identifier TEXTURE_PRINCESS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorsaurus_princess.png");
    private static final Identifier TEXTURE_RETRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorsaurus_retro.png");
    private static final Identifier TEXTURE_TECTONIC = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorsaurus_tectonic.png");

    public TremorsaurusRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new TremorsaurusModel(), 1.1F);
        this.addLayer(new TremorsaurusRiderLayer(this));
        this.addLayer(new TremorsaurusHeldMobLayer(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(TremorsaurusEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.texture = entity.hasCustomName() && "princess".equalsIgnoreCase(entity.getName().getString()) ? TEXTURE_PRINCESS
                : entity.getAltSkin() == 1 ? TEXTURE_RETRO : entity.getAltSkin() == 2 ? TEXTURE_TECTONIC : TEXTURE;
        state.passengers.clear();
        if (entity.isVehicle()) {
            for (Entity passenger : entity.getPassengers()) {
                ACNestedEntityRenderer.Nested nested = ACNestedEntityRenderer.extractNested(passenger, partialTicks);
                if (nested != null) {
                    state.passengers.add(nested);
                }
            }
        }
        Entity heldMob = entity.getHeldMob();
        state.heldMob = ACNestedEntityRenderer.extractNested(heldMob, partialTicks);
        state.heldSubterranodonFlyProgress = heldMob instanceof SubterranodonEntity subterranodon ? subterranodon.getFlyProgress(partialTicks) : 0.0F;
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.texture;
    }

    /**
     * Stops the tremorsaurus blinking out at the edge of the screen.
     *
     * <p>26.2 moved culling off the entity: {@code EntityRenderer#shouldRender} tests
     * {@code getBoundingBoxForCulling(entity).inflate(0.5)}, and the default returns the bare hitbox.
     * {@code TremorsaurusEntity#getBoundingBoxForCulling} survived the port as an orphan — it stopped overriding
     * anything and nothing called it — so the model was being culled against a 2.5-wide box while its tail
     * reaches about 4.4 blocks behind the origin. The whole dinosaur vanished in one frame with metres of tail
     * still on screen. The {@code inflate(3, 3, 3)} is the 1.21.1 value, kept on the entity so the two cannot
     * drift apart.</p>
     */
    @Override
    protected AABB getBoundingBoxForCulling(TremorsaurusEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

    public static class RenderState extends LivingEntityRenderState {
        public Identifier texture = TEXTURE;
        public final List<ACNestedEntityRenderer.Nested> passengers = new ArrayList<>();
        public @Nullable ACNestedEntityRenderer.Nested heldMob;
        public float heldSubterranodonFlyProgress;
    }
}
