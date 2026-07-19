package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Fabric equivalent of NeoForge's {@code ComputeFovModifierEvent}: drawing the Dreadbow narrows the FOV.
 *
 * <p>NeoForge patches {@link AbstractClientPlayer#getFieldOfViewModifier} by replacing its trailing
 * {@code return Mth.lerp(effectScale, 1.0F, modifier);} with {@code return ClientHooks.getFieldOfViewModifier(this,
 * modifier, effectScale);}, and the event seeds its value with that same lerp. Wrapping that one {@code Mth.lerp}
 * call is therefore the exact patch point: it is the only lerp in the method, and — unlike {@code @At("RETURN")} —
 * it is not reached by the earlier {@code return 0.1F} scoping branch, which NeoForge also leaves unrouted.
 *
 * <p>Parity is bug-for-bug and deliberate: AC replaces the value with {@code getFovModifier() * ...}, i.e. the RAW
 * pre-lerp modifier (the wrapped call's third argument), so the {@code fovEffectScale} option is ignored while the
 * Dreadbow is drawn. Do not route this through {@code original.call} to "fix" it — that would diverge from NeoForge.
 */
@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerFovMixin {

    @WrapOperation(method = "getFieldOfViewModifier(ZF)F",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
    private float alexscaves$dreadbowFov(float effectScale, float start, float modifier, Operation<Float> original) {
        Player player = (Player) (Object) this;
        ItemStack itemstack = player.getUseItem();
        if (player.isUsingItem()) {
            if (itemstack.is(ACItemRegistry.DREADBOW.get())) {
                int i = player.getTicksUsingItem();
                float f1 = (float) i / 20.0F;
                if (f1 > 1.0F) {
                    f1 = 1.0F;
                } else {
                    f1 *= f1;
                }
                return modifier * (1.0F - f1 * 0.15F);
            }
        }
        return original.call(effectScale, start, modifier);
    }
}
