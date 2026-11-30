#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

layout(std140) uniform Globals {
    ivec3 CameraBlockPos;
    vec3 CameraOffset;
    vec2 ScreenSize;
    float GlintAlpha;
    float GameTime;
    int MenuBlurRadius;
    int UseRgss;
};

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// Absolute Zero (GUI, the whole screen). vertexColor.r = how deep the winter is, .g = a whiteout (0..1).
// Frost grows in from the edges of your sight: feathery ice crystals, branching like frost on a window, glinting,
// with a cold blue haze behind them. The whiteout floods everything white.

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}
float noise(vec2 x) {
    vec2 i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) { v += a * noise(p); p = p * 2.13 + vec2(4.1, 7.7); a *= 0.5; }
    return v;
}
// sharp ridges: the feathery lines of window frost
float ridges(vec2 p) {
    float v = 0.0, a = 0.6;
    for (int i = 0; i < 4; i++) {
        float n = 1.0 - abs(noise(p) * 2.0 - 1.0);
        v += a * n * n * n;
        p = p * 2.31 + vec2(9.2, 3.4);
        a *= 0.55;
    }
    return v;
}

void main() {
    float k = clamp(vertexColor.r, 0.0, 1.0);
    float wo = clamp(vertexColor.g, 0.0, 1.0);
    float t = GameTime * 24000.0 / 20.0;
    float aspect = ScreenSize.x / max(ScreenSize.y, 1.0);
    vec2 uv = texCoord0;
    vec2 p = vec2(uv.x * aspect, uv.y);

    // distance in from the nearest edge (corners reach in furthest)
    vec2 e = min(uv, 1.0 - uv);
    float edge = min(e.x * aspect, e.y);
    float corner = length(max(vec2(0.0), vec2(0.22) - e)) * 1.6;
    float d = edge - corner * 0.35;
    // how far the frost has reached, ragged
    float reach = 0.02 + 0.26 * smoothstep(0.0, 1.0, k);
    float rag = fbm(p * 7.0) * 0.09 + fbm(p * 22.0) * 0.03;
    float m = smoothstep(reach + 0.03, reach - 0.05, d - rag + 0.04);

    // the crystals: branching feathers, densest at the edge
    float cr = ridges(p * 9.0 + vec2(0.0, t * 0.01)) + 0.5 * ridges(p * 24.0 + 3.0);
    float feather = smoothstep(0.55, 1.15, cr);
    float body = smoothstep(reach + 0.02, 0.0, d - rag);         // thicker ice right at the edge
    vec3 ice = mix(vec3(0.72, 0.86, 0.98), vec3(0.96, 0.99, 1.0), feather);
    float a = m * (0.18 + 0.55 * feather + 0.35 * body) * smoothstep(0.0, 0.2, k);

    // glints: tiny crystals catching the light, twinkling
    vec2 gc = floor(p * 90.0);
    float h = hash(gc);
    float tw = 0.5 + 0.5 * sin(t * (2.0 + h * 5.0) + h * 40.0);
    float glint = step(0.985, h) * pow(tw, 8.0) * m;
    vec3 col = ice + vec3(1.0) * glint;
    a = max(a, glint * 0.9);

    // a cold blue haze over everything, deeper as the winter deepens
    float haze = 0.06 + 0.12 * k;
    col = mix(vec3(0.75, 0.86, 1.0), col, clamp(a / max(a + haze * (1.0 - m), 0.0001), 0.0, 1.0));
    a = max(a, haze * k);

    // the whiteout
    col = mix(col, vec3(0.97, 0.99, 1.0), wo);
    a = mix(a, 0.95, wo);

    a = clamp(a, 0.0, 0.97);
    if (a < 0.004) discard;
    fragColor = vec4(col, a);
}
