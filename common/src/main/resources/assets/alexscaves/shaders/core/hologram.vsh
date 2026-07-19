#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
#ifdef TEXTURED
in vec2 UV0;
#endif

out vec4 vertexColor;
#ifdef TEXTURED
out vec2 texCoord0;
#endif

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
#ifdef TEXTURED
    texCoord0 = UV0;
#endif
}
