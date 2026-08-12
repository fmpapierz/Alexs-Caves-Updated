#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

// Licowitch possession and her sugar-staff hexes: the model becomes a flat pulsing magenta silhouette, which the
// PURPLE_WITCH post chain outlines and blurs into a halo.
//
// Straight port of the pre-26.2 rendertype_purple_witch.fsh, including its two quirks, which are load-bearing:
//   * the cutout tests the RAW texture alpha, before vertexColor is folded in, so a possession fading in through
//     vertexColor.a fades rather than popping once it clears 0.1;
//   * the output alpha is ColorModulator.a alone -- NOT the texture's, and not vertexColor's. LicowitchRenderer
//     drives the possession's strength entirely through the colour it passes, so alpha has to come from there.
//     vertexColor still tints the RGB.
void main() {
    vec4 color = texture(Sampler0, texCoord0);
    if (color.a < 0.1) {
        discard;
    }

    float animation = GameTime * 5000.0;
    float pulse = (sin(animation) + 1.0) * 0.5;
    vec3 purpleWitchColor = vec3(pulse * 0.15 + 0.85, 0.0, pulse * 0.15 + 0.85);

    fragColor = vec4(purpleWitchColor * ColorModulator.rgb * vertexColor.rgb, ColorModulator.a);
}
