package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.MineGuardianAnchorModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.MineGuardianAnchorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MineGuardianAnchorRenderer extends EntityRenderer<MineGuardianAnchorEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_anchor.png");
    private static final Identifier TEXTURE_CHAIN = Identifier.withDefaultNamespace("textures/block/iron_chain.png");
    private static final MineGuardianAnchorModel MODEL = new MineGuardianAnchorModel();

    public MineGuardianAnchorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public boolean shouldRender(MineGuardianAnchorEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            Entity guardian = entity.getGuardian();
            if (guardian != null) {
                Vec3 vec3 = entity.position();
                Vec3 vec31 = guardian.position();
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec3.x, vec3.y, vec3.z));
            }
            return false;
        }
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        MineGuardianAnchorEntity entity = ACEntityRenderHelper.source(state, MineGuardianAnchorEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        // The old packedLightIn: EntityRenderer#extractRenderState already stores getPackedLightCoords here.
        final int light = state.lightCoords;

        // MODEL is shared by every anchor on screen and submitCustomGeometry defers the draw, so the pose is
        // re-applied inside the deferred lambda. It is also applied eagerly because getChainPosition below
        // reads the posed model.
        Runnable poseAnchor = () -> MODEL.setupAnim(entity, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

        // --- anchor model ---
        poseStack.pushPose();
        poseStack.translate(0.0D, (double) 1.35F, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot()) + 180));
        poseAnchor.run();
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                light, OverlayTexture.NO_OVERLAY, -1, poseAnchor);
        poseStack.popPose();

        // --- hanging chain ---
        Vec3 translateFrom = entity.getPosition(partialTicks);
        Vec3 modelOffset = MODEL.getChainPosition(new Vec3(0, 0.1F, 0));
        Vec3 chainTo = entity.getChainFrom(partialTicks).add(modelOffset).subtract(translateFrom);
        final Vec3 chainFrom = entity.getChainTo(partialTicks).subtract(translateFrom).subtract(chainTo);
        poseStack.pushPose();
        poseStack.translate(chainTo.x, chainTo.y, chainTo.z);
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE_CHAIN), (p, vertexConsumer) -> {
            PoseStack ps = new PoseStack();
            // Copies pose, normal AND trustedNormals; a bare pose copy leaves an identity normal matrix.
            ps.last().set(p);
            BoundroidWinchRenderer.renderChain(chainFrom, ps, vertexConsumer, light, OverlayTexture.NO_OVERLAY);
        });
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
