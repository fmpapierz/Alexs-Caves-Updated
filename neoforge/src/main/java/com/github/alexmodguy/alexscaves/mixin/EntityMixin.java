package com.github.alexmodguy.alexscaves.mixin;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * NeoForge-only {@code Entity} patches.
 *
 * <p>The magnetic half of this class -- the {@code MagneticEntityAccessor} duck, the per-entity magnetic state,
 * the per-tick {@code MagnetUtil.tickMagnetism} call, and the attachment-face overrides for eye position, turning
 * and bounding box -- moved to {@code :common} {@link EntityMagnetismMixin} so that Fabric gets it: Fabric
 * previously had no magnetic entity layer at all, nothing implemented the duck, so every magnetic read was
 * {@code Vec3.ZERO} and every write was discarded. That mixin is listed in BOTH mixin configs, so NeoForge keeps
 * identical behaviour; it also replaced the NeoForge attachment (which auto-created a serialised
 * {@code magnetic_data} NBT tag on every entity merely asked about magnetism) with plain mixin fields, matching
 * what 1.21.1 did with SynchedEntityData.
 *
 * <p>The sibling {@code ItemEntityMixin} was DELETED in the same pass, not moved: {@code ItemEntity.tick()} calls
 * {@code super.tick()} in both the vanilla and the NeoForge-patched jar, so {@code Entity#tick}'s TAIL already
 * covers item entities and keeping both applied magnetism twice per tick here.
 *
 * <p>Only things that genuinely cannot live in {@code :common} remain below.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow
    private Level level;

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract boolean onGround();

    @Shadow
    public abstract double getY();

    // Part-id assignment moved to :common EntityPartIdMixin / LivingEntityPartIdMixin, so Fabric gets it too:
    // it is pure vanilla code, and without it the first swing at a multipart body part crashed the Fabric client.

    @Inject(
            method = {"Lnet/minecraft/world/entity/Entity;collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    //must override entire method for compatibility with Radium mod
    public void ac_collide(Vec3 deltaIn, CallbackInfoReturnable<Vec3> cir) {
        Entity thisEntity = (Entity) (Object) this;
        // Skip this mixin for ICustomCollisions entities - they have their own collide() override
        if (thisEntity instanceof com.github.alexmodguy.alexscaves.citadel.server.entity.collision.ICustomCollisions) {
            return;
        }

        AABB aabb = this.getBoundingBox();
        //AC CODE START
        List<VoxelShape> list;
        //fix infinity voxel collection crash for ItemEntity
        if (this.getY() > this.level().getMinY() - 200) {
            list = this.level().getEntityCollisions(thisEntity, aabb.expandTowards(deltaIn));
            List<VoxelShape> list2 = MagnetUtil.getMovingBlockCollisions(thisEntity, aabb);
            list = ImmutableList.<VoxelShape>builder().addAll(list).addAll(list2).build();
        } else {
            list = List.of();
        }
        //AC CODE END
        Vec3 vec3 = deltaIn.lengthSqr() == 0.0D ? deltaIn : Entity.collideBoundingBox(thisEntity, deltaIn, aabb, this.level(), list);
        boolean flag = deltaIn.x != vec3.x;
        boolean flag1 = deltaIn.y != vec3.y;
        boolean flag2 = deltaIn.z != vec3.z;
        boolean flag3 = this.onGround() || flag1 && deltaIn.y < 0.0D;
        float stepHeight = thisEntity.maxUpStep();
        if (stepHeight > 0.0F && flag3 && (flag || flag2)) {
            Vec3 vec31 = Entity.collideBoundingBox(thisEntity, new Vec3(deltaIn.x, stepHeight, deltaIn.z), aabb, this.level, list);
            Vec3 vec32 = Entity.collideBoundingBox(thisEntity, new Vec3(0.0D, stepHeight, 0.0D), aabb.expandTowards(deltaIn.x, 0.0D, deltaIn.z), this.level, list);
            if (vec32.y < (double) stepHeight) {
                Vec3 vec33 = Entity.collideBoundingBox(thisEntity, new Vec3(deltaIn.x, 0.0D, deltaIn.z), aabb.move(vec32), this.level(), list).add(vec32);
                if (vec33.horizontalDistanceSqr() > vec31.horizontalDistanceSqr()) {
                    vec31 = vec33;
                }
            }

            if (vec31.horizontalDistanceSqr() > vec3.horizontalDistanceSqr()) {
                cir.setReturnValue(vec31.add(Entity.collideBoundingBox(thisEntity, new Vec3(0.0D, -vec31.y + deltaIn.y, 0.0D), aabb.move(vec31), this.level(), list)));
                return;
            }
        }

        cir.setReturnValue(vec3);
    }

    @Inject(
            method = {"Lnet/minecraft/world/entity/Entity;isInWater()Z"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    public void ac_isInWater(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LivingEntity living && living.getActiveEffectsMap() != null && living.hasEffect(ACEffectRegistry.BUBBLED) && living.canBreatheUnderwater() && !living.getType().builtInRegistryHolder().is(ACTagRegistry.RESISTS_BUBBLED)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = {"Lnet/minecraft/world/entity/Entity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"},
            remap = true,
            cancellable = true,
            at = {@At(
                    // 1.21.1 injected after Block#updateEntityAfterFallOn, which vanilla called ONLY once the
                    // collision response had already been applied -- so the bounce it wrote was the last word.
                    // 26.2 deleted that method and generalised bounce into Entity#restituteMovementAfterCollisions
                    // (block/entity restitution), which is THE equivalent point and, crucially, runs AFTER
                    // checkFallDamage. Anchoring on checkFallDamage instead was wrong twice over: it fires on
                    // every tick whether or not anything was hit, and anything it writes to deltaMovement is then
                    // overwritten by restitute. Vanilla only calls this when something was actually collided
                    // with, which is the "did we land" gate the old call site gave us for free.
                    // NOTE THE FIVE ARGUMENTS. NeoForge PATCHES move() to call its own
                    // restituteMovementAfterCollisions(BlockPos, BlockState, boolean, boolean, Vec3) overload
                    // ("Pass down the bounce position to our extensions"); vanilla's 4-arg form still exists but
                    // is @Deprecated and is NOT the one move() calls here. Targeting the vanilla signature -- read
                    // from the vanilla sources jar -- matched nothing, and because this config sets
                    // injectors.defaultRequire 0, it failed SILENTLY and the boots simply stopped bouncing.
                    // Hence require = 1 below: this must never fail quietly again.
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;restituteMovementAfterCollisions(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;ZZLnet/minecraft/world/phys/Vec3;)V",
                    shift = At.Shift.AFTER
            )},
            require = 1
    )
    public void ac_move(MoverType moverType, Vec3 vec3, CallbackInfo ci) {
        // verticalCollisionBelow, not just onGround(): this must be the frame we hit the floor, not a wall
        // scrape or a ceiling bump. onEntityLand multiplies horizontal velocity by 1.9, so every spurious call
        // compounds -- firing it per-tick mid-air is what sent the wearer to lightspeed at ~1.9^n.
        if ((Object) this instanceof LivingEntity living && living.verticalCollisionBelow
                && living.getItemBySlot(EquipmentSlot.FEET).is(ACItemRegistry.RAINBOUNCE_BOOTS.get())) {
            RainbounceBootsItem.onEntityLand(living, vec3);
        }
    }
}
