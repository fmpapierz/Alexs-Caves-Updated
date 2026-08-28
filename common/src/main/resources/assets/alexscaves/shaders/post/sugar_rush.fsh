#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

// Ported from the pre-26.2 chain shaders/post/sugar_rush.json, which ran vanilla's color_convolve
// program at Saturation 1.65 with every other term left at its default (identity color matrix, zero
// offset, unit scale) -- so only color_convolve's saturation step survives here, with the same luma
// weights it used. 26.2 removed color_convolve along with the whole shaders/post program format.
const vec3 GRAY = vec3(0.3, 0.59, 0.11);
const float SATURATION = 1.65;

void main() {
    vec4 InTexel = texture(InSampler, texCoord);
    float Luma = dot(InTexel.rgb, GRAY);
    vec3 Chroma = InTexel.rgb - Luma;
    fragColor = vec4(Chroma * SATURATION + Luma, 1.0);
}
