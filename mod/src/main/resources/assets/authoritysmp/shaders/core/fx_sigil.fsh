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

// a turning circle of runes: rings, a band of glyphs, a star and spokes
// param: 0 turns one way, 1 the other, 2 a small seal with a cross through it; col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) return vec4(0.0);
    float a = atan(p.y, p.x);
    float dir = param > 0.5 && param < 1.5 ? -1.0 : 1.0;
    float rot = t * 0.025 * dir;
    float ring1 = exp(-pow((r - 0.93) / 0.014, 2.0));
    float ring2 = exp(-pow((r - 0.79) / 0.009, 2.0));
    float ring3 = exp(-pow((r - 0.42) / 0.011, 2.0));
    float seg = 6.2831853 / 32.0;
    float aa = a + rot;
    float cell = floor(aa / seg);
    float rn = h21(vec2(mod(cell, 32.0), 3.0));
    vec2 cuv = vec2(fract(aa / seg), (r - 0.81) / 0.10);
    float band = step(0.0, cuv.y) * step(cuv.y, 1.0);
    float g = step(abs(cuv.x - 0.5), 0.07);
    g += step(abs(cuv.y - 0.5), 0.07) * step(0.55, rn);
    g += step(abs(cuv.y - cuv.x), 0.08) * step(0.75, rn);
    g += step(abs(cuv.y - 0.2), 0.06) * step(abs(cuv.x - 0.5), 0.3) * step(rn, 0.3);
    float glyph = clamp(g, 0.0, 1.0) * band * step(0.15, rn);
    float star = 0.0;
    for (int k = 0; k < 6; k++) {
        float an = float(k) * 1.0471976 - rot * 2.0;
        float dl = abs(dot(p, vec2(cos(an), sin(an))) - 0.39);
        star += exp(-dl * dl / 0.00005) * step(r, 0.79);
    }
    float spokes = pow(abs(cos((a - rot * 1.5) * 4.0)), 260.0) * step(0.42, r) * step(r, 0.79);
    float v = ring1 + ring2 * 0.8 + ring3 * 0.7 + glyph * 0.9 + star * 0.55 + spokes * 0.5;
    if (param > 1.5) {
        // the seal: two rings and a cross
        float c1 = exp(-pow((r - 0.85) / 0.05, 2.0)), c2 = exp(-pow((r - 0.55) / 0.035, 2.0));
        vec2 q = vec2(cos(-rot * 3.0) * p.x - sin(-rot * 3.0) * p.y, sin(-rot * 3.0) * p.x + cos(-rot * 3.0) * p.y);
        float cr = (exp(-pow((q.x - q.y) / 0.06, 2.0)) + exp(-pow((q.x + q.y) / 0.06, 2.0))) * step(r, 0.62);
        v = c1 + c2 * 0.8 + cr;
    }
    float fill = smoothstep(0.95, 0.0, r) * 0.1;
    float pulse = 0.8 + 0.2 * sin(t * 0.15);
    vec3 c = col.rgb * (v + fill) * pulse + hotOf(col.rgb, 0.65) * pow(clamp(v, 0.0, 1.0), 3.0) * 0.5;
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
