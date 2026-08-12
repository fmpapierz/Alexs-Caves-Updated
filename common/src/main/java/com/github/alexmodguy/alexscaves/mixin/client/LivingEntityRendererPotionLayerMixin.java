package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.entity.layer.ACPotionEffectLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Attaches {@link ACPotionEffectLayer} to every living entity renderer — AC's potion effects (irradiated,
 * bubbled, darkness incarnate, sugar rush) draw on whatever the player has applied them to, vanilla mobs and
 * other mods' mobs included.
 *
 * <p>1.21.1 did this with NeoForge's {@code EntityRenderersEvent.AddLayers}, walking every entity type and
 * every player skin. That is a NeoForge-only event, and 26.2 also made {@code LivingEntityRenderer#addLayer}
 * {@code protected final} — the NeoForge-patched sources show it as public, but vanilla, which {@code :common}
 * compiles against, does not. Hooking the constructor covers both loaders with one implementation and picks up
 * renderers registered after the event would have fired.</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererPotionLayerMixin<S extends LivingEntityRenderState, M extends EntityModel<? super S>> {

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "<init>", at = @At("RETURN"))
    private void ac_addPotionEffectLayer(EntityRendererProvider.Context context, M model, float shadow, CallbackInfo ci) {
        List<RenderLayer<S, M>> layers = ((LivingEntityRendererLayersAccessor<S, M>) this).ac_getLayers();
        // Raw, deliberately: the layer only ever reads LivingEntityRenderState fields and the parent's model,
        // so it is safe on any renderer, but its declared S cannot be every renderer's S at once. This is how
        // the 1.21.1 version was typed too.
        layers.add((RenderLayer) new ACPotionEffectLayer((RenderLayerParent) this));
    }
}
