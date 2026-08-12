#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

// The shared vertex stage for AC's four "re-tint the whole model to one colour" effects: irradiated, blue
// irradiated, purple witch and sepia. Each of those had its own copy of this file pre-26.2 and all four were
// identical apart from sepia, which additionally carried a fog distance.
//
// Unlit and unshaded by design -- vertexColor is the raw Color attribute, with no minecraft_mix_light and no
// lightmap sample -- because every one of these fragment stages throws the sampled colour away and keeps only
// its alpha or its luminance. UV1/UV2/Normal are declared so the ENTITY vertex format binds completely; they
// are deliberately unread, exactly as the pre-26.2 originals noted.
//
// Both fog distances are emitted even though only sepia reads them: a vertex stage may output more than the
// fragment stage consumes, and this keeps one file instead of four.
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = Color;
    texCoord0 = UV0;
}
