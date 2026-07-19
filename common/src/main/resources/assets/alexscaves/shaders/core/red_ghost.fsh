#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec4 overlayColor;
in vec2 texCoord0;

out vec4 fragColor;

// Port of the pre-26.2 rendertype_red_ghost.fsh: take the brightest channel and re-tint the whole model to a
// single ember colour, so the dinosaur spirit reads as an orange ghost of itself. Per-geometry only -- no post
// chain, no separate target -- so it bakes directly (see ACInternalShaders.RED_GHOST).
//
// Faithful to the original in three details that were previously lost, each of which is load-bearing:
//   * the discard tests the TEXTURE's alpha (before vertexColor is folded in), so the spirit's fade-in --
//     which arrives as vertexColor.a -- fades smoothly instead of popping in once alpha clears the cutout;
//   * there is NO lightmap multiply. The original never had one (its inherited vertex stage was the emissive
//     one, which produces no lightMapColor); adding one washed every face to a constant ~full brightness;
//   * fog is linear_fog_fade, i.e. the colour is scaled toward zero with distance rather than mixed toward
//     FogColor. Under the additive blend, scaling to zero is what makes the ghost fade out. 26.2 spells that
//     as 1.0 - total_fog_value(...), the same thing vanilla's rendertype_lightning.fsh does.
// (The original applied ColorModulator twice -- once before the discard and again after. That is a no-op here,
// since this path's ColorModulator is always white, so it is applied once.)
const vec3 GHOST_TINT = vec3(0.9, 0.3, 0.05);

void main() {
    vec4 color = texture(Sampler0, texCoord0) * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    color *= vertexColor;
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);

    float fade = 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    vec4 fadedColor = color * fade;

    float brightest = max(fadedColor.r, max(fadedColor.g, fadedColor.b));
    fragColor = vec4(brightest * GHOST_TINT, fadedColor.a);
}
