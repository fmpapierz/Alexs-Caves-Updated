package com.github.alexmodguy.alexscaves.client.event;

import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.AtlatitanEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.GumWormSegmentEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorsaurusEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class ACCameraHooks {

    private ACCameraHooks() {
    }

    /** Extra detached-camera pushback for the big rideable mounts, or 0 when none applies. */
    public static float getExtraZoomDistance(Entity cameraEntity) {
        if (cameraEntity == null || !cameraEntity.isPassenger()) {
            return 0.0F;
        }
        Entity vehicle = cameraEntity.getVehicle();
        if (vehicle instanceof SubmarineEntity) {
            return 4.0F;
        }
        if (vehicle instanceof TremorsaurusEntity) {
            return 2.0F;
        }
        if (vehicle instanceof AtlatitanEntity) {
            return 4.0F;
        }
        if (vehicle instanceof TremorzillaEntity) {
            return 10.0F;
        }
        if (vehicle instanceof GumWormSegmentEntity) {
            return 12.0F;
        }
        return 0.0F;
    }

    /**
     * Whether AC wants to drive the camera roll at all. Callers must check this rather than testing
     * {@link #computeRoll} against zero: the wobble crosses zero twice a cycle, and on those frames the
     * roll must still be taken from AC rather than left at whatever set it last.
     */
    public static boolean shouldRoll(Entity cameraEntity) {
        return cameraEntity instanceof LivingEntity living && living.hasEffect(ACEffectRegistry.STUNNED);
    }

    /** Camera roll in degrees for the stunned wobble. Only meaningful when {@link #shouldRoll} passes. */
    public static float computeRoll(Entity cameraEntity, float partialTick) {
        return (float) (Math.sin((cameraEntity.tickCount + partialTick) * 0.2F) * 10F);
    }
}
