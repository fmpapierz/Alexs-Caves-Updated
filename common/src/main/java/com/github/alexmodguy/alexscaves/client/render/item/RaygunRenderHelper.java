package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.item.RaygunItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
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

    /**
     * One pass of the ray: two crossed triangles from the gun muzzle to the impact point, scrolling their V
     * coordinate with {@code offset} so the texture streams along the beam.
     *
     * <p>Two things moved in 26.2. The geometry now goes through {@code submitCustomGeometry} instead of a
     * {@code MultiBufferSource} VertexConsumer -- the draw is deferred, but everything it needs is captured
     * here, and {@code SubmitNodeCollection#submitCustomGeometry} copies the pose, so the surrounding
     * push/pop still bounds it correctly. And the irradiated pass no longer asks Citadel to queue a post
     * effect ({@code PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER)}): in 26.2
     * {@code ACRenderTypes.getRaygunRay(texture, true)} draws into AC's own irradiated output target, which
     * arms the glow composite by itself -- the same two-stage effect, expressed as a render type.</p>
     */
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
        // v scrolls with the use time (f2) and v1 trails it by the ray's own length, so a longer beam shows
        // more of the texture rather than stretching it. All pre-26.2 constants, unchanged.
        final float v = -1.0F + f2;
        final float v1 = length + v;
        final float endWidth = 1.3F;
        final float startMiddle = 0;
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getRaygunRay(blue ? RAYGUN_BLUE_RAY : RAYGUN_RAY, irradiated), (pose, buffer) -> {
            vertex(buffer, pose, startMiddle, 0.0F, 0, 0.5F, v);
            vertex(buffer, pose, -endWidth, length, 0, 0.0F, v1);
            vertex(buffer, pose, endWidth, length, 0, 1.0F, v1);

            vertex(buffer, pose, 0, 0.0F, startMiddle, 0.5F, v);
            vertex(buffer, pose, 0, length, endWidth, 1F, v1);
            vertex(buffer, pose, 0, length, -endWidth, 0F, v1);
        });
        poseStack.popPose();
    }

    /**
     * The 1.21.1 {@code vertex(...)} helper. The raygun ray type is
     * {@code ACInternalShaders.ENERGY_SWIRL_TRANSLUCENT_TRIANGLES} over {@code DefaultVertexFormat.ENTITY} with
     * {@code useLightmap()}, so every element the old builder wrote is still expected -- including the fixed
     * full-bright light the original passed. The colour is plain opaque white: the pre-26.2 body derived its
     * r/g/b from a hardcoded {@code f8 = 1F}. The normal is written raw, as before; the pipeline is EMISSIVE
     * and NO_CARDINAL_LIGHTING, so nothing samples it.
     */
    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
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
