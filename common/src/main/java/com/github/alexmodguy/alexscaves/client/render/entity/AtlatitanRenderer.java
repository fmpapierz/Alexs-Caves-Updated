package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.AtlatitanModel;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.AtlatitanRiderLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.AtlatitanEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.SauropodPartEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class AtlatitanRenderer extends MobRenderer<AtlatitanEntity, AtlatitanRenderer.RenderState, AtlatitanModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/atlatitan.png");
    private static final Identifier TEXTURE_RETRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/atlatitan_retro.png");
    private static final Identifier TEXTURE_TECTONIC = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/atlatitan_tectonic.png");

    private boolean sepia;

    public AtlatitanRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new AtlatitanModel(), 4.0F);
        this.addLayer(new AtlatitanRiderLayer(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(AtlatitanEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.texture = entity.getAltSkin() == 2 ? TEXTURE_TECTONIC : entity.getAltSkin() == 1 ? TEXTURE_RETRO : TEXTURE;
        state.passengers.clear();
        state.stompProgress = 0.0F;
        if (entity.isVehicle()) {
            if (entity.getAnimation() == AtlatitanEntity.ANIMATION_STOMP) {
                state.stompProgress = ACMath.cullAnimationTick(entity.getAnimationTick(), 1F, AtlatitanEntity.ANIMATION_STOMP, partialTicks, 0, 30);
            }
            for (Entity passenger : entity.getPassengers()) {
                ACNestedEntityRenderer.Nested nested = ACNestedEntityRenderer.extractNested(passenger, partialTicks);
                if (nested != null) {
                    state.passengers.add(nested);
                }
            }
        }
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean normal, boolean translucent, boolean outline) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (translucent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (normal) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityCutout(resourcelocation);
        } else {
            return outline ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.texture;
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // straighten is read by SauropodBaseModel#setupAnim, which LivingEntityRenderer#submit runs
        // synchronously (both for the body's submitModel and again before the layers), so toggling it around
        // the super call reproduces the 1.21.1 render() wrapper exactly.
        if (sepia) {
            this.getModel().straighten = true;
        }
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (sepia) {
            this.getModel().straighten = false;
        }
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    @Override
    public boolean shouldRender(AtlatitanEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            for (PartEntity<?> part : entity.getMultiParts()) {
                // Entity#getBoundingBoxForCulling is gone in 26.2, but SauropodPartEntity still declares its own
                // (inflated 2/0.5/2) box, which is what the 1.21.1 code culled against.
                AABB box = part instanceof SauropodPartEntity sauropodPart ? sauropodPart.getBoundingBoxForCulling() : part.getBoundingBox();
                if (camera.isVisible(box)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static class RenderState extends LivingEntityRenderState {
        public Identifier texture = TEXTURE;
        public final List<ACNestedEntityRenderer.Nested> passengers = new ArrayList<>();
        /** ACMath.cullAnimationTick over ANIMATION_STOMP, 0..30; shifts the saddle back as the neck rears. */
        public float stompProgress;
    }
    /**
     * Restores the branch the part walk never covered. In 1.21.1 the super.shouldRender that runs FIRST read
     * the entity own inflated box and the part loop ran on top of it; 26.2 moved that first read onto the
     * renderer and defaulted it to the bare hitbox, silently dropping the body box. This adds no second
     * traversal -- it only changes what super.shouldRender tests, and it can only widen, never narrow.
     */
    @Override
    protected AABB getBoundingBoxForCulling(AtlatitanEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

}
