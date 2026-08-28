package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.platform.Network;
import com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil;
import com.github.alexmodguy.alexscaves.server.entity.util.MagneticEntityAccessor;
import com.github.alexmodguy.alexscaves.server.message.UpdateMagneticDataMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The magnetic half of what used to be the {@code :neoforge}-only {@code EntityMixin}: the
 * {@link MagneticEntityAccessor} duck itself, the per-entity magnetic state, the per-tick magnetism
 * call, and the attachment-face overrides for eye position / turning / bounding box.
 *
 * <p>This lives in {@code :common} because Fabric had NO magnetic entity layer whatsoever:
 * {@code MagnetUtil.tickMagnetism} had no caller that could do anything, nothing implemented the duck,
 * so every {@code getEntityMagneticDelta} read {@code Vec3.ZERO} and every write was discarded. The
 * only force left was {@code MagnetBlockEntity.pushEntity} -- a flat, unaccumulated 0.2/tick impulse
 * inside a one-block beam -- which is why ingots only "sometimes" attracted and why several behaved
 * worse than one: without the per-entity accumulator here, every source sums linearly instead of being
 * blended into one delta and decayed to 8% a tick.
 *
 * <p>Item entities are covered by this one injection because {@code ItemEntity.tick()} calls
 * {@code super.tick()} (true in vanilla AND in the NeoForge-patched jar). Do not add an
 * {@code ItemEntityMixin} on top -- that applies magnetism twice per tick, which is exactly why the
 * {@code :neoforge} one was deleted alongside this file being added.
 * {@code FallingBlockEntity.tick()} does not call super, which is why {@link FallingBlockEntityMixin}
 * legitimately calls {@code tickMagnetism} itself.
 *
 * <p>Every injection is {@code require = 1} on purpose: the {@code :neoforge} config that also loads
 * this class sets {@code injectors.defaultRequire 0}, so without it a moved anchor would fail
 * silently there.
 */
@Mixin(Entity.class)
public abstract class EntityMagnetismMixin implements MagneticEntityAccessor {

    @Shadow
    @Final
    protected SynchedEntityData entityData;

    @Shadow
    private Vec3 position;

    @Shadow
    private EntityDimensions dimensions;

    @Shadow
    private float eyeHeight;

    @Shadow
    private float xRot;

    @Shadow
    protected abstract void playStepSound(BlockPos pos, BlockState state);

    @Unique
    private float ac_magneticDeltaX;
    @Unique
    private float ac_magneticDeltaY;
    @Unique
    private float ac_magneticDeltaZ;
    @Unique
    private Direction ac_magneticFace = Direction.DOWN;
    @Unique
    private boolean ac_magneticDirty;

    @Unique
    private float ac_attachProgress = 0.0F;
    @Unique
    private float ac_prevAttachProgress = 0.0F;
    @Unique
    private Direction ac_prevAttachFace = Direction.DOWN;
    @Unique
    private int ac_jumpFlipCooldown = 0;
    @Unique
    private BlockPos ac_lastStepPos;

    @Inject(method = "tick()V", at = @At("TAIL"), require = 1)
    private void ac_tickMagnetism(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        this.ac_prevAttachProgress = this.ac_attachProgress;
        if (this.getPrevMagneticAttachmentFace() != this.getMagneticAttachmentFace()) {
            if (this.ac_attachProgress < 1.0F) {
                this.ac_attachProgress += 0.1F;
            } else if (this.ac_attachProgress >= 1.0F) {
                this.ac_prevAttachFace = this.getMagneticAttachmentFace();
            }
        } else {
            this.ac_attachProgress = 1.0F;
        }

        if (MagnetUtil.isPulledByMagnets(self)) {
            MagnetUtil.tickMagnetism(self);
            if (this.ac_jumpFlipCooldown > 0) {
                this.ac_jumpFlipCooldown--;
            }
        } else if (this.getMagneticAttachmentFace() != Direction.DOWN) {
            this.setMagneticAttachmentFace(Direction.DOWN);
            self.refreshDimensions();
        }
        // Re-arm the dirty flag while the state is non-default, so a non-default entity emits one packet per
        // tick even when nothing changed. Without this, the dedup below is not just a dedup: the delta
        // recursion in MagnetUtil.tickMagnetism (delta' = 0.072*delta + 0.08*pull) reaches a bit-stable float
        // fixed point within a few ticks whenever position and pull hold still -- an ingot pinned against a
        // magnet, an entity parked on a magnetic face. From there every setter sees an equal float, the flag
        // never sets again, and a player who STARTS tracking that entity afterwards would hold 0/DOWN forever
        // with no packet ever coming. The old per-setter sync had no such hole because it fired
        // unconditionally. One packet per tick per magnetic entity is still far below the dozens per tick
        // (three setters per magnet POI in a 5-block radius) that this rewrite was for.
        if (this.ac_magneticDeltaX != 0.0F || this.ac_magneticDeltaY != 0.0F || this.ac_magneticDeltaZ != 0.0F
                || this.getMagneticAttachmentFace() != Direction.DOWN) {
            this.ac_magneticDirty = true;
        }
        this.flushMagneticSync();
    }

    @Inject(method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void ac_getEyePosition(CallbackInfoReturnable<Vec3> cir) {
        if (this.getMagneticAttachmentFace() != Direction.DOWN) {
            cir.setReturnValue(MagnetUtil.getEyePositionForAttachment(
                    (Entity) (Object) this, this.getMagneticAttachmentFace(), 1.0F));
        }
    }

    /**
     * Covers {@code Direction.UP} as well, so both {@code getEyePosition} overloads answer from the same
     * attachment geometry. It used to skip UP and lean on the mirrored eye height from
     * {@link #ac_adjustEyeHeightForAttachment} instead, which only held while that field was up to date on
     * this side of the connection, and left the no-argument overload above returning a ceiling walker's eyes
     * a whole body height below its own feet.
     */
    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void ac_getEyePositionLerp(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Direction face = this.getMagneticAttachmentFace();
        if (face != Direction.DOWN) {
            cir.setReturnValue(MagnetUtil.getEyePositionForAttachment(
                    (Entity) (Object) this, face, partialTick));
        }
    }

    /**
     * The eye-height half of magnet ceiling/wall walking, previously a NeoForge-only {@code EntityEvent.Size}
     * handler ({@code CommonEvents.resizeEntity}) — Fabric got default eye heights, so a ceiling-walking
     * entity's eye level, and everything downstream of {@code getEyeY} (fluid checks, targeting), was computed
     * as if it stood on the floor. Runs at the same point the NeoForge hook patched in — right where
     * {@code refreshDimensions} has just written the vanilla eye height — and overwrites the field from the
     * CURRENT pose dimensions, which magnetism never modifies, so the mirror cannot compound across refreshes
     * the way the old event's read-modify-write of the live eye height could.
     *
     * <p>Only {@code refreshDimensions} reaches this, so a client that learns the attachment face from
     * {@code UpdateMagneticDataMessage} has to refresh there too — see that handler.
     */
    @Inject(method = "refreshDimensions()V", at = @At("TAIL"), require = 1)
    private void ac_adjustEyeHeightForAttachment(CallbackInfo ci) {
        Direction face = this.getMagneticAttachmentFace();
        if (face == Direction.UP) {
            this.eyeHeight = this.dimensions.height() - this.dimensions.eyeHeight();
        } else if (face.getAxis() != Direction.Axis.Y) {
            this.eyeHeight = 0.0F;
        }
    }

    /**
     * Vanilla {@code Entity.turn(double xo, double yo)} builds its PITCH delta from the SECOND argument
     * ({@code xDelta = yo * 0.15F}) and its YAW delta from the FIRST ({@code yDelta = xo * 0.15F}) -- read
     * from both jars, Entity.java:490 vanilla / 498 patched, identical bodies. So the first parameter is
     * the yaw amount and the second is the pitch amount, and {@code turnEntityOnMagnet(entity, xBy, yBy, ...)}
     * -- which applies its own first argument to XRot -- must be handed (pitch, yaw), i.e. (xBy, yBy) with
     * these names.
     */
    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void ac_turn(double yBy, double xBy, CallbackInfo ci) {
        if (this.getMagneticAttachmentFace() != Direction.DOWN) {
            ci.cancel();
            MagnetUtil.turnEntityOnMagnet((Entity) (Object) this, xBy, yBy,
                    this.getMagneticAttachmentFace());
        }
    }

    @Inject(method = "makeBoundingBox()Lnet/minecraft/world/phys/AABB;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void ac_makeBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if (this.entityData.isDirty() && this.getMagneticAttachmentFace() != Direction.DOWN) {
            cir.setReturnValue(MagnetUtil.rotateBoundingBox(
                    this.dimensions, this.getMagneticAttachmentFace(), this.position));
        }
    }

    @Override
    public float getMagneticDeltaX() {
        return this.ac_magneticDeltaX;
    }

    @Override
    public float getMagneticDeltaY() {
        return this.ac_magneticDeltaY;
    }

    @Override
    public float getMagneticDeltaZ() {
        return this.ac_magneticDeltaZ;
    }

    /**
     * Null-tolerant on purpose, and this is load-bearing rather than paranoia. {@code Entity}'s own constructor
     * calls {@code setPos(0,0,0)} (Entity.java:329 patched / 321 vanilla), which calls {@code makeBoundingBox()},
     * which lands in {@link #ac_makeBoundingBox} -- so this getter can be reached DURING construction. Mixin
     * transplants a mixin's field initialisers into the target constructor just after the superclass {@code <init>}
     * call, which should put {@code ac_magneticFace = DOWN} well before that line, but the previous NeoForge
     * implementation read an attachment that defaulted to DOWN and so could never observe the gap at all. Returning
     * DOWN for null keeps that guarantee instead of trusting initialiser placement: a null here would read as
     * "attached to something", and {@code MagnetUtil.rotateBoundingBox} would NPE on the switch for every entity
     * ever constructed.
     */
    @Override
    public Direction getMagneticAttachmentFace() {
        return this.ac_magneticFace == null ? Direction.DOWN : this.ac_magneticFace;
    }

    @Override
    public Direction getPrevMagneticAttachmentFace() {
        return this.ac_prevAttachFace == null ? Direction.DOWN : this.ac_prevAttachFace;
    }

    @Override
    public float getAttachmentProgress(float partialTicks) {
        return this.ac_prevAttachProgress
                + (this.ac_attachProgress - this.ac_prevAttachProgress) * partialTicks;
    }

    @Override
    public void setMagneticDeltaX(float f) {
        if (f != this.ac_magneticDeltaX) {
            this.ac_magneticDeltaX = f;
            this.ac_magneticDirty = true;
        }
    }

    @Override
    public void setMagneticDeltaY(float f) {
        if (f != this.ac_magneticDeltaY) {
            this.ac_magneticDeltaY = f;
            this.ac_magneticDirty = true;
        }
    }

    @Override
    public void setMagneticDeltaZ(float f) {
        if (f != this.ac_magneticDeltaZ) {
            this.ac_magneticDeltaZ = f;
            this.ac_magneticDirty = true;
        }
    }

    @Override
    public void setMagneticAttachmentFace(Direction dir) {
        if (dir != null && dir != this.ac_magneticFace) {
            this.ac_magneticFace = dir;
            this.ac_magneticDirty = true;
        }
    }

    @Override
    public void setUnclampedXRot(float value) {
        this.xRot = value;
    }

    /**
     * ONE packet per entity per tick. The old {@code syncMagneticData()} fired from every setter, and
     * {@code MagnetUtil.setEntityMagneticDelta} calls three of them, and {@code tickMagnetism} calls
     * that once per magnet POI in a 5-block radius plus once more -- dozens of packets per entity per
     * tick inside a neodymium node, multiplied by the number of magnetic entities.
     */
    @Override
    public void flushMagneticSync() {
        if (!this.ac_magneticDirty) {
            return;
        }
        this.ac_magneticDirty = false;
        Entity self = (Entity) (Object) this;
        if (!self.level().isClientSide()) {
            // getMagneticAttachmentFace(), not the raw field: the payload writes it with buf.writeEnum, which NPEs
            // on null.
            Network.sendToPlayersTrackingEntityAndSelf(self, new UpdateMagneticDataMessage(
                    self.getId(), this.ac_magneticDeltaX, this.ac_magneticDeltaY,
                    this.ac_magneticDeltaZ, this.getMagneticAttachmentFace()));
        }
    }

    @Override
    public void postMagnetJump() {
        this.ac_jumpFlipCooldown = 20;
    }

    @Override
    public boolean canChangeDirection() {
        return this.ac_jumpFlipCooldown <= 0 && this.getAttachmentProgress(1.0F) == 1.0F;
    }

    @Override
    public void stepOnMagnetBlock(BlockPos pos) {
        if (this.ac_lastStepPos == null || this.ac_lastStepPos.distSqr(pos) > 2) {
            this.ac_lastStepPos = pos;
            this.playStepSound(pos, ((Entity) (Object) this).level().getBlockState(pos));
        }
    }
}
