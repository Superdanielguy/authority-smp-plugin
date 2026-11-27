#version 330

// The Unblinking: a huge eye hanging in the air. texCoord0 runs 0..1 across a camera-facing quad.
// vertexColor.rg = where it looks (0.5 = straight at you; across the quad's right and up), vertexColor.b = fury
// (it swells when someone meets its gaze), vertexColor.a = how open it is (0 shut .. 1 wide).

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

const float TAU = 6.2831853;
const vec3 VIOLET = vec3(0.69, 0.31, 0.88);
const vec3 HOT = vec3(1.0, 0.42, 0.95);
const vec3 DEEP = vec3(0.13, 0.02, 0.20);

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
    vec2 p = vec2(texCoord0.x - 0.5, 0.5 - texCoord0.y) * 2.0;   // -1..1, y up
    float T = GameTime * 24000.0;                                // ticks
    vec2 look = (vertexColor.rg - 0.5) * 2.0;
    float fury = vertexColor.b;
    float open = vertexColor.a;
    float r = length(p), ang = atan(p.y, p.x);

    // ------------------------------------------------ the eye (in its own space: the almond spans -1..1 across)
    vec2 e = p / 0.6;
    float lidH = 0.6 * open;
    float curve = max(0.0, 1.0 - pow(abs(e.x), 2.2));
    float lid = abs(e.y) - lidH * curve;
    lid += (noise(vec2(e.x * 7.0, T * 0.04 + sign(e.y) * 9.0)) - 0.5) * 0.05 * open;   // the lids twitch
    float inside = smoothstep(0.025, -0.025, lid) * step(abs(e.x), 1.0);

    // the eyeball: a wet sphere, bruised and veined
    float br = length(e);
    float z = sqrt(max(0.0, 1.0 - min(br * br, 1.0)));
    vec3 n = normalize(vec3(e, z + 0.001));
    vec3 L = normalize(vec3(-0.45, 0.55, 0.7));
    float diff = max(dot(n, L), 0.0);
    float vein = pow(1.0 - abs(fbm(vec2(atan(e.y, e.x) * 4.0, br * 5.0) + vec2(0.0, T * 0.002)) * 2.0 - 1.0), 9.0);
    vec3 sclera = mix(vec3(0.16, 0.07, 0.15), vec3(0.52, 0.40, 0.48), z);
    sclera = mix(sclera, vec3(0.8, 0.08, 0.35), vein * smoothstep(0.2, 0.85, br) * (0.7 + 0.3 * fury));
    sclera *= 0.3 + 0.8 * diff;

    // the iris, turned to where it looks
    vec2 q = e - look * 0.34;
    float ir = length(q), ia = atan(q.y, q.x);
    float IR = 0.47;
    float fib = fbm(vec2(ia * 13.0, ir * 3.0 - T * 0.002));
    float fib2 = noise(vec2(ia * 46.0, ir * 9.0));
    vec3 iris = mix(DEEP, VIOLET, smoothstep(IR, 0.1, ir));
    iris = mix(iris, HOT, smoothstep(0.26, 0.07, ir) * 0.75);
    iris *= 0.5 + 0.95 * fib + 0.3 * fib2;
    // a jagged burning ring round the pupil
    float collR = 0.2 + 0.025 * sin(ia * 9.0 + T * 0.06) + 0.015 * sin(ia * 23.0 - T * 0.04);
    iris += HOT * exp(-pow((ir - collR) / 0.018, 2.0)) * (1.1 + fury);
    // the dark limbal ring at the edge of the iris
    iris *= mix(0.12, 1.0, smoothstep(IR + 0.005, IR - 0.08, ir));
    float irisMask = smoothstep(IR + 0.012, IR - 0.012, ir);

    // the pupil: a slit that breathes, and opens wide in fury
    float pw = 0.045 + 0.025 * sin(T * 0.07) + fury * 0.07;
    float slit = abs(q.x) / pw + pow(abs(q.y) / 0.34, 2.0) - 1.0;
    float pupil = smoothstep(0.1, -0.1, slit);
    // looking into it: a void with faint light turning far down
    float sw = fbm(vec2(ia * 2.0 + T * 0.03 + ir * 12.0, ir * 6.0 - T * 0.01));
    vec3 voidc = vec3(0.4, 0.06, 0.55) * pow(sw, 3.0) * (1.4 + fury);

    vec3 ball = mix(sclera, iris, irisMask);
    ball = mix(ball, voidc, pupil);
    ball += HOT * exp(-pow(slit / 0.18, 2.0)) * 0.55 * irisMask;
    // wet highlights
    ball += vec3(1.0, 0.92, 1.0) * pow(max(dot(reflect(-L, n), vec3(0.0, 0.0, 1.0)), 0.0), 36.0) * 0.8;
    ball += vec3(1.0) * smoothstep(0.07, 0.0, length(e - vec2(-0.3, 0.24))) * 0.75;
    ball += vec3(1.0) * smoothstep(0.035, 0.0, length(e - vec2(-0.18, 0.3))) * 0.5;
    // the lids' shadow on the ball
    ball *= 0.25 + 0.75 * smoothstep(0.0, 0.22, -lid);

    // the lids: thick dark flesh, with a rim that burns
    float lidBand = smoothstep(-0.01, 0.02, lid) * smoothstep(0.24, 0.06, lid) * smoothstep(1.12, 0.95, abs(e.x));
    vec3 lidCol = mix(vec3(0.04, 0.01, 0.06), vec3(0.2, 0.05, 0.24), noise(e * 14.0)) * (0.6 + 0.4 * smoothstep(0.24, 0.0, lid));
    float rim = exp(-pow(lid / 0.028, 2.0)) * smoothstep(1.05, 0.9, abs(e.x));
    float flick = 0.8 + 0.2 * sin(T * 0.55 + e.x * 18.0);
    // the corners: sharp, dripping points
    float corner = exp(-pow((abs(e.x) - 1.0) / 0.08, 2.0)) * exp(-pow(e.y / 0.06, 2.0));

    // ------------------------------------------------ round it: a corona, veins of shadow, two turning sigil rings
    float outside = 1.0 - inside;
    float cor = fbm(vec2(ang * 3.0 + T * 0.004, r * 4.0 - T * 0.018));
    float corona = pow(cor, 2.2) * smoothstep(1.0, 0.5, r) * smoothstep(0.25, 0.6, r) * 1.6;
    float tend = pow(1.0 - abs(noise(vec2(ang * 8.0, r * 2.5 - T * 0.03)) * 2.0 - 1.0), 14.0)
            * smoothstep(0.96, 0.6, r) * smoothstep(0.4, 0.62, r);
    float halo = exp(-max(r - 0.42, 0.0) * 5.5) * 0.55;

    // ring one: a thin line with ticks, turning one way
    float a1 = fract((ang + T * 0.008) / TAU);
    float ring1 = exp(-pow((r - 0.8) / 0.005, 2.0))
            + step(0.8, fract(a1 * 48.0)) * exp(-pow((r - 0.83) / 0.014, 2.0)) * 0.8;
    // ring two: marks like writing, turning the other way
    float s2 = fract((ang - T * 0.012) / TAU) * 40.0;
    float cell = floor(s2), fr = fract(s2);
    float h = hash(vec2(cell, 3.7));
    float glyph = step(0.12, fr) * step(fr, 0.88) * step(0.3, h) * step(abs(r - 0.9), 0.008 + 0.022 * h);
    float ring2 = exp(-pow((r - 0.865) / 0.004, 2.0)) + glyph + exp(-pow((r - 0.94) / 0.004, 2.0));
    float rings = (ring1 + ring2) * smoothstep(0.0, 0.6, open) * (0.75 + 0.25 * sin(T * 0.1));

    vec3 col = vec3(0.0);
    float a = 0.0;
    col += VIOLET * halo * (1.0 + fury); a += halo * 0.8;
    col += mix(DEEP, VIOLET, cor) * corona * outside; a += corona * outside * 0.9;
    col += HOT * tend * outside * 0.9; a += tend * outside;
    col += HOT * rings * 1.4 * outside; a += rings * outside;
    col = mix(col, lidCol, lidBand); a = max(a, lidBand);
    col += HOT * (rim * 1.7 * flick + corner * 1.2); a += rim + corner;
    col = mix(col, ball, inside); a = mix(a, 1.0, inside);
    a *= smoothstep(1.0, 0.95, r);
    a = clamp(a, 0.0, 1.0);
    if (a < 0.004) discard;
    fragColor = vec4(col, a);
}
