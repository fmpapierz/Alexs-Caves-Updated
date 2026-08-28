#version 330

uniform sampler2D InSampler;
uniform sampler2D InDepthSampler;

// Filled by PostPass: one vec2 for the output target, then one vec2 per input in declaration order.
// Our pass declares In then InDepth, so a third vec2 (the depth input's size) follows InSize in the
// buffer; we do not need it, and vanilla's spiderclip.fsh likewise declares only the first members
// it uses (same convention as alexscaves:post/watcher_blur).
layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

in vec2 texCoord;

out vec4 fragColor;

// Ported from the pre-26.2 program shaders/program/submarine_light.fsh, which 26.2 can no longer load
// (shaders/program/ is gone). Two legacy uniforms were replaced the same way alexscaves:post/watcher_blur
// replaced them: `_FOV` was a Citadel-supplied uniform that no longer exists and a 26.2 chain uniform
// could only ever hold the constant its JSON declares, so the old default (70.0, the vanilla default FOV)
// is baked in; `ScreenSize` was only ever used for the aspect ratio, which SamplerInfo.InSize (the true
// pixel size of minecraft:main) gives us exactly. The near/far planes were already hard-coded
// approximations in 1.20.1 (the real projection used neither 0.1 nor 1000.0) and are kept verbatim:
// they only shape the falloff of the floodlight bloom, they do not need to match the projection.
const float FOV_DEGREES = 70.0;
const float NEAR = 0.1;
const float FAR = 1000.0;
const float EXPOSURE = 100.1;
const float AOE = 15.0;

float linearizeDepth(float depth) {
    float z = depth * 2.0 - 1.0;
    return (NEAR * FAR) / (FAR + NEAR - z * (FAR - NEAR));
}

void main() {
    float depth = linearizeDepth(texture(InDepthSampler, texCoord).r);
    float aspect = InSize.x / InSize.y;
    float dist = length(vec3(1.0, (2.0 * texCoord - 1.0) * vec2(aspect, 1.0) * tan(radians(FOV_DEGREES / 2.0))) * depth);
    // The original wrote sqrt(pow(u-0.5,2)+pow(v-0.5,2)); pow() is undefined for a negative base in GLSL,
    // so the mathematically identical length() replaces it.
    float d = length(texCoord - vec2(0.5));
    d = exp(-(d * AOE)) * EXPOSURE / (dist * 0.01);
    // Only far fragments (murky water beyond the geometry, at the hard-coded far plane's half) get the
    // brightening -- nearby geometry keeps its lit colors. Same cutoff as 1.20.1.
    if (depth > 500.0) {
        fragColor = vec4(texture(InSampler, texCoord).rgb * clamp(1.0 + d, 0.0, 10.0), 1.0);
    } else {
        fragColor = texture(InSampler, texCoord);
    }
}
