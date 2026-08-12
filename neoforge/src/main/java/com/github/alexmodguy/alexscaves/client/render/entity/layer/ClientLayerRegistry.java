package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.bus.api.SubscribeEvent;

public class ClientLayerRegistry {

    /**
     * Nothing to do here any more. The 1.21.1 version walked every entity type and every player skin to attach
     * {@link com.github.alexmodguy.alexscaves.client.render.entity.layer.ACPotionEffectLayer}, which needed this
     * NeoForge-only event and a public {@code addLayer} — 26.2 made that {@code protected final}. AC now attaches
     * the layer from {@code LivingEntityRendererPotionLayerMixin} in {@code :common}, so both loaders get it from
     * one implementation, including renderers registered after this event fires.
     */
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
    }
}
