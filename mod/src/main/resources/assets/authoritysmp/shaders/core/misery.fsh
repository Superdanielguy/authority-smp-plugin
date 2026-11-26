#version 330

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

// Mirror of Misery's orb (the original look): a sphere of swirling blood with a dark body, glowing veins, a burning
// rim and a flickering corona. vertexColor.rgb = tint, .a = seed.
void main() {
    vec2 p = texCoord0 * 2.0 - 1.0;
    float t = GameTime * 24000.0;
    vec3 col = vertexColor.rgb;
    float param = vertexColor.a * 255.0;
    float r = length(p);
    if (r > 1.0) discard;
    float R = 0.6;
    float body = smoothstep(R + 0.02, R - 0.02, r);
    float rr = clamp(r / R, 0.0, 1.0);
    float z = sqrt(max(0.0, 1.0 - rr * rr));
    float ang = atan(p.y, p.x);
    vec2 sp = p / R;
    vec2 q = vec2(sp.x / (z + 0.35) + t * 0.035 + param, sp.y / (z + 0.35) - t * 0.012);
    float n = fbm(q * 1.6 + fbm(q * 2.4 - t * 0.02) * 1.2);
    float fres = pow(1.0 - z, 2.2);
    vec3 dark = col * 0.08, mid = col * 0.55, hot = hotOf(col, 0.75);
    vec3 c = mix(dark, mid, smoothstep(0.3, 0.72, n));
    c += hot * smoothstep(0.6, 0.78, n) * 0.9;
    c += hotOf(col, 0.3) * fres * 1.4;
    c += vec3(1.0, 0.85, 0.8) * pow(z, 8.0) * 0.6;
    float fl = pnoise(ang, r - t * 0.04, 9.0, param);
    float corona = smoothstep(1.0, R, r) * (1.0 - body);
    corona *= corona * (0.4 + 1.2 * fl);
    vec3 cc = hotOf(col, 0.2) * (0.7 + fl);
    vec3 rgb = mix(cc, c, body);
    float a = max(body, clamp(corona, 0.0, 1.0) * 0.85);
    if (a < 0.004) discard;
    fragColor = vec4(rgb, a);
}
