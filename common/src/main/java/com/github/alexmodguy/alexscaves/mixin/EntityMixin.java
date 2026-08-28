package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.citadel.server.entity.collision.ICustomCollisions;
import com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.RainbounceBootsItem;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.google.common.collect.ImmutableList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Shared {@code Entity} patches, in {@code :common} so both loaders get them (the magnetic attachment layer
 * lives separately in {@link EntityMagnetismMixin}). These used to sit in a {@code :neoforge}-only mixin,
 * which left Fabric without rainbounce-boot bouncing, without the BUBBLED in-water simulation, and without
 * collisions against magnet-moved block entities.
 *
 * <p>The old NeoForge mixin replaced the ENTIRE {@code collide()} body with a 1.20.1-era copy to splice the
 * moving-block shapes in, which also reverted 26.2's rewritten step-up algorithm for every entity. The
 * {@code @ModifyVariable} below splices the same shapes into the entity-collider list instead and leaves the
 * vanilla algorithm alone.
 *
 * <p>Every injection is {@code require = 1} on purpose: the {@code :neoforge} config that also loads this
 * class sets {@code injectors.defaultRequire 0}, so without it a moved anchor would fail silently there.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    /**
     * Splices magnet-moved block collisions ({@code AbstractMovingBlockEntity} shapes) into the entity-collider
     * list that every subsequent collision resolution step in {@code collide()} (including step-up) consumes.
     * {@code ICustomCollisions} entities are skipped, as the old override skipped them entirely, and so is
     * anything far below the world floor — the old "infinity voxel collection" ItemEntity guard, kept so the
     * entity scan never runs on a degenerate deep-void bounding box.
     */
    @ModifyVariable(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE_ASSIGN",
                    target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
            ),
            require = 1
    )
    private List<VoxelShape> ac_addMovingBlockCollisions(List<VoxelShape> entityColliders) {
        Entity self = (Entity) (Object) this;
        if (self instanceof ICustomCollisions || self.getY() <= self.level().getMinY() - 200) {
            return entityColliders;
        }
        List<VoxelShape> movingBlockShapes = MagnetUtil.getMovingBlockCollisions(self, self.getBoundingBox());
        if (movingBlockShapes.isEmpty()) {
            return entityColliders;
        }
        return ImmutableList.<VoxelShape>builder().addAll(entityColliders).addAll(movingBlockShapes).build();
    }

    @Inject(
            method = "isInWater()Z",
            cancellable = true,
            at = @At(value = "HEAD"),
            require = 1
    )
    private void ac_isInWater(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LivingEntity living && living.getActiveEffectsMap() != null && living.hasEffect(ACEffectRegistry.BUBBLED) && living.canBreatheUnderwater() && !living.getType().builtInRegistryHolder().is(ACTagRegistry.RESISTS_BUBBLED)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
            at = {@At(
                    // 1.21.1 injected after Block#updateEntityAfterFallOn, which vanilla called ONLY once the
                    // collision response had already been applied -- so the bounce it wrote was the last word.
                    // 26.2 deleted that method and generalised bounce into Entity#restituteMovementAfterCollisions
                    // (block/entity restitution), which is THE equivalent point and, crucially, runs AFTER
                    // checkFallDamage. Anchoring on checkFallDamage instead was wrong twice over: it fires on
                    // every tick whether or not anything was hit, and anything it writes to deltaMovement is then
                    // overwritten by restitute. Vanilla only calls this when something was actually collided
                    // with, which is the "did we land" gate the old call site gave us for free.
                    // TWO @At TARGETS, ONE PER LOADER. NeoForge PATCHES move() to call its own
                    // restituteMovementAfterCollisions(BlockPos, BlockState, boolean, boolean, Vec3) overload
                    // ("Pass down the bounce position to our extensions"); vanilla's 4-arg form still exists in
                    // the patched jar but is @Deprecated and is NOT the one move() calls there, while on Fabric
                    // move() calls only the 4-arg vanilla form. Each target therefore matches exactly once on its
                    // own loader and zero times on the other, and require = 1 holds on both; targeting only the
                    // vanilla signature on NeoForge once matched NOTHING and (under that config's
                    // injectors.defaultRequire 0) failed SILENTLY, so the boots simply stopped bouncing.
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;restituteMovementAfterCollisions(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;ZZLnet/minecraft/world/phys/Vec3;)V",
                    shift = At.Shift.AFTER
            ), @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;restituteMovementAfterCollisions(Lnet/minecraft/world/level/block/state/BlockState;ZZLnet/minecraft/world/phys/Vec3;)V",
                    shift = At.Shift.AFTER
            )},
            require = 1
    )
    private void ac_move(MoverType moverType, Vec3 vec3, CallbackInfo ci) {
        // verticalCollisionBelow, not just onGround(): this must be the frame we hit the floor, not a wall
        // scrape or a ceiling bump. onEntityLand multiplies horizontal velocity by 1.9, so every spurious call
        // compounds -- firing it per-tick mid-air is what sent the wearer to lightspeed at ~1.9^n.
        if ((Object) this instanceof LivingEntity living && living.verticalCollisionBelow
                && living.getItemBySlot(EquipmentSlot.FEET).is(ACItemRegistry.RAINBOUNCE_BOOTS.get())) {
            RainbounceBootsItem.onEntityLand(living, vec3);
        }
    }
}
