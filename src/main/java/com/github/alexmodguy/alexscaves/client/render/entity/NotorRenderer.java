package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.NotorModel;
import com.github.alexmodguy.alexscaves.server.entity.living.NotorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;


public class NotorRenderer extends MobRenderer<NotorEntity, LivingEntityRenderState, NotorModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/notor.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/notor_glow.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/notor_eyes.png");
    private static final List<NotorEntity> allOnScreen = new ArrayList<>();

    public NotorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new NotorModel(), 0.25F);
        this.addLayer(new NotorRenderer.LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    public boolean shouldRender(NotorEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            if (entity.getBeamProgress(1.0F) > 0) {
                Vec3 vec3 = entity.position();
                Vec3 vec31 = entity.getBeamEndPosition(1.0F);
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec3.x, vec3.y, vec3.z));
            }
            return false;
        }
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
    }

    // TODO(26.2-render): the old render() override drew the projected hologram entity, the scan/hologram beam
    //  cone (ACRenderTypes.getHologramLights) toward the beam-end position, and triggered the HOLOGRAM_SHADER
    //  post effect. Re-add via the submit pipeline using per-entity beam / hologram state.

    /**
     * TODO(26.2-render): re-implement the in-hologram entity rendering. The 1.21.1 version reflected over the
     * target entity's renderer/model (young/riding/attackTime, setupAnim, LivingEntityRendererAccessor.scaleForHologram,
     * GummyBear outside model, Ferrouslime special-case) and drew it with ACRenderTypes.getHologram(...). That entire
     * path depends on the removed Model#setupAnim(Entity)/renderToBuffer and render-state pipeline; it must be rebuilt
     * around EntityRenderState + SubmitNodeCollector. Kept as a no-op so call sites still compile.
     */
    public static <E extends Entity> void renderEntityInHologram(E entityIn, double x, double y, double z, float yaw, float partialTicks, PoseStack matrixStack, SubmitNodeCollector bufferIn, int packedLight) {
        // no-op stub
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, NotorModel> {

        public LayerGlow() {
            super(NotorRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): re-submit the ghostly glow (ACRenderTypes.getGhostly(TEXTURE_GLOW)) and the eyes,
            //  which switch between ACRenderTypes.getHologram(TEXTURE_EYES) while beaming and RenderType.eyes(TEXTURE_EYES)
            //  otherwise (plus the HOLOGRAM_SHADER post effect), via submitNodeCollector.submitModel.
        }
    }
}
