#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;

out vec4 fragColor;

// The cave book's aged-photograph look: every entity and widget drawn inside the book goes through this instead
// of its normal type, so illustrations read as sepia prints rather than live mobs.
//
// Port of the pre-26.2 rendertype_sepia.fsh. The colour matrix is verbatim, including its two oddities: the rows
// do not sum to 1 (so the image darkens as well as tinting), and alpha contributes to every output channel,
// which lifts partially transparent edges toward the paper colour instead of letting them go black.
//
// The fog term is the one real change. 26.2 dropped linear_fog_fade(); the equivalent is 1.0 - total_fog_value(),
// the same substitution core/red_ghost.fsh makes. It SCALES toward zero rather than mixing toward FogColor,
// which is what the original did and what keeps a sepia print from turning the colour of the sky.
// GLSL mat3 takes COLUMNS, and a column here is one input channel's contribution to (r, g, b) out.
const mat3 SEPIA = mat3(
    0.3, 0.3, 0.2,  // what the input's red   contributes to out r, g, b
    0.7, 0.6, 0.5,  // ...its green
    0.2, 0.1, 0.1   // ...its blue
);
const vec3 SEPIA_FROM_ALPHA = vec3(0.15, 0.15, 0.15);

void main() {
    vec4 color = texture(Sampler0, texCoord0) * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }

    float fade = 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);

    vec3 toned = SEPIA * color.rgb + SEPIA_FROM_ALPHA * color.a;

    fragColor = vec4(toned * fade, color.a);
}
