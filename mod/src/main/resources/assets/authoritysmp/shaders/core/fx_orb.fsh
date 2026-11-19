#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec2 uv;
in vec4 col;
in float param;
in vec3 viewPos;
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

// 3D noise (for the orbs, which are real spheres)
float h31(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}
vec3 h33(vec3 p) {
    p = vec3(dot(p, vec3(127.1, 311.7, 74.7)), dot(p, vec3(269.5, 183.3, 246.1)), dot(p, vec3(113.5, 271.9, 124.6)));
    return fract(sin(p) * 43758.5453);
}
float vnoise3(vec3 x) {
    vec3 i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1, 0, 0)), f.x), mix(h31(i + vec3(0, 1, 0)), h31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(h31(i + vec3(0, 0, 1)), h31(i + vec3(1, 0, 1)), f.x), mix(h31(i + vec3(0, 1, 1)), h31(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}
float fbm3(vec3 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) { v += a * vnoise3(p); p = p * 2.03 + vec3(7.7); a *= 0.5; }
    return v;
}
// distance to the nearest and second nearest cell point: their difference is ~0 along the cracks between cells
vec2 worley(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    float d1 = 1e9, d2 = 1e9;
    for (int x = -1; x <= 1; x++)
    for (int y = -1; y <= 1; y++)
    for (int z = -1; z <= 1; z++) {
        vec3 g = vec3(float(x), float(y), float(z));
        vec3 r = g + h33(i + g) - f;
        float d = dot(r, r);
        if (d < d1) { d2 = d1; d1 = d; } else if (d < d2) { d2 = d; }
    }
    return vec2(sqrt(d1), sqrt(d2));
}

// a real sphere of liquid blood (drawn as a sphere mesh: uv = longitude, latitude): a dark body cracked with
// glowing veins that slowly turn, lit up at the edge like VowMOD's orbs. param = seed; col.a = how lit it is
vec4 fx(vec2 uv, vec4 col, float param, float t) {
    float lon = uv.x * 6.2831853, lat = (uv.y - 0.5) * 3.14159265;
    vec3 n = vec3(cos(lat) * cos(lon), sin(lat), cos(lat) * sin(lon));
    float facing = clamp(dot(n, normalize(-viewPos)), 0.0, 1.0);
    float rim = 1.0 - facing;
    float a = t * 0.05;
    vec3 q = vec3(n.x * cos(a) - n.z * sin(a), n.y, n.x * sin(a) + n.z * cos(a)) + vec3(param * 0.37);
    vec2 w = worley(q * 3.2 + vec3(0.0, t * 0.02, 0.0));
    float crack = 1.0 - smoothstep(0.0, 0.08, w.y - w.x);
    vec2 w2 = worley(q * 6.5 + vec3(t * 0.015, 0.0, 2.0));
    float crack2 = (1.0 - smoothstep(0.0, 0.06, w2.y - w2.x)) * 0.5;
    float cracks = clamp(crack + crack2, 0.0, 1.0);
    float ch = fbm3(q * 2.2 + vec3(0.0, t * 0.03, 0.0));
    vec3 core = col.rgb * 0.05, body = col.rgb * 0.28, seam = hotOf(col.rgb, 0.35);
    vec3 c = mix(core, body, smoothstep(0.3, 0.85, ch));
    float pulse = 0.6 + 0.4 * sin(t * 0.25 + ch * 6.28);
    c += seam * cracks * (0.5 + 0.6 * pulse) * (0.6 + 0.4 * col.a);
    c += hotOf(col.rgb, 0.8) * pow(cracks, 3.0) * 0.5 * col.a;
    c += hotOf(col.rgb, 0.25) * pow(rim, 2.2) * 1.3;
    return vec4(c, 1.0);
}

void main() {
    vec4 c = fx(uv, col, param, GameTime * 24000.0);
    // fades into the fog like everything else far away
    c.a *= 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    if (c.a < 0.002) discard;
    c *= ColorModulator;
    fragColor = c;
}
