#version 330

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in vec3 Normal;

uniform sampler2D Sampler1;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec4 overlayColor;
out vec2 texCoord0;

// The pre-26.2 red_ghost had NO vertex shader of its own: rendertype_red_ghost.json declared
// "vertex": "rendertype_entity_translucent_emissive", i.e. it inherited VANILLA's. This reproduces that
// vanilla stage, which matters for two reasons:
//   * minecraft_mix_light() applies per-face diffuse shading, clamped to [0.4 .. 1.0] by
//     MINECRAFT_AMBIENT_LIGHT/MINECRAFT_LIGHT_POWER. Without it every face -- including the interior and
//     back faces NO_CULL lets through -- emits at full brightness into an additive blend, so the only thing
//     modulating the image is how many layers a pixel crosses. That reads as blotchy, form-less brightness.
//   * emissive means NO lightmap: there is deliberately no lightMapColor here, matching the original fsh,
//     which never declared one.
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, Color);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = UV0;
}
