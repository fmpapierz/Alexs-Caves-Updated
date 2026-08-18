#version 330

uniform sampler2D InSampler;
uniform sampler2D BlurSampler;

// Filled by PostPass: one vec2 for the output target, then one vec2 per input in declaration order
// (see PostPass#addToFrame). Our pass declares In then Blur, so a third vec2 for the blur target
// follows InSize in the buffer; we do not need it, and vanilla's spiderclip.fsh -- the two-input
// model this shader is built on -- likewise declares only the first two members.
layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

in vec2 texCoord;

out vec4 fragColor;

// The 1.21.1 shader read the field of view from a Citadel-supplied `_FOV` uniform, which does not exist
// in 26.2. A mod-declared uniform block IS honoured by a 26.2 chain (PostChain#createPass adds every key
// of the pass's `uniforms` map to the bind group layout), but its value is baked once from the chain JSON
// when the PostPass is constructed and can never be updated from Java -- so a `WatcherConfig` UBO would be
// exactly as constant as this line, with an extra std140 layout to get wrong. 70.0 is the value the old
// watcher_blur.json declared as `_FOV`'s default, and the vanilla default FOV. The effect is a soft radial
// falloff rather than a projection-accurate warp, so a constant is faithful.
const float FOV_DEGREES = 70.0;

void main() {
    vec4 ScaledTexel = texture(InSampler, texCoord);
    vec4 BlurTexel = texture(BlurSampler, texCoord);

    // Distance from the eye to this pixel on a virtual near plane one unit away. At the centre of the
    // screen this is exactly 1.0, so circleDistance is 1.0 and the two blur terms cancel -- the middle
    // is the untouched scene. Toward the edges it grows quadratically, and past the centre circleDistance
    // exceeds 1.0, so the rim is the sharp image PLUS a multiple of the blur. That overshoot is the
    // original's, and it is what makes the rim glow rather than merely smear; it is left unclamped
    // deliberately. `ScreenSize` was another legacy uniform and is only ever used for the aspect ratio,
    // which SamplerInfo.InSize (the true pixel size of minecraft:main) gives us exactly.
    float aspect = InSize.x / InSize.y;
    float centerDistance = length(vec3(1., (2. * texCoord - 1.) * vec2(aspect, 1.) * tan(radians(FOV_DEGREES / 2.))));
    float circleDistance = (centerDistance * centerDistance);

    vec4 OutTexel = ScaledTexel - BlurTexel + BlurTexel * circleDistance;
    // Alpha is forced to 1.0 on purpose: the subtract-and-scale above produces arbitrary alpha, and the
    // final blit pass would otherwise carry it into minecraft:main.
    fragColor = vec4(OutTexel.rgb, 1.0);
}
