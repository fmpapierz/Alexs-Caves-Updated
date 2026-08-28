package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.entity.util.VillagerUndergroundCabinMapTrade;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.VillagerTrade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies {@code cartographers_sell_cabin_maps} / {@code wandering_traders_sell_cabin_maps} to the underground
 * cabin map trades. The trades themselves are datapack entries in 26.2 (see
 * {@link VillagerUndergroundCabinMapTrade}), which is why the config cannot live with them: JSON has no way to ask
 * a mod config. Filtering the candidate list a trade set rolls from is the equivalent of 1.20.1 simply not adding
 * the listing in {@code VillagerTradesEvent} / {@code WandererTradesEvent}, and it leaves every other trade — and
 * every other mod's — untouched.
 */
@Mixin(AbstractVillager.class)
public class AbstractVillagerMixin {

    @ModifyExpressionValue(
            method = "addOffersFromTradeSet",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/trading/TradeSet;getTrades()Lnet/minecraft/core/HolderSet;"),
            require = 1
    )
    private HolderSet<VillagerTrade> ac_dropDisabledCabinMapTrades(HolderSet<VillagerTrade> trades) {
        List<Holder<VillagerTrade>> kept = new ArrayList<>(trades.size());
        for (Holder<VillagerTrade> trade : trades) {
            if (VillagerUndergroundCabinMapTrade.isEnabled(trade)) {
                kept.add(trade);
            }
        }
        // Every other trade set in the game is untouched, so hand the original set straight back and let vanilla
        // keep whatever HolderSet flavour (usually a tag) it had.
        return kept.size() == trades.size() ? trades : HolderSet.direct(kept);
    }
}
