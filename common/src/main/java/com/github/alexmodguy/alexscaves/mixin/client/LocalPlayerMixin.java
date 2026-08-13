package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin extends AbstractClientPlayer {

    private boolean wasUnderAcid;
    private boolean wasUnderPurpleSoda;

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
     * The Galena Gauntlet is a combat item and must not suffer the vanilla using-item movement slowdown.
     *
     * <p>1.21.1 did this by saving input.forwardImpulse/leftImpulse either side of the {@code *= 0.2F} in
     * aiStep, anchored on NeoForge's ClientHooks#onMovementInputUpdate — loader-specific, and both the
     * anchor and the impulse fields are gone in 26.2. 26.2 applies the slowdown in
     * LocalPlayer#modifyInput as {@code newInput.scale(this.itemUseSpeedMultiplier())}, where the factor
     * comes from the used item's UseEffects data component. Forcing that factor to 1.0F for the gauntlet is
     * exactly equivalent to the old restore, needs one vanilla-only injection instead of two, and resolves
     * on both loaders.
     */
    @Inject(method = "Lnet/minecraft/client/player/LocalPlayer;itemUseSpeedMultiplier()F",
            at = @At("HEAD"),
            cancellable = true)
    private void ac_noGalenaGauntletSlowdown(CallbackInfoReturnable<Float> cir) {
        if (this.isUsingItem() && this.getUseItem().is(ACItemRegistry.GALENA_GAUNTLET.get())) {
            cir.setReturnValue(1.0F);
        }
    }
}
