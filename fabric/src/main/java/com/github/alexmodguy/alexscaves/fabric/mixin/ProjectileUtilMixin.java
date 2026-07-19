package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.server.entity.util.MultipartHitHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * Fabric copy of the multipart pick bridge. Fabric has no native multipart at all, so this is the sole path that
 * makes AC's virtual body-parts pickable (attack / interact / projectile hits). See {@link MultipartHitHelper}.
 */
@Mixin(ProjectileUtil.class)
public class ProjectileUtilMixin {

    // Player crosshair pick (attack / interact): Minecraft.pick -> LocalPlayer.raycastHitResult -> LocalPlayer.pick
    // -> this (Entity except, ..., double maxValue) overload. This is the one that makes body-parts hittable in melee.
    @Inject(
            method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void alexscaves_includeMultipartPartsCrosshair(Entity except, Vec3 from, Vec3 to, AABB box,
                                                                  Predicate<Entity> matching, double maxValue,
                                                                  CallbackInfoReturnable<EntityHitResult> cir) {
        EntityHitResult combined = MultipartHitHelper.includePartHits(except.level(), except, from, to, box, matching, 0.0F, cir.getReturnValue());
        if (combined != cir.getReturnValue()) {
            cir.setReturnValue(combined);
        }
    }

    // Projectile ray-traces (arrows etc.) use this (Level, Entity, ..., float entityMargin) overload.
    @Inject(
            method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void alexscaves_includeMultipartParts(Level level, Entity source, Vec3 from, Vec3 to, AABB targetSearchArea,
                                                         Predicate<Entity> matching, float entityMargin,
                                                         CallbackInfoReturnable<EntityHitResult> cir) {
        EntityHitResult combined = MultipartHitHelper.includePartHits(level, source, from, to, targetSearchArea, matching, entityMargin, cir.getReturnValue());
        if (combined != cir.getReturnValue()) {
            cir.setReturnValue(combined);
        }
    }
}
