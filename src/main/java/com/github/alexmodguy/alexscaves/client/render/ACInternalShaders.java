package com.github.alexmodguy.alexscaves.client.render;

import javax.annotation.Nullable;

// TODO(26.2-render): net.minecraft.client.renderer.ShaderInstance was removed in 26.2. Custom mod shaders are now
// RenderPipelines (com.mojang.blaze3d.pipeline.RenderPipeline) registered through the new pipeline system rather than
// the old RegisterShadersEvent + ShaderInstance flow used by ClientProxy#registerShaders. This holder is stubbed to
// Object so it compiles; once the custom shaders are reauthored as pipelines, retype these fields/accessors and rewire
// ACRenderTypes + ClientProxy accordingly. Getters return null and setters are no-ops for now.
public class ACInternalShaders {

    @Nullable
    private static Object renderTypeFerrouslimeGelShader;
    @Nullable
    private static Object renderTypeHologramShader;
    @Nullable
    private static Object renderTypeIrradiatedShader;
    @Nullable
    private static Object renderTypeBlueIrradiatedShader;
    @Nullable
    private static Object renderTypeBubbledShader;
    @Nullable
    private static Object renderTypeSepiaShader;
    @Nullable
    private static Object renderTypeSepiaOutlineShader;
    @Nullable
    private static Object renderTypeRedGhostShader;
    @Nullable
    private static Object renderTypePurpleWitchShader;

    @Nullable
    public static Object getRenderTypeFerrouslimeGelShader() {
        return renderTypeFerrouslimeGelShader;
    }

    public static void setRenderTypeFerrouslimeGelShader(Object instance) {
        renderTypeFerrouslimeGelShader = instance;
    }

    public static void setRenderTypeHologramShader(Object instance) {
        renderTypeHologramShader = instance;
    }

    @Nullable
    public static Object getRenderTypeHologramShader() {
        return renderTypeHologramShader;
    }

    @Nullable
    public static Object getRenderTypeIrradiatedShader() {
        return renderTypeIrradiatedShader;
    }

    public static void setRenderTypeIrradiatedShader(Object instance) {
        renderTypeIrradiatedShader = instance;
    }

    @Nullable
    public static Object getRenderTypeBlueIrradiatedShader() {
        return renderTypeBlueIrradiatedShader;
    }

    public static void setRenderTypeBlueIrradiatedShader(Object instance) {
        renderTypeBlueIrradiatedShader = instance;
    }

    @Nullable
    public static Object getRenderTypeBubbledShader() {
        return renderTypeBubbledShader;
    }

    public static void setRenderTypeBubbledShader(Object instance) {
        renderTypeBubbledShader = instance;
    }

    @Nullable
    public static Object getRenderTypeSepiaShader() {
        return renderTypeSepiaShader;
    }

    public static void setRenderTypeSepiaShader(Object instance) {
        renderTypeSepiaShader = instance;
    }

    @Nullable
    public static Object getRenderTypeRedGhostShader() {
        return renderTypeRedGhostShader;
    }

    public static void setRenderTypeRedGhostShader(Object instance) {
        renderTypeRedGhostShader = instance;
    }

    @Nullable
    public static Object getRenderTypePurpleWitchShader() {
        return renderTypePurpleWitchShader;
    }

    public static void setRenderTypePurpleWitchShader(Object instance) {
        renderTypePurpleWitchShader = instance;
    }

}
