#version 330

#moj_import <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform HologramConfig {
    vec2 Frequency;
    vec2 WobbleAmount;
};

in vec2 texCoord;

out vec4 fragColor;

// Ported from the pre-26.2 program shaders/program/hologram.fsh, which 26.2 can no longer load
// (shaders/program/ is gone). Frequency/WobbleAmount were program-level uniform defaults and are now
// supplied by the post chain; the old per-second Time uniform is now Globals.GameTime, which runs
// 0..1 over 24000 ticks -- i.e. 1200 seconds.
const float SECONDS = 1200.0;

vec3 hue(float h) {
    float r = abs(h * 6.0 - 3.0) - 1.0;
    float g = 2.0 - abs(h * 6.0 - 2.0);
    float b = 2.0 - abs(h * 6.0 - 4.0);
    return clamp(vec3(r, g, b), 0.0, 1.0);
}

vec3 HSVtoRGB(vec3 hsv) {
    return ((hue(hsv.x) - 1.0) * hsv.y + 1.0) * hsv.z;
}

vec3 RGBtoHSV(vec3 rgb) {
    vec3 hsv = vec3(0.0);
    hsv.z = max(rgb.r, max(rgb.g, rgb.b));
    float minComponent = min(rgb.r, min(rgb.g, rgb.b));
    float c = hsv.z - minComponent;

    if (c != 0.0) {
        hsv.y = c / hsv.z;
        vec3 delta = (hsv.z - rgb) / c;
        delta.rgb -= delta.brg;
        delta.rg += vec2(2.0, 4.0);
        if (rgb.r >= hsv.z) {
            hsv.x = delta.b;
        } else if (rgb.g >= hsv.z) {
            hsv.x = delta.r;
        } else {
            hsv.x = delta.g;
        }
        hsv.x = fract(hsv.x / 6.0);
    }
    return hsv;
}

void main() {
    float time = GameTime * SECONDS;
    float xOffset = sin(texCoord.y * Frequency.x + time * 3.1415926535 * 2.0) * WobbleAmount.x;
    float yOffset = cos(texCoord.x * Frequency.y + time * 3.1415926535 * 2.0) * WobbleAmount.y;
    float lineScale = sin(texCoord.y * 512.0 + time * 3.1415926535 * 16.0);
    float lineColor = 1.0;
    if (lineScale < -0.5) {
        lineColor = 0.75;
    }
    vec2 offset = vec2(xOffset, yOffset);
    vec4 rgb = texture(InSampler, texCoord + offset);
    vec3 hsv = RGBtoHSV(rgb.rgb * vec3(lineColor, lineColor, lineColor));
    hsv.x = fract(0.55);
    fragColor = vec4(HSVtoRGB(hsv), 1.0);
}
