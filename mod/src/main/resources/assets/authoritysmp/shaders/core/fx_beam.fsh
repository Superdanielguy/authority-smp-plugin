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

// an energy beam: uv.x runs along it, uv.y across; a white-hot core, flowing blood light, twisting strands
// param = its length in tenths of a block (so the flow keeps its scale); col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float len = max(param * 0.1, 0.3);
    float y = uv.y * 2.0 - 1.0, ay = abs(y);
    float x = uv.x * len;
    float flow = fbm(vec2(x * 1.4 - t * 0.55, y * 1.8));
    float flow2 = fbm(vec2(x * 3.2 - t * 1.1, y * 3.5 + 3.0));
    float core = exp(-ay * ay * 55.0);
    float body = exp(-ay * ay * 5.0) * (0.45 + 0.7 * flow);
    float edge = smoothstep(0.95, 0.35, ay + (flow2 - 0.5) * 0.4) * 0.45;
    float s1 = exp(-pow(y - 0.5 * sin(x * 2.6 - t * 0.8), 2.0) * 90.0);
    float s2 = exp(-pow(y - 0.5 * sin(x * 2.6 - t * 0.8 + 3.14159), 2.0) * 90.0);
    float crack = pow(vnoise(vec2(x * 9.0 - t * 2.0, y * 6.0)), 10.0) * 3.0 * smoothstep(0.9, 0.2, ay);
    vec3 c = col.rgb * body + col.rgb * 0.8 * edge + hotOf(col.rgb, 0.85) * core * 1.5
           + hotOf(col.rgb, 0.45) * (s1 + s2) * 0.7 + hotOf(col.rgb, 0.7) * crack;
    float ends = smoothstep(0.0, min(0.6 / len, 0.3), uv.x) * smoothstep(1.0, 1.0 - min(0.4 / len, 0.2), uv.x);
    return addOut(c, col.a * ends);
}

void main() {
    vec4 c = fx(uv, col, param, GameTime * 24000.0);
    // fades into the fog like everything else far away
    c.a *= 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    if (c.a < 0.002) discard;
    c *= ColorModulator;
    fragColor = vec4(c.rgb * c.a, c.a * 0.75);
}
