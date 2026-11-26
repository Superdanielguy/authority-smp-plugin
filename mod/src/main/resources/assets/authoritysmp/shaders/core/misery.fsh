#version 330

// Mirror of Misery's orb: a sphere of liquid blood drawn on a camera-facing quad (an impostor: the quad works out
// the sphere's surface for each pixel). A dark body cracked with glowing veins that slowly turn, hot at the rim,
// with a soft red glow round it. texCoord0 runs 0..1 across the quad; vertexColor.rgb = tint, .a = seed.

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
vec3 hotOf(vec3 c, float f) { return mix(c, vec3(1.0), f); }

void main() {
    vec2 p = (texCoord0 - 0.5) * 2.0;          // -1..1 across the quad
    float t = GameTime * 24000.0;               // ticks
    vec3 tint = vertexColor.rgb;
    float seed = vertexColor.a * 255.0;
    const float R = 0.56;                        // the sphere's radius on the quad (the rest is glow)
    float d = length(p);
    vec3 col = vec3(0.0);
    float alpha = 0.0;
    if (d < R) {
        vec2 s = p / R;
        vec3 n = vec3(s, sqrt(max(0.0, 1.0 - dot(s, s))));
        float rim = 1.0 - n.z;
        float a = t * 0.05;
        vec3 q = vec3(n.x * cos(a) - n.z * sin(a), n.y, n.x * sin(a) + n.z * cos(a)) + vec3(seed * 0.37);
        vec2 w = worley(q * 3.2 + vec3(0.0, t * 0.02, 0.0));
        float crack = 1.0 - smoothstep(0.0, 0.08, w.y - w.x);
        vec2 w2 = worley(q * 6.5 + vec3(t * 0.015, 0.0, 2.0));
        float crack2 = (1.0 - smoothstep(0.0, 0.06, w2.y - w2.x)) * 0.5;
        float cracks = clamp(crack + crack2, 0.0, 1.0);
        float ch = fbm3(q * 2.2 + vec3(0.0, t * 0.03, 0.0));
        vec3 core = tint * 0.05, body = tint * 0.28, seam = hotOf(tint, 0.35);
        col = mix(core, body, smoothstep(0.3, 0.85, ch));
        float pulse = 0.6 + 0.4 * sin(t * 0.25 + ch * 6.28);
        col += seam * cracks * (0.5 + 0.6 * pulse);
        col += hotOf(tint, 0.8) * pow(cracks, 3.0) * 0.5;
        col += hotOf(tint, 0.25) * pow(rim, 2.2) * 1.3;
        // a soft highlight up and to the left, like light on a wet surface
        col += vec3(1.0, 0.85, 0.85) * pow(max(0.0, dot(n, normalize(vec3(-0.4, 0.55, 0.75)))), 24.0) * 0.6;
        alpha = smoothstep(R, R - 0.03, d);
    }
    // the glow round it, throbbing slowly
    float g = smoothstep(1.0, R, d) * (0.55 + 0.15 * sin(t * 0.18 + seed));
    float halo = pow(g, 2.2) * 0.75;
    col = col * alpha + hotOf(tint, 0.3) * halo * (1.0 - alpha);
    alpha = max(alpha, halo);
    if (alpha < 0.004) discard;
    fragColor = vec4(col / max(alpha, 1e-3), alpha);
}
