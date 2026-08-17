package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.LuxtructosaurusModel;
import com.github.alexmodguy.alexscaves.client.model.SauropodBaseModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.LuxtructosaurusEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.SauropodPartEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;

import javax.annotation.Nullable;
import java.util.HashMap;

// NOTE(26.2-render): the model parameter is SauropodBaseModel<LivingEntityRenderState> rather than
// LuxtructosaurusModel because LuxtructosaurusModel's extends clause is still RAW
// ("extends SauropodBaseModel", client/model/LuxtructosaurusModel.java) — SauropodBaseModel itself IS
// generic (SauropodBaseModel<T extends EntityRenderState>), and its other subclass AtlatitanModel already
// says "extends SauropodBaseModel<LivingEntityRenderState>". A raw supertype erases the model to raw
// EntityModel, which does not satisfy MobRenderer's "M extends EntityModel<? super S>" bound, so naming
// LuxtructosaurusModel here would not compile. Parameterising LuxtructosaurusModel's extends clause is a
// one-line change in a file outside this sweep's scope; once it is made, M can become LuxtructosaurusModel.
public class LuxtructosaurusRenderer extends MobRenderer<LuxtructosaurusEntity, LuxtructosaurusRenderer.RenderState, SauropodBaseModel<LivingEntityRenderState>> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/luxtructosaurus.png");
    private static final Identifier TEXTURE_ENRAGED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/luxtructosaurus_enraged.png");
    private static final Identifier TEXTURE_ENRAGED_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/luxtructosaurus_enraged_glow.png");

    private static final HashMap<Integer, Vec3> mouthParticlePositions = new HashMap<>();


    private boolean sepia = false;

    public LuxtructosaurusRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new LuxtructosaurusModel(), 4.0F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(LuxtructosaurusEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.entityId = entity.getId();
        state.enraged = entity.isEnraged();
        state.enragedProgress = entity.getEnragedProgress(partialTicks);
    }

    @Override
    protected void scale(RenderState state, PoseStack matrixStackIn) {
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.enraged ? TEXTURE_ENRAGED : TEXTURE;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (forceTransparent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (isBodyVisible) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityCutout(resourcelocation);
        } else {
            return appearGlowing ? RenderTypes.outline(resourcelocation) : null;
        }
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
        // Same ordering as the 1.21.1 render(): the mouth position is read off the model AFTER it has been
        // posed for this entity by setupAnim (run inside super.submit), so it tracks the animated jaw.
        mouthParticlePositions.put(state.entityId, this.getModel().getMouthPosition(Vec3.ZERO));
    }

    public static Vec3 getMouthPositionFor(int entityId) {
        return mouthParticlePositions.get(entityId);
    }

    @Override
    public boolean shouldRender(LuxtructosaurusEntity entity, Frustum camera, double x, double y, double z) {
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

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    @Override
    protected float getFlipDegrees() {
        return 0.0F;
    }

    public static class RenderState extends LivingEntityRenderState {
        public int entityId = -1;
        public boolean enraged;
        /** LuxtructosaurusEntity#getEnragedProgress(partialTick), 0..1; fades the enraged glow overlay in. */
        public float enragedProgress;
    }

    class LayerGlow extends RenderLayer<RenderState, SauropodBaseModel<LivingEntityRenderState>> {

        public LayerGlow() {
            super(LuxtructosaurusRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            float enragedAlpha = ((float) (Math.sin(state.ageInTicks * 0.2F)) * 0.15F + 0.85F) * state.enragedProgress;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                    ACRenderTypes.getEyesAlphaEnabled(TEXTURE_ENRAGED_GLOW), this.getParentModel(), state,
                    lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, enragedAlpha));
        }
    }
    /**
     * Restores the branch the part walk never covered. In 1.21.1 the super.shouldRender that runs FIRST read
     * the entity own inflated box and the part loop ran on top of it; 26.2 moved that first read onto the
     * renderer and defaulted it to the bare hitbox, silently dropping the body box. This adds no second
     * traversal -- it only changes what super.shouldRender tests, and it can only widen, never narrow.
     */
    @Override
    protected AABB getBoundingBoxForCulling(LuxtructosaurusEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

}
