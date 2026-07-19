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

    // TODO(26.2-render): the Galena-Gauntlet no-using-item-slowdown behaviour (ac_saveMovementInputBeforeSlowdown /
    // ac_restoreMovementInputForGalenaGauntlet) was removed here — its injection targeted NeoForge's ClientHooks
    // (loader-specific, doesn't resolve on Fabric) and its body was already disabled because 26.2 removed
    // ClientInput#forwardImpulse / #leftImpulse (movement is now ClientInput#moveVector). Reimplement loader-agnostically
    // against moveVector when re-enabling.
}
