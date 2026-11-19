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

// light: a soft glow (param 0), a starburst flare (param 1) or a halo ring (param 2)
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) return vec4(0.0);
    float g = exp(-r * r * 7.0) * 0.8 + exp(-r * 16.0) * 0.9;
    float a = atan(p.y, p.x);
    if (param > 0.5 && param < 1.5) {
        float rays = pow(abs(cos(a * 2.0)), 60.0) * exp(-r * 2.6) + pow(abs(cos(a * 2.0 + 0.785)), 90.0) * exp(-r * 4.5) * 0.6;
        float n = pnoise(a, t * 0.02, 30.0, 4.0);
        rays += pow(n, 5.0) * exp(-r * 3.5) * 0.8;
        g += rays;
    }
    if (param > 1.5) g = exp(-pow((r - 0.75) / 0.08, 2.0)) * 0.9 + exp(-r * r * 9.0) * 0.25;
    g *= smoothstep(1.0, 0.75, r);
    vec3 c = mix(col.rgb, vec3(1.0), clamp(exp(-r * 9.0) * 1.2, 0.0, 1.0));
    return vec4(c, clamp(g, 0.0, 1.0) * col.a);
}

void main() {
    vec4 c = fx(uv, col, param, GameTime * 24000.0);
    // fades into the fog like everything else far away
    c.a *= 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    if (c.a < 0.002) discard;
    c *= ColorModulator;
    fragColor = vec4(c.rgb * c.a, c.a * 0.75);
}
