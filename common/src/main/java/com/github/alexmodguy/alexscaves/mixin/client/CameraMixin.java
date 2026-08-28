package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.event.ACCameraHooks;
import com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.entity.util.ShakesScreen;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void move(float zoom, float dy, float dx);

    @Shadow
    protected abstract void setPosition(Vec3 vec3);

    @Shadow
    private float getMaxZoom(float maxZoom) {
        return 0;
    }

    @Shadow
    protected abstract void setRotation(float p_90573_, float p_90574_);

    @Shadow
    private float yRot;

    @Shadow
    private float xRot;

    @Shadow
    private boolean initialized;

    @Shadow
    private Entity entity;

    @Shadow
    private boolean detached;

    // 26.2 moved the body of the old setup(BlockGetter, Entity, boolean, boolean, float) into the private
    // alignWithEntity(float). TAIL is the only correct point: it lands after both setPosition() calls and
    // after vanilla's own detached move(), so nothing here gets overwritten. This is why the screen shake
    // cannot live on ViewportEvent.ComputeCameraAngles, which fires mid-method.
    @Inject(
            method = {"Lnet/minecraft/client/Camera;alignWithEntity(F)V"},
            remap = true,
            at = @At(value = "TAIL")
    )
    public void ac_alignWithEntity(float partialTicks, CallbackInfo ci) {
        // Handle magnetic attachment. Direction.UP is in here too, unlike 1.20.1: vanilla places the camera at
        // entity position + Camera.eyeHeight, a field it only refreshes from Entity#getEyeHeight(), and the
        // mirrored ceiling eye height that EntityMagnetismMixin writes at refreshDimensions() is not guaranteed
        // to have reached the client copy of the entity when the attachment face arrives by packet. Positioning
        // straight off the attachment geometry makes the camera sit where the hanging model's head is drawn --
        // a body height below the ceiling -- rather than at the standing eye height near it.
        Direction dir = MagnetUtil.getEntityMagneticDirection(this.entity);
        if (dir != Direction.DOWN) {
            this.setPosition(MagnetUtil.getEyePositionForAttachment(this.entity, dir, partialTicks));
            if (this.detached) {
                if (Minecraft.getInstance().options.getCameraType().isMirrored()) {
                    this.setRotation(this.yRot + 180.0F, -this.xRot);
                }
                this.move(-this.getMaxZoom(4.0F), 0.0F, 0.0F);
            }
        }

        // Push the detached camera back for the large rideable mounts, on top of vanilla's own zoom.
        if (this.detached) {
            float extraZoom = ACCameraHooks.getExtraZoomDistance(Minecraft.getInstance().getCameraEntity());
            if (extraZoom > 0.0F) {
                this.move(-this.getMaxZoom(extraZoom), 0.0F, 0.0F);
            }
        }

        Entity player = Minecraft.getInstance().getCameraEntity();
        if (player != null && AlexsCaves.CLIENT_CONFIG.screenShaking.get()) {
            float tremorAmount = ClientProxy.renderNukeSkyDarkFor > 0 ? 1.5F : 0F;
            if (player instanceof PossessesCamera watcherEntity) {
                tremorAmount = watcherEntity.isPossessionBreakable()
                        ? AlexsCaves.PROXY.getPossessionStrengthAmount(partialTicks)
                        : 0F;
            }
            if (tremorAmount == 0) {
                double shakeDistanceScale = 64;
                double distance = Double.MAX_VALUE;
                AABB aabb = player.getBoundingBox().inflate(shakeDistanceScale);
                for (Mob screenShaker : Minecraft.getInstance().level.getEntitiesOfClass(Mob.class, aabb,
                        (mob -> mob instanceof ShakesScreen))) {
                    ShakesScreen shakesScreen = (ShakesScreen) screenShaker;
                    if (shakesScreen.canFeelShake(player) && screenShaker.distanceTo(player) < distance) {
                        distance = screenShaker.distanceTo(player);
                        tremorAmount = Math.min((1F - (float) Math.min(1, distance / shakesScreen.getShakeDistance()))
                                * Math.max(shakesScreen.getScreenShakeAmount(partialTicks), 0F), 2.0F);
                    }
                }
            }
            if (tremorAmount > 0) {
                if (ClientProxy.lastTremorTick != player.tickCount) {
                    RandomSource rng = player.level().getRandom();
                    ClientProxy.randomTremorOffsets[0] = rng.nextFloat();
                    ClientProxy.randomTremorOffsets[1] = rng.nextFloat();
                    ClientProxy.randomTremorOffsets[2] = rng.nextFloat();
                    ClientProxy.lastTremorTick = player.tickCount;
                }
                float intensity = (float) (tremorAmount * Minecraft.getInstance().options.screenEffectScale().get());
                this.move(
                        ClientProxy.randomTremorOffsets[0] * 0.2F * intensity,
                        ClientProxy.randomTremorOffsets[1] * 0.2F * intensity,
                        ClientProxy.randomTremorOffsets[2] * 0.5F * intensity);
            }
        }
    }

    @Inject(
            method = {"Lnet/minecraft/client/Camera;getFluidInCamera()Lnet/minecraft/world/level/material/FogType;"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    public void ac_getFluidInCamera(CallbackInfoReturnable<FogType> cir) {
        if (initialized && Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasEffect(ACEffectRegistry.BUBBLED) && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            cir.setReturnValue(FogType.WATER);
        }
    }
}
