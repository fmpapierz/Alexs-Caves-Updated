#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

// The radiation glow: throw the model's own colours away and re-emit its silhouette as one pulsing colour, which
// the IRRADIATED post chain then blurs into an aura. The texture is sampled only to get the alpha that gives the
// silhouette its shape.
//
// Port of the pre-26.2 rendertype_irradiated.fsh and rendertype_blue_irradiated.fsh, which were the same file
// twice over with two constants changed; BLUE_IRRADIATED selects between them. GameTime moved into the Globals
// UBO but keeps its value ((gameTime % 24000 + partialTick) / 24000), so the 2000.0 multiplier is unchanged.
void main() {
    float animation = GameTime * 2000.0;
    float pulse = sin(animation) + 1.0;

    vec4 defaultColor = texture(Sampler0, texCoord0) * vertexColor;
    if (defaultColor.a < 0.1) {
        discard;
    }

#ifdef BLUE_IRRADIATED
    vec4 color = vec4(0.0, pulse * 0.15 + 0.85, pulse * 0.15 + 0.85, defaultColor.a);
#else
    vec4 color = vec4(0.15, pulse * 0.15 + 0.65, 0.0, defaultColor.a);
#endif

    fragColor = color * ColorModulator;
}
