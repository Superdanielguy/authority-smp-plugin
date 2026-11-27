#version 330

// A rift, drawn on a camera-facing quad. texCoord0 runs 0..1 across the quad.
// vertexColor.rgb = the rift's tint; vertexColor.a (one byte) = style * 64 + openness * 63
// (style 0: the Spirit World's white light, 1: the gold way home, 2: the Astral Realm's starry violet).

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
// The Eye of Decay: a huge eye hanging in the air, always staring at whoever looks at it (it's drawn facing the
// camera, so its pupil is always on you). texCoord0 runs 0..1 across the quad; vertexColor.rgb = tint,
// vertexColor.a = how open it is (0 shut .. 1 wide).

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.5);
    return fract(p.x * p.y);
}
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) {
    float s = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) { s += a * noise(p); p = p * 2.03 + vec2(17.1, 9.2); a *= 0.5; }
    return s;
}

void main() {
    vec2 p = (texCoord0 - 0.5) * 2.0;
    float T = GameTime * 24000.0;
    vec3 tint = vertexColor.rgb;
    float open = vertexColor.a;
    float r = length(p), ang = atan(p.y, p.x);

    // the lids: an almond opening that blinks shut
    float lidH = 0.62 * open;
    float lid = abs(p.y) - lidH * (1.0 - pow(abs(p.x) / 0.92, 2.0));
    float inside = smoothstep(0.03, -0.03, lid) * step(abs(p.x), 0.92);

    // the eyeball: bruised, veined flesh
    float veins = pow(1.0 - abs(fbm(vec2(ang * 3.0, r * 6.0 - T * 0.01)) * 2.0 - 1.0), 8.0);
    vec3 flesh = mix(vec3(0.10, 0.03, 0.12), vec3(0.32, 0.12, 0.30), smoothstep(0.9, 0.2, r));
    flesh += vec3(0.9, 0.15, 0.4) * veins * smoothstep(0.2, 0.8, r) * 0.6;

    // the iris: violet with radial streaks, slowly turning; the pupil a slit that breathes
    float irisR = 0.42;
    float streak = fbm(vec2(ang * 8.0 + T * 0.004, r * 10.0));
    vec3 iris = mix(tint * 0.5, mix(tint, vec3(1.0, 0.6, 1.0), 0.4), streak);
    iris *= 0.7 + 0.6 * smoothstep(irisR, 0.1, r);
    float ring = exp(-pow((r - irisR) / 0.025, 2.0));
    float pw = 0.05 + 0.04 * sin(T * 0.08);
    float pupil = smoothstep(0.02, -0.02, abs(p.x) / pw + pow(abs(p.y) / 0.3, 2.0) - 1.0);
    vec3 col = mix(flesh, iris, smoothstep(irisR + 0.01, irisR - 0.01, r));
    col += vec3(1.0, 0.7, 1.0) * ring * 0.8;
    col = mix(col, vec3(0.0), pupil);
    // a wet glint
    col += vec3(1.0) * pow(max(0.0, 1.0 - length(p - vec2(-0.16, 0.14)) / 0.07), 3.0) * 0.9;
    // the lid edge burns
    float edge = exp(-pow(lid / 0.035, 2.0)) * step(abs(p.x), 0.95);

    // shadow tendrils writhing off it
    float tend = pow(fbm(vec2(ang * 5.0, r * 3.0 - T * 0.02)), 2.5) * smoothstep(1.0, 0.55, r) * (1.0 - inside);
    float halo = exp(-r * 3.0) * 0.7 * (1.0 - inside);

    vec3 outCol = col * inside + tint * 1.3 * edge + vec3(0.25, 0.05, 0.35) * tend * 2.0 + tint * halo;
    float alpha = clamp(inside + edge + tend * 1.6 + halo, 0.0, 1.0) * smoothstep(1.0, 0.9, r);
    if (alpha < 0.004) discard;
    fragColor = vec4(outCol, alpha);
}
