package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHandlers;
import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSourceEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stores the source entity on every {@code EntityRenderState} (runs for all entity renderers, living and
 * non-living, via {@code EntityRenderer.extractRenderState}), so custom non-living AC renderers can reach
 * the entity from their {@code submit} pass to animate and render their Citadel models.
 */
@Mixin(EntityRenderer.class)
public class EntityRendererExtractMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void ac_storeSourceEntityRaw(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        ((ACRenderStateSourceEntity) state).ac_setSourceEntityRaw(entity);
        // Vanilla 26.2 has no partialTick on the render state (NeoForge patches one in, which :common cannot
        // see), so carry it ourselves rather than re-sampling the delta tracker mid-frame.
        ((ACRenderStateSourceEntity) state).ac_setSourcePartialTickRaw(partialTick);
    }

    /**
     * AC-native replacement for Citadel's {@code EventGetOutlineColor}. 26.2 has no separate
     * {@code appearsGlowing()} flag: a non-zero {@code outlineColor} both enables and tints the outline, so
     * writing one here is what makes the entity glow. The {@code !=} gate is exactly NeoForge's old
     * {@code out != in} opt-in, so an entity AC does not care about keeps whatever colour vanilla (or
     * another mod) extracted.
     */
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void ac_applyOutlineColor(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        int color = ACClientEventHandlers.getEntityOutlineColor(entity, state.outlineColor);
        if (color != state.outlineColor) {
            state.outlineColor = ARGB.opaque(color);
        }
    }
}
