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

// a sphere of swirling blood: dark body, glowing veins, a burning rim and a flickering corona
// param = seed; col.a = how lit it is
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) return vec4(0.0);
    float R = 0.6;
    float body = smoothstep(R + 0.02, R - 0.02, r);
    float rr = clamp(r / R, 0.0, 1.0);
    float z = sqrt(max(0.0, 1.0 - rr * rr));
    float ang = atan(p.y, p.x);
    vec2 sp = p / R;
    // the surface turns: noise sampled on the sphere, drifting sideways like it's spinning
    vec2 q = vec2(sp.x / (z + 0.35) + t * 0.035 + param, sp.y / (z + 0.35) - t * 0.012);
    float n = fbm(q * 1.6 + fbm(q * 2.4 - t * 0.02) * 1.2);
    float fres = pow(1.0 - z, 2.2);
    vec3 dark = col.rgb * 0.08, mid = col.rgb * 0.55, hot = hotOf(col.rgb, 0.75);
    vec3 c = mix(dark, mid, smoothstep(0.3, 0.72, n));
    c += hot * smoothstep(0.6, 0.78, n) * 0.9 * col.a;
    c += hotOf(col.rgb, 0.3) * fres * 1.4;
    c += vec3(1.0, 0.85, 0.8) * pow(z, 8.0) * 0.6 * col.a;
    // the corona: tongues of light flickering off the edge
    float fl = pnoise(ang, r - t * 0.04, 9.0, param);
    float corona = smoothstep(1.0, R, r) * (1.0 - body);
    corona *= corona * (0.4 + 1.2 * fl);
    vec3 cc = hotOf(col.rgb, 0.2) * (0.7 + fl);
    vec3 rgb = mix(cc, c, body);
    float a = max(body, clamp(corona, 0.0, 1.0) * 0.85);
    return vec4(rgb, a * clamp(col.a * 1.5, 0.0, 1.0));
}

void main() {
    vec4 c = fx(uv, col, param, GameTime * 24000.0);
    // fades into the fog like everything else far away
    c.a *= 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    if (c.a < 0.002) discard;
    c *= ColorModulator;
    fragColor = c;
}
