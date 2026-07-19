package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.item.RaygunItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class RaygunRenderHelper {

    private static final Identifier RAYGUN_RAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raygun/raygun_ray.png");
    private static final Identifier RAYGUN_BLUE_RAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raygun/raygun_blue_ray.png");

    private static void renderRay(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, Vec3 vec3, float useAmount, float offset, boolean irradiated, boolean blue) {
        float f2 = -1.0F * (offset * 0.25F % 1.0F);
        poseStack.pushPose();
        float length = (float) (vec3.length());
        vec3 = vec3.normalize();
        float f5 = (float) Math.acos(vec3.y);
        float f6 = (float) Math.atan2(vec3.z, vec3.x);
        poseStack.mulPose(Axis.YP.rotationDegrees(((Mth.PI / 2F) - f6) * Mth.RAD_TO_DEG));
        poseStack.mulPose(Axis.XP.rotationDegrees(f5 * Mth.RAD_TO_DEG));
        poseStack.mulPose(Axis.YP.rotationDegrees(offset * 3.0F));
        // TODO(26.2-render): re-emit the ray quads (and the irradiated post effect) through the submit pipeline.
        // 1.21.1 built two crossed quads directly into a MultiBufferSource VertexConsumer using
        // ACRenderTypes.getRaygunRay(...), and triggered Citadel's PostEffectRegistry.renderEffectForNextTick(
        // ClientProxy.IRRADIATED_SHADER) when irradiated. MultiBufferSource and the direct addVertex/setColor/setUv/
        // setNormal builder were removed/changed in 26.2; quads must now be submitted via SubmitNodeCollector. The
        // orientation math above and the RAYGUN_RAY/RAYGUN_BLUE_RAY textures are preserved for the reimplementation.
        poseStack.popPose();
    }

    public static void renderRaysFor(LivingEntity entity, Vec3 rayFrom, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTick, boolean firstPerson, int firstPersonPass) {
        if (entity.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof RaygunItem && entity.isUsingItem()) {
            ItemStack stack = entity.getItemInHand(InteractionHand.MAIN_HAND);
            float useRaygunAmount = RaygunItem.getUseTime(stack) / 5F;
            float ageInTicks = entity.tickCount + partialTick;
            Vec3 rayPosition = RaygunItem.getLerpedRayPosition(stack, partialTick);
            boolean blue = false;
            Level level = Minecraft.getInstance().level;
            if (level != null) {
                var gammaRayHolder = ACEnchantmentRegistry.getEnchantmentHolder(level, ACEnchantmentRegistry.GAMMA_RAY);
                blue = gammaRayHolder.isPresent()
                        && net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(gammaRayHolder.get(), stack) > 0;
            }
            if (rayPosition != null && RaygunItem.getUseTime(stack) >= 5F) {
                Vec3 gunPos = getGunOffset(entity, partialTick, firstPerson, entity.getMainArm() == HumanoidArm.LEFT);
                Vec3 vec3 = rayPosition.subtract(rayFrom.add(gunPos));
                poseStack.pushPose();
                poseStack.translate(gunPos.x, gunPos.y, gunPos.z);
                if(firstPersonPass == 0 || firstPersonPass == 1){
                    RaygunRenderHelper.renderRay(poseStack, submitNodeCollector, vec3, useRaygunAmount, ageInTicks, false, blue);
                }
                if((firstPersonPass == 0 || firstPersonPass == 2) && AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()){
                    RaygunRenderHelper.renderRay(poseStack, submitNodeCollector, vec3, useRaygunAmount, ageInTicks, true, blue);
                }
                poseStack.popPose();
            }
        }
        if (entity.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof RaygunItem && entity.isUsingItem()) {
            ItemStack stack = entity.getItemInHand(InteractionHand.OFF_HAND);
            float useRaygunAmount = RaygunItem.getUseTime(stack) / 5F;
            float ageInTicks = entity.tickCount + partialTick;
            Vec3 rayPosition = RaygunItem.getLerpedRayPosition(stack, partialTick);
            boolean blue = false;
            Level level = Minecraft.getInstance().level;
            if (level != null) {
                var gammaRayHolder = ACEnchantmentRegistry.getEnchantmentHolder(level, ACEnchantmentRegistry.GAMMA_RAY);
                blue = gammaRayHolder.isPresent()
                        && net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(gammaRayHolder.get(), stack) > 0;
            }
            if (rayPosition != null && RaygunItem.getUseTime(stack) >= 5F) {
                Vec3 gunPos = getGunOffset(entity, partialTick, firstPerson, entity.getMainArm() == HumanoidArm.RIGHT);
                Vec3 vec3 = rayPosition.subtract(rayFrom.add(gunPos));
                poseStack.pushPose();
                poseStack.translate(gunPos.x, gunPos.y, gunPos.z);
                if(firstPersonPass == 0 || firstPersonPass == 1){
                    RaygunRenderHelper.renderRay(poseStack, submitNodeCollector, vec3, useRaygunAmount, ageInTicks, false, blue);
                }
                if(firstPersonPass == 0 || firstPersonPass == 2){
                    RaygunRenderHelper.renderRay(poseStack, submitNodeCollector, vec3, useRaygunAmount, ageInTicks, true, blue);
                }
                poseStack.popPose();
            }
        }
    }

    private static Vec3 getGunOffset(LivingEntity entity, float partialTicks, boolean firstPerson, boolean left) {
        int i = left ? -1 : 1;
        if(firstPerson){
            int fov = Minecraft.getInstance().options.fov().get().intValue();
            double d7 = 1000.0D / (double) fov;
            // Camera#getNearPlane now requires the fov argument in 26.2.
            Vec3 vec3 = Minecraft.getInstance().getEntityRenderDispatcher().camera.getNearPlane(fov).getPointOnPlane((float)i * 0.35F, -0.25F);
            float f = entity.getAttackAnim(partialTicks);
            float f1 = Mth.sin(Mth.sqrt(f) * (float) Math.PI);
            vec3 = vec3.scale(d7);
            vec3 = vec3.yRot(f1 * 0.5F);
            vec3 = vec3.xRot(-f1 * 0.7F);
            return vec3;
        }else{
            float yBodyRot = Mth.lerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
            Vec3 offset = new Vec3(entity.getBbWidth() * -0.5F * i, entity.getBbHeight() * 0.8F, 0).yRot((float) Math.toRadians(-yBodyRot));
            Vec3 armViewExtra = entity.getViewVector(partialTicks).normalize().scale(1.5F);
            return offset.add(armViewExtra);
        }
    }
}
