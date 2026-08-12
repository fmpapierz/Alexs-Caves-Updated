#version 330

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;

// The bubbled wobble, for things seen through moving water. Same construction as core/gel.vsh -- see that file
// for why this pairs with vanilla's core/entity.fsh and what changed from the pre-26.2 source -- but a tighter,
// shallower displacement: three times the spatial frequency at less than half the amplitude, and a plain sine on
// Y rather than gel's abs(), so it ripples symmetrically instead of only bulging upward.
void main() {
    float animation = GameTime * 3000.0;
    float xs = cos(Position.x * 3.0 + animation + 0.5);
    float ys = sin(Position.y * 3.0 + animation);
    float zs = cos(Position.z * 3.0 + animation - 0.5);
    vec4 animatedPos = vec4(Position, 1.0) + vec4(xs * 0.05, ys * 0.05, zs * 0.05, 0.0);

    gl_Position = ProjMat * ModelViewMat * animatedPos;

    sphericalVertexDistance = fog_spherical_distance(animatedPos.xyz);
    cylindricalVertexDistance = fog_cylindrical_distance(animatedPos.xyz);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, Color);
    lightMapColor = sample_lightmap(Sampler2, UV2);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = UV0;
}
