package com.github.alexmodguy.alexscaves.mixin.client;

import net.minecraft.client.renderer.MapRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * NOTE(26.2-render): this mixin has nothing left to do and should be deleted along with its two registrations
 * (<code>common/src/main/resources/alexscaves.common-client.mixins.json</code> and
 * <code>neoforge/src/main/resources/alexscaves.mixins.json</code>, which this file may not touch).
 *
 * <p>Its only job in 1.21.1 was to stash {@code MapRenderer.MapInstance#draw}'s PoseStack / MultiBufferSource /
 * packed light in {@code ClientEvents.lastVanillaMap*}, so that {@code ClientEvents.renderVanillaMapDecoration}
 * could over-draw an underground-cabin icon on a vanilla filled map. Three separate things have removed the need:</p>
 *
 * <ul>
 *   <li>The consumer is gone. That over-draw was triggered from {@code MapDecoration#render(int)} — a <b>Forge
 *       extension method</b> ({@code remap = false}) that does not exist in 26.2 vanilla. The {@code MapDecorationMixin}
 *       that called it was dropped before this port branch began, so nothing calls
 *       {@code AlexsCaves.PROXY.renderVanillaMapDecoration} any more and the {@code lastVanillaMap*} fields no
 *       longer exist on {@code ClientEvents}.</li>
 *   <li>The decoration is gone. {@code ACVanillaMapUtil.getUndergroundCabinDecoration()} returns
 *       {@code MapDecorationTypes.WOODLAND_MANSION}; AC never registers its own {@code MapDecorationType}, so
 *       {@code isUndergroundCabinDecoration} is false for every decoration actually placed on a map.</li>
 *   <li>The hack is obsolete. Since {@code MapDecorationType} became a data-driven registry with its own
 *       {@code asset_id} sprite in the {@code map_decorations} atlas, vanilla's own {@code MapRenderer#render}
 *       draws a modded decoration with no client hook at all. Restoring the cabin icon in 26.2 means adding
 *       {@code data/alexscaves/map_decoration_type/underground_cabin.json} + its atlas sprite and pointing
 *       {@code getUndergroundCabinDecoration()} at it — all outside this file, and none of it a render port.</li>
 * </ul>
 *
 * <p>Capturing the 26.2 arguments here would be pointless besides: the draw target is now a
 * {@code SubmitNodeCollector} whose work is deferred and flushed at the end of the frame, so a collector cached
 * from a previous call is not something a later immediate-mode draw could write into.</p>
 */
@Mixin(MapRenderer.class)
public class MapRendererMapInstanceMixin {
}
