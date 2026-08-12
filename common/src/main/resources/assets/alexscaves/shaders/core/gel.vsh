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

// Ferrouslime's gel: the slime's surface crawls, by displacing each vertex along a per-axis sine of its own
// position. Everything else here is vanilla's core/entity.vsh for the configuration this pipeline declares --
// no PER_FACE_LIGHTING, not EMISSIVE, overlay present -- which is why the pipeline can pair this stage with
// vanilla's core/entity.fsh unchanged, and why the outs below must match that file's ins exactly.
//
// Ported from the pre-26.2 rendertype_ferrouslime_gel.vsh with three mechanical changes:
//   * GameTime moved into the Globals UBO (globals.glsl). Its value is unchanged -- still
//     (gameTime % 24000 + partialTick) / 24000 -- so the 3000.0 multiplier keeps the original's speed.
//   * fog is now two distances taken from the raw position rather than one fog_distance() of the view-space
//     position, and the fog SHAPE uniform is gone. Both are fed the ANIMATED position, as the original did:
//     fog has to follow the displaced vertex, not the one it started from.
//   * the lightmap is a filtered sample_lightmap() rather than a texelFetch of UV2/16.
void main() {
    float animation = GameTime * 3000.0;
    float xs = cos(Position.x + animation);
    float ys = sin(Position.y + animation + 1.4);
    float zs = -sin(Position.z + animation);
    vec4 animatedPos = vec4(Position, 1.0) + vec4(xs * 0.12, abs(ys) * 0.12, zs * 0.12, 0.0);

    gl_Position = ProjMat * ModelViewMat * animatedPos;

    sphericalVertexDistance = fog_spherical_distance(animatedPos.xyz);
    cylindricalVertexDistance = fog_cylindrical_distance(animatedPos.xyz);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, Color);
    lightMapColor = sample_lightmap(Sampler2, UV2);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = UV0;
}
