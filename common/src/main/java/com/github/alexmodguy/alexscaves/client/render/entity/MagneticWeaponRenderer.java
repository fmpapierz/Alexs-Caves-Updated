package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.MagneticWeaponEntity;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningBoltData;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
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
import org.joml.Vector4f;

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

        // Original 1.21.1 transform math (git 9cf97b2). This bobs the weapon on a sine idle, then (when a
        // Player controls it) draws a Citadel lightning bolt from the controller's hand — or, in first-person
        // for the local player, from a near-plane point offset by the swing — to the weapon, and finally
        // orients the held ItemStack by the weapon's interpolated yaw/pitch plus the strike-progress lunge.
        // The one deliberate change from the original: the bob is kept off the bolt (see below).
        float ageInTicks = entity.tickCount + partialTicks;
        float strikeProgress = entity.getStrikeProgress(partialTicks);
        float bob = 0.1F + (float) Math.sin(ageInTicks * 0.1F) * 0.1F;
        poseStack.pushPose();
        poseStack.translate(0, bob, 0);
        Entity controller = entity.getController();
        if (controller instanceof Player player) {
            Vec3 fromVec;
            Minecraft minecraft = Minecraft.getInstance();
            if (controller == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
                // In first person the controller's arm is not in the world, so the bolt starts from a point on
                // the camera's near plane instead -- pushed out by 1000/fov and swung by the attack animation,
                // the same construction the first-person raygun beam uses.
                int leftAmount = 1;
                ItemStack itemstack = player.getMainHandItem();
                if (!itemstack.is(ACItemRegistry.GALENA_GAUNTLET.get())) {
                    leftAmount = -leftAmount;
                }
                // Camera#getNearPlane now requires the fov argument in 26.2.
                int fov = minecraft.options.fov().get().intValue();
                double d7 = 1000.0D / (double) fov;
                float f = player.getAttackAnim(partialTicks);
                float f1 = Mth.sin(Mth.sqrt(f) * (float) Math.PI);
                Vec3 vec3 = this.entityRenderDispatcher.camera.getNearPlane(fov).getPointOnPlane((float) leftAmount * 0.525F, -0.7F);
                vec3 = vec3.scale(d7);
                vec3 = vec3.yRot(f1 * 0.5F);
                vec3 = vec3.xRot(-f1 * 0.7F);
                float d4 = (float) (Mth.lerp((double) partialTicks, player.xo, player.getX()) + vec3.x);
                float d5 = (float) (Mth.lerp((double) partialTicks, player.yo, player.getY()) + vec3.y);
                float d6 = (float) (Mth.lerp((double) partialTicks, player.zo, player.getZ()) + vec3.z);
                float f3 = player.getEyeHeight();
                Vec3 behind = controller.getViewVector(partialTicks).normalize().scale(-0.2F);
                fromVec = new Vec3(d4, d5 + f3, d6).add(behind);
            } else {
                fromVec = entity.getControllerHandPos(player, partialTicks);
            }
            // The weapon end uses the same interpolated position the model is drawn at (state.x/y/z, set by
            // EntityRenderer#extractRenderState to lerp(partialTicks, entity.xOld, entity.getX())); the raw
            // entity.position() is the tick position and put the bolt's end a tick behind the weapon. The bob
            // is folded in here because the item is drawn bobbed, so this is where the weapon really is.
            Vec3 toVec = new Vec3(state.x, state.y + bob + 0.24F, state.z);
            poseStack.pushPose();
            // The bolt's endpoints are absolute world coordinates, so back the pose out of the entity
            // translation the dispatcher applied and leave it at the world origin in camera space. The bob is
            // backed out with it: it belongs to the weapon, and letting it ride the whole bolt would lift the
            // hand end off the hand.
            poseStack.translate(-state.x, -state.y - bob, -state.z);
            int segCount = Mth.clamp((int) entity.distanceTo(player) + 2, 3, 30);
            float spreadFactor = Mth.clamp((10 - entity.distanceTo(player)) / 10F * 0.2F, 0.01F, 0.2F);
            float returnProgress = entity.getReturnProgress(partialTicks);
            LightningBoltData.BoltRenderInfo boltData = new LightningBoltData.BoltRenderInfo(0.0F, spreadFactor, 0.0F, 0.0F,
                    new Vector4f(0.1F + returnProgress * 0.9F, 0.1F, 0.9F - returnProgress * 0.8F, 0.8F), 0.1F);
            LightningBoltData bolt1 = new LightningBoltData(boltData, fromVec, toVec, segCount)
                    .size(0.1F)
                    .lifespan(1)
                    .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE)
                    .fade(LightningBoltData.FadeFunction.NONE);
            LightningRender lightningRender = getLightingRender(entity.getUUID());
            lightningRender.update(entity, bolt1, partialTicks);
            lightningRender.submit(partialTicks, poseStack, submitNodeCollector);
            poseStack.popPose();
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
