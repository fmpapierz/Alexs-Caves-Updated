package com.github.alexmodguy.alexscaves.citadel.client.shader;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// TODO(26.2-render): the post-processing pipeline was rewritten (PostChain ctor/process/getTempTarget,
// RenderTarget.blitToScreen/bindWrite/clear and GlStateManager all removed/moved). This is an unused
// feature; effect loading and rendering are neutralized to compiling no-ops while the Identifier
// registry bookkeeping is preserved.
public class PostEffectRegistry {

    private static List<Identifier> registry = new ArrayList<>();

    private static Map<Identifier, PostEffect> postEffects = new HashMap<>();

    public static void clear(){
        for(PostEffect postEffect : postEffects.values()){
            postEffect.close();
        }
        postEffects.clear();
    }

    public static void registerEffect(Identifier resourceLocation) {
        registry.add(resourceLocation);
    }

    public static void onInitializeOutline() {
        // TODO(26.2-render): rebuild post chains via the new ShaderManager/FrameGraph pipeline.
        clear();
        for (Identifier resourceLocation : registry) {
            postEffects.put(resourceLocation, new PostEffect(null, null, false));
        }
    }

    public static void resize(int x, int y) {
        for (PostEffect postEffect : postEffects.values()) {
            postEffect.resize(x, y);
        }
    }

    public static RenderTarget getRenderTargetFor(Identifier resourceLocation) {
        PostEffect effect = postEffects.get(resourceLocation);
        return effect == null ? null : effect.getRenderTarget();
    }

    public static void renderEffectForNextTick(Identifier resourceLocation) {
        PostEffect effect = postEffects.get(resourceLocation);
        if (effect != null) {
            effect.setEnabled(true);
        }
    }

    public static void blitEffects() {
        // TODO(26.2-render): RenderTarget.blitToScreen/clear/bindWrite and GlStateManager blend
        // setup were removed; rendering of post effects is disabled.
        for (PostEffect postEffect : postEffects.values()) {
            if (postEffect.postChain != null && postEffect.isEnabled()) {
                postEffect.setEnabled(false);
            }
        }
    }

    public static void clearAndBindWrite(RenderTarget mainTarget) {
        // TODO(26.2-render): RenderTarget.clear/bindWrite removed; no-op.
    }

    public static void processEffects(RenderTarget mainTarget) {
        // TODO(26.2-render): PostChain.process signature changed and RenderTarget.bindWrite removed; no-op.
    }

    private static class PostEffect {
        private PostChain postChain;
        private RenderTarget renderTarget;
        private boolean enabled;

        public PostEffect(PostChain postChain, RenderTarget renderTarget, boolean enabled) {
            this.postChain = postChain;
            this.renderTarget = renderTarget;
            this.enabled = enabled;
        }

        public PostChain getPostChain() {
            return postChain;
        }

        public RenderTarget getRenderTarget() {
            return renderTarget;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public void close() {
            if (postChain != null) {
                postChain.close();
            }
        }

        public void resize(int x, int y) {
            // TODO(26.2-render): PostChain.resize removed; no-op.
        }
    }
}
