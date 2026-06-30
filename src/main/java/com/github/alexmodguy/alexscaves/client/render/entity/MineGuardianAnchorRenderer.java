package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.MineGuardianAnchorModel;
import com.github.alexmodguy.alexscaves.server.entity.item.MineGuardianAnchorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MineGuardianAnchorRenderer extends EntityRenderer<MineGuardianAnchorEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/mine_guardian_anchor.png");
    private static final Identifier TEXTURE_CHAIN = Identifier.withDefaultNamespace("textures/block/chain.png");
    private static final MineGuardianAnchorModel MODEL = new MineGuardianAnchorModel();

    public MineGuardianAnchorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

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
        // TODO(26.2-render): re-implement mine-guardian-anchor render via the submit pipeline.
        //  Old render() drew MODEL (entityCutoutNoCull TEXTURE) rotated to the entity's yaw/pitch, then a hanging
        //  chain via BoundroidWinchRenderer.renderChain between getChainFrom/getChainTo using MODEL.getChainPosition.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    @Override
    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
