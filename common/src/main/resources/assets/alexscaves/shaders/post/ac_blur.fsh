#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

// One axis of the separable blur AC runs over its own post targets (see ACPostTarget).
//
// This is vanilla's post/box_blur.fsh with its two uniform blocks removed. Vanilla takes the axis and the radius
// from a BlurConfig UBO and the texture size from a SamplerInfo UBO, both of which only its own PostChain fills
// in -- there is no BindGroupLayout for either, so a mod driving a blur by hand cannot supply them. Here the
// axis and radius are compile-time defines (one pipeline per axis per effect, which is four cheap pipeline
// descriptions) and the texel size comes from textureSize().
//
// The half-step trick is vanilla's and depends on the sampler being GL_LINEAR: stepping by 2 and sampling
// BETWEEN pixels reads two texels per fetch, so a radius-32 blur costs 33 samples rather than 65. ACPostTarget
// binds a linear sampler for exactly this reason. The final half-weighted sample picks up the last pixel, since
// the pixel count over the radius is always odd.
void main() {
    vec2 oneTexel = 1.0 / vec2(textureSize(InSampler, 0));
#ifdef BLUR_VERTICAL
    vec2 sampleStep = vec2(0.0, oneTexel.y);
#else
    vec2 sampleStep = vec2(oneTexel.x, 0.0);
#endif

    vec4 blurred = vec4(0.0);
    for (float a = -BLUR_RADIUS + 0.5; a <= BLUR_RADIUS; a += 2.0) {
        blurred += texture(InSampler, texCoord + sampleStep * a);
    }
    blurred += texture(InSampler, texCoord + sampleStep * BLUR_RADIUS) / 2.0;

    fragColor = blurred / (BLUR_RADIUS + 0.5);
}
