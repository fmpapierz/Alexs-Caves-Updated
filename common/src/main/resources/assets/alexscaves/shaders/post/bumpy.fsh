#version 330

#moj_import <minecraft:globals.glsl>

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

// Ported from Citadel's pre-26.2 program shaders/program/bumpy.fsh, which 26.2 can no longer load
// (shaders/program/ is gone). oneTexel came from the old vertex shader; the old per-second Time
// uniform is now Globals.GameTime, which runs 0..1 over 24000 ticks -- i.e. 1200 seconds.
//
// The texture size comes from textureSize() rather than the SamplerInfo UBO this originally declared: that
// block is filled in by vanilla's own PostChain and has no BindGroupLayout a mod can bind, so ACPostTarget --
// which runs this pass by hand -- has no way to supply it. Same reasoning as post/ac_blur.fsh.
const float SECONDS = 1200.0;

void main() {
    vec2 oneTexel = 1.0 / vec2(textureSize(InSampler, 0));
    vec2 offset = vec2(0.0);

    float frequency = 10.0;
    float amplitude = 2.0;
    float time = GameTime * SECONDS;

    offset.x = sin(texCoord.y * frequency + time * 0.5) * oneTexel.x * amplitude;
    offset.y = cos(texCoord.x * frequency + time * 0.7) * oneTexel.y * amplitude;

    fragColor = texture(InSampler, texCoord + offset);
}
