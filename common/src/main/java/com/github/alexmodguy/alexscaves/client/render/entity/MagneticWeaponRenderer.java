package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.MagneticWeaponEntity;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MagneticWeaponRenderer extends EntityRenderer<MagneticWeaponEntity, EntityRenderState> {

    private Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();
    private final ItemModelResolver itemModelResolver;

    public MagneticWeaponRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.5F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        MagneticWeaponEntity entity = ACEntityRenderHelper.source(state, MagneticWeaponEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();

        // Original 1.21.1 transform math (git 9cf97b2) — preserved verbatim. This bobs the weapon on a
        // sine idle, then (when a Player controls it) draws a Citadel lightning bolt from the controller's
        // hand — or, in first-person for the local player, from a near-plane point offset by the swing —
        // to the weapon, and finally orients the held ItemStack by the weapon's interpolated yaw/pitch plus
        // the strike-progress lunge.
        float ageInTicks = entity.tickCount + partialTicks;
        float strikeProgress = entity.getStrikeProgress(partialTicks);
        poseStack.pushPose();
        poseStack.translate(0, 0.1F + Math.sin(ageInTicks * 0.1F) * 0.1F, 0);
        Entity controller = entity.getController();
        if (controller instanceof Player player) {
            // TODO(26.2-render, DEFERRED): submit the Citadel LightningRender bolt from the controller's
            // hand (or the first-person near-plane point) to the weapon. The 1.21.1 original built a
            // LightningBoltData between fromVec (entity.getControllerHandPos(player, partialTicks), or a
            // camera near-plane point scaled by 1000/fov and rotated by the attack-anim swing in first
            // person) and toVec (entity.position().add(0, 0.24F, 0)), with segCount = clamp(distanceTo+2,
            // 3, 30), spreadFactor = clamp((10-dist)/10 * 0.2, 0.01, 0.2), and a blue->red return-progress
            // colour, then called lightningRender.update(entity, bolt, partialTicks) and
            // lightningRender.render(partialTicks, poseStack, MultiBufferSource) inside a translate(-x,-y,-z)
            // push/pop. LightningRender.render took a MultiBufferSource, which is gone in the submit
            // pipeline; reimplement once a submit-based Citadel lightning path exists. lightningRenderMap +
            // getLightingRender are retained for that runtime pass. (Precedent: MagnetronRenderer left its
            // equivalent LightningRender work as a documented TODO for the same reason.)
            @SuppressWarnings("unused")
            LightningRender lightningRender = getLightingRender(entity.getUUID());
        }
        poseStack.mulPose(Axis.YN.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 180.0F));
        poseStack.mulPose(Axis.XN.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));
        poseStack.translate(0, strikeProgress * 0.1F, strikeProgress * 0.2F);
        poseStack.mulPose(Axis.XN.rotationDegrees(strikeProgress * 90F));

        // Submit the weapon's held ItemStack at the transform above. The 1.21.1 original resolved the
        // stack's BakedModel and drew it via ItemRenderer.render(stack, THIRD_PERSON_RIGHT_HAND, ...). In
        // 26.2 that path is replaced by ItemModelResolver -> ItemStackRenderState: resolve the top item
        // into a per-frame render state, then submit it into the SubmitNodeCollector (mirrors vanilla
        // ItemEntityRenderer). MagneticWeaponEntity is a non-living Entity and implements ItemOwner, so it
        // can be passed straight to updateForTopItem with the entity id as the model seed.
        ItemStack itemStack = entity.getItemStack();
        if (!itemStack.isEmpty()) {
            ItemStackRenderState renderState = new ItemStackRenderState();
            this.itemModelResolver.updateForTopItem(renderState, itemStack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity.level(), entity, entity.getId());
            renderState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }

        poseStack.popPose();

        if (entity.isRemoved() && lightningRenderMap.containsKey(entity.getUUID())) {
            lightningRenderMap.remove(entity.getUUID());
        }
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
