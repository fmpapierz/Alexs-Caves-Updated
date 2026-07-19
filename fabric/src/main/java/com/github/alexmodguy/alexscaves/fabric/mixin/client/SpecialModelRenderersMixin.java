package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.item.ACSpecialItemRenderer;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers AC's {@code alexscaves:istack} special model renderer on Fabric. NeoForge does this through
 * {@code RegisterSpecialModelRendererEvent}; vanilla's {@link SpecialModelRenderers#bootstrap()} populates the
 * private {@code ID_MAPPER}, so we inject at its tail and add AC's entry. Without it, the ~44 AC item models whose
 * JSON references {@code "type": "alexscaves:istack"} fail to parse and render as the missing-model placeholder.
 */
@Mixin(SpecialModelRenderers.class)
public class SpecialModelRenderersMixin {

    @Shadow
    @Final
    private static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void alexscaves$registerIstack(CallbackInfo ci) {
        ID_MAPPER.put(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "istack"),
                ACSpecialItemRenderer.Unbaked.MAP_CODEC);
    }
}
