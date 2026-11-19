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

// a blade of light: uv.x runs along the cut, uv.y across it (1 = the leading edge)
// param = how far it has burned away (thousandths); col.a = strength
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float prog = param * 0.001;
    float x = uv.x, y = uv.y;
    float w = pow(max(sin(3.14159 * x), 0.0), 0.7);
    float yy = (y - 0.5) / max(0.5 * w, 1e-3);
    float shape = smoothstep(1.0, 0.55, abs(yy)) * step(0.001, w);
    float edge = exp(-pow((y - 0.5 - 0.4 * w) / (0.05 * w + 0.008), 2.0)) * step(0.001, w);
    float n = fbm(vec2(x * 7.0 - t * 0.25, y * 2.5));
    float streak = pow(vnoise(vec2(x * 30.0, y * 3.0 - t * 0.5)), 4.0);
    float burn = smoothstep(prog - 0.15, prog + 0.15, n * 0.85 + 0.15 + (1.0 - y) * 0.1);
    float lead = mix(0.12, 1.0, smoothstep(-1.0, 1.0, yy));
    vec3 c = col.rgb * shape * lead * (0.3 + 0.7 * n + streak * 0.7) + hotOf(col.rgb, 0.9) * edge * 1.6
           + hotOf(col.rgb, 0.5) * shape * pow(1.0 - abs(yy), 6.0) * 0.6;
    return addOut(c, col.a * burn);
}

void main() {
    vec4 c = fx(uv, col, param, GameTime * 24000.0);
    // fades into the fog like everything else far away
    c.a *= 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    if (c.a < 0.002) discard;
    c *= ColorModulator;
    fragColor = vec4(c.rgb * c.a, c.a * 0.75);
}
