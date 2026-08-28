package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.citadel.client.rewards.CitadelCapes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws the Alex's Caves developer / contributor capes. There is no cape render layer to add in 26.2 — the cape
 * (and the elytra texture that matches it) is part of the {@code PlayerSkin} the vanilla layers already read — so
 * swapping the texture in here is the whole feature, and it works identically on both loaders.
 */
@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerCapeMixin {

    @ModifyReturnValue(method = "getSkin()Lnet/minecraft/world/entity/player/PlayerSkin;", at = @At("RETURN"), require = 1)
    private PlayerSkin ac_rewardCape(PlayerSkin original) {
        CitadelCapes.Cape cape = CitadelCapes.getCurrentCape((Player) (Object) this);
        if (cape == null) {
            return original;
        }
        ClientAsset.Texture texture = new ClientAsset.ResourceTexture(cape.getTexture(), cape.getTexture());
        return new PlayerSkin(original.body(), texture, texture, original.model(), original.secure());
    }
}
