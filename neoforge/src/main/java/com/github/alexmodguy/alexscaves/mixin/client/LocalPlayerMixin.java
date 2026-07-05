package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin extends AbstractClientPlayer {

    @Shadow
    public ClientInput input;

    private boolean wasUnderAcid;
    private boolean wasUnderPurpleSoda;

    @Unique
    private float ac_savedForwardImpulse;
    @Unique
    private float ac_savedLeftImpulse;

    public LocalPlayerMixin(ClientLevel clientLevel, GameProfile gameProfile) {
        super(clientLevel, gameProfile);
    }

    @Inject(method = "Lnet/minecraft/client/player/LocalPlayer;updateIsUnderwater()Z",
            at = @At("TAIL"))
    private void ac_updateIsUnderwater(CallbackInfoReturnable<Boolean> cir) {
        // TODO(26.2): NeoForge FluidType + Entity#getEyeInFluidType() were removed in 26.2; the AcidFluidType /
        // PurpleSodaFluidType system needs reimplementing against the new fluid API (FlowingFluid + fluid tags).
        // Detect via eye fluid state against the AC acid/soda source fluids until then.
        net.minecraft.world.level.material.Fluid eyeFluid = ((net.minecraft.world.entity.Entity) (Object) this)
                .level().getFluidState(net.minecraft.core.BlockPos.containing(((net.minecraft.world.entity.Entity) (Object) this).getEyePosition())).getType();
        boolean underAcid = eyeFluid == ACFluidRegistry.ACID_FLUID_SOURCE.get() || eyeFluid == ACFluidRegistry.ACID_FLUID_FLOWING.get();
        boolean underPurpleSoda = eyeFluid == ACFluidRegistry.PURPLE_SODA_FLUID_SOURCE.get() || eyeFluid == ACFluidRegistry.PURPLE_SODA_FLUID_FLOWING.get();
        if(wasUnderAcid != underAcid){
            if(underAcid){
                this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ACSoundRegistry.ACID_SUBMERGE.get(), SoundSource.AMBIENT, 1.0F, 1.0F, false);
            }else{
                this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ACSoundRegistry.ACID_UNSUBMERGE.get(), SoundSource.AMBIENT, 1.0F, 1.0F, false);
            }
        }
        if(wasUnderPurpleSoda != underPurpleSoda){
            if(underPurpleSoda){
                this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ACSoundRegistry.PURPLE_SODA_SUBMERGE.get(), SoundSource.AMBIENT, 1.0F, 1.0F, false);
            }else{
                this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), ACSoundRegistry.PURPLE_SODA_UNSUBMERGE.get(), SoundSource.AMBIENT, 1.0F, 1.0F, false);
            }
        }
        wasUnderAcid = underAcid;
        wasUnderPurpleSoda = underPurpleSoda;
    }

    /**
     * Save the original movement input values before vanilla applies the using-item slowdown.
     * This is injected right after the MovementInputUpdateEvent is fired.
     */
    @Inject(method = "aiStep",
            at = @At(value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/client/ClientHooks;onMovementInputUpdate(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/client/player/ClientInput;)V",
                    shift = At.Shift.AFTER))
    private void ac_saveMovementInputBeforeSlowdown(CallbackInfo ci) {
        // TODO(26.2-render): ClientInput#forwardImpulse / #leftImpulse were REMOVED in 26.2.
        // Movement input is now ClientInput#moveVector (protected Vec2, inaccessible from this mixin's
        // package) plus the Input record of boolean key presses (ClientInput#keyPresses). The
        // Galena-Gauntlet no-slowdown behaviour must be reimplemented against moveVector via an
        // accessor/invoker (cross-cutting). Original logic preserved:
        //   ac_savedForwardImpulse = this.input.forwardImpulse;
        //   ac_savedLeftImpulse = this.input.leftImpulse;
        // Injection target descriptor retargeted to the 26.2 ClientHooks#onMovementInputUpdate(Player,ClientInput)
        // signature (was ...Input) so this mixin loads without an InvalidInjectionException; body still deferred.
    }

    /**
     * Restore movement input when using Galena Gauntlet to prevent the vanilla using-item slowdown.
     * The Galena Gauntlet is a combat item that shouldn't slow the player while being used.
     * This is injected at the autoJumpTime check, which is right after the slowdown is applied.
     */
    @Inject(method = "aiStep",
            at = @At(value = "FIELD",
                    target = "Lnet/minecraft/client/player/LocalPlayer;autoJumpTime:I",
                    ordinal = 0))
    private void ac_restoreMovementInputForGalenaGauntlet(CallbackInfo ci) {
        // TODO(26.2-render): see ac_saveMovementInputBeforeSlowdown above - ClientInput#forwardImpulse /
        // #leftImpulse were REMOVED in 26.2. Restore-after-slowdown must be reimplemented against
        // ClientInput#moveVector (cross-cutting). Original logic preserved:
        //   if (this.isUsingItem() && this.getUseItem().is(ACItemRegistry.GALENA_GAUNTLET.get())) {
        //       this.input.forwardImpulse = ac_savedForwardImpulse;
        //       this.input.leftImpulse = ac_savedLeftImpulse;
        //   }
    }
}
