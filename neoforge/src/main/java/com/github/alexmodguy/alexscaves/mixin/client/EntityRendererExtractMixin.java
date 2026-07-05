package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSourceEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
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
    }
}
