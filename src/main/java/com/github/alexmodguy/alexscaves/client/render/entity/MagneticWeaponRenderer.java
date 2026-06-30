package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.MagneticWeaponEntity;
import com.github.alexthe666.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MagneticWeaponRenderer extends EntityRenderer<MagneticWeaponEntity, EntityRenderState> {

    private Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();

    public MagneticWeaponRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): old render() rendered the held ItemStack (oriented to the weapon's yaw/pitch + strike progress)
        // via ItemRenderer.render, and drew a Citadel LightningRender bolt from the controller's hand (or first-person near-plane)
        // to the weapon. ItemRenderer.render(stack, ctx, ..., MultiBufferSource, ..., BakedModel) and renderToBuffer are gone;
        // reimplement with the item render state + SubmitNodeCollector and a custom entity render state. lightningRenderMap retained.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private LightningRender getLightingRender(UUID uuid) {
        if (lightningRenderMap.get(uuid) == null) {
            lightningRenderMap.put(uuid, new LightningRender());
        }
        return lightningRenderMap.get(uuid);
    }

    public boolean shouldRender(MagneticWeaponEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            Entity controller = entity.getController();
            if (controller != null) {
                Vec3 vec3 = entity.position();
                Vec3 vec31 = controller.position();
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec3.x, vec3.y, vec3.z));
            }
            return controller instanceof Player;
        }
    }


    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
