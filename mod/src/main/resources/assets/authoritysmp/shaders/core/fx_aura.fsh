#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec2 uv;
in vec4 col;
in float param;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

// shared helpers for the effect shaders (pasted into each one by build_shaders.py)
float h21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = h21(i), b = h21(i + vec2(1.0, 0.0)), c = h21(i + vec2(0.0, 1.0)), d = h21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}
float fbm(vec2 p) {
    float s = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) {
        s += a * vnoise(p);
        p = p * 2.03 + vec2(17.1, 9.2);
        a *= 0.5;
    }
    return s;
}
// noise that wraps round a circle (k cells around), so polar effects have no seam
float pnoise(float ang, float r, float k, float t) {
    vec2 q = vec2(cos(ang), sin(ang)) * k * 0.16;
    return fbm(q + vec2(r * 2.0 + t, r * 1.3 - t * 0.7));
}
vec3 hotOf(vec3 c, float f) { return mix(c, vec3(1.0), f); }
// additive output: colour in, alpha = its brightness (blend adds rgb * alpha)
vec4 addOut(vec3 c, float a) {
    float m = max(max(c.r, c.g), max(c.b, 1e-4));
    float k = clamp(m, 0.0, 1.0);
    return vec4(c / m, k * a);
}

// a wall of rising light (the side of a cylinder): uv.x around, uv.y up; param = seed; col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float n = fbm(vec2(uv.x * 7.0 + param, uv.y * 1.6 - t * 0.07));
    float n2 = fbm(vec2(uv.x * 15.0 + 5.0 + param, uv.y * 3.5 - t * 0.14));
    float fl = smoothstep(0.32, 0.78, n * 0.75 + n2 * 0.5 - uv.y * 0.55);
    float base = smoothstep(0.0, 0.08, uv.y) * (0.6 + 0.4 * smoothstep(0.25, 0.0, uv.y));
    float top = pow(1.0 - uv.y, 1.3);
    float rim = exp(-uv.y * 18.0) * 0.8;
    vec3 c = col.rgb * (fl * top + rim) * base + hotOf(col.rgb, 0.6) * pow(fl, 4.0) * top * 0.9;
    return addOut(c, col.a);
}

void main() {
    vec4 c = fx(uv, col, param, GameTime * 24000.0);
    // fades into the fog like everything else far away
    c.a *= 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    if (c.a < 0.002) discard;
    c *= ColorModulator;
    fragColor = vec4(c.rgb * c.a, c.a * 0.75);
}
