#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

#ifdef TEXTURED
uniform sampler2D Sampler0;
in vec2 texCoord0;
#endif

in vec4 vertexColor;

out vec4 fragColor;

// Baked port of the pre-26.2 post pass shaders/program/hologram.fsh. That pass ran over a dedicated
// HOLOGRAM_OUTPUT buffer and Citadel added the result onto the screen with blend (SRC_ALPHA, ONE);
// this pipeline uses the same blend on the geometry itself, so applying the pass's per-pixel math
// here reproduces the composite without the buffer (minus the chain's radius-2 pre-blur).
// Frequency and WobbleAmount are the old chain constants; the old per-second Time uniform is
// Globals.GameTime, which runs 0..1 over 24000 ticks -- i.e. 1200 seconds.
const float SECONDS = 1200.0;
const float PI = 3.1415926535;
const vec2 FREQUENCY = vec2(64.0, 64.0);
const vec2 WOBBLE_AMOUNT = vec2(0.001, 0.001);

vec3 hue(float h) {
    float r = abs(h * 6.0 - 3.0) - 1.0;
    float g = 2.0 - abs(h * 6.0 - 2.0);
    float b = 2.0 - abs(h * 6.0 - 4.0);
    return clamp(vec3(r, g, b), 0.0, 1.0);
}

vec3 HSVtoRGB(vec3 hsv) {
    return ((hue(hsv.x) - 1.0) * hsv.y + 1.0) * hsv.z;
}

vec3 RGBtoHSV(vec3 rgb) {
    vec3 hsv = vec3(0.0);
    hsv.z = max(rgb.r, max(rgb.g, rgb.b));
    float minComponent = min(rgb.r, min(rgb.g, rgb.b));
    float c = hsv.z - minComponent;

    if (c != 0.0) {
        hsv.y = c / hsv.z;
        vec3 delta = (hsv.z - rgb) / c;
        delta.rgb -= delta.brg;
        delta.rg += vec2(2.0, 4.0);
        if (rgb.r >= hsv.z) {
            hsv.x = delta.b;
        } else if (rgb.g >= hsv.z) {
            hsv.x = delta.r;
        } else {
            hsv.x = delta.g;
        }
        hsv.x = fract(hsv.x / 6.0);
    }
    return hsv;
}

void main() {
    float time = GameTime * SECONDS;
    vec2 screenUV = gl_FragCoord.xy / ScreenSize;
#ifdef TEXTURED
    // The original warped the finished SCREEN image: texture(DiffuseSampler, texCoord + offset), where
    // texCoord was screen UV -- a per-pixel ripple (Frequency 64 => ~10 cycles down the screen, ~2px deep).
    // A bake owns only this geometry's texture, so convert that screen-space offset into texture-UV space
    // with the fragment derivatives: dFdx/dFdy(texCoord0) are the UV steps per screen pixel. That keeps the
    // original's phase and pixel amplitude on the hologram's interior. The silhouette edges do not ripple --
    // a per-geometry pass cannot displace an edge it does not own; only the old buffer warp could.
    vec2 offsetPixels = vec2(
        sin(screenUV.y * FREQUENCY.x + time * PI * 2.0) * WOBBLE_AMOUNT.x,
        cos(screenUV.x * FREQUENCY.y + time * PI * 2.0) * WOBBLE_AMOUNT.y) * ScreenSize;
    vec2 offset = dFdx(texCoord0) * offsetPixels.x + dFdy(texCoord0) * offsetPixels.y;
    vec4 color = texture(Sampler0, texCoord0 + offset) * vertexColor;
#else
    vec4 color = vertexColor;
#endif
    float lineScale = sin(screenUV.y * 512.0 + time * PI * 16.0);
    float lineColor = lineScale < -0.5 ? 0.75 : 1.0;
#ifdef TEXTURED
    // Cut out fully transparent texels so they cannot depth-write and punch holes in the figure's own
    // silhouette inside the private buffer.
    if (color.a < 0.1) {
        discard;
    }
#endif
    vec3 hsv = RGBtoHSV(color.rgb * lineColor);
    hsv.x = 0.55;
    // Alpha is left exactly as the geometry supplies it. This draws into AC's private hologram buffer, where
    // the depth write resolves the model against itself; the see-through-ness comes from that buffer then
    // being ADDED over the scene (ACHologramTarget.composite), exactly as the original's blit did -- not from
    // any alpha fudge here.
    fragColor = vec4(HSVtoRGB(hsv), color.a) * ColorModulator;
}
