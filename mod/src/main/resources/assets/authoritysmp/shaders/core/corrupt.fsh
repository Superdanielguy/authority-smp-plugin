#version 330


layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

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

// Abyssal Gaze (GUI, the whole screen): what having the eye in sight does to you. vertexColor.r = how deep (0..1).
// Your sight closes into the shape of an eye: dark lids of veined flesh close in from above and below with a
// glowing violet rim, violet veins crawl in from them, and in the middle of your vision a vast iris churns round a
// black pupil that opens wider the longer you look. Now and then the lids twitch shut.

const vec3 PALE = vec3(0.96, 0.84, 1.0);
const vec3 VIOLET = vec3(0.72, 0.32, 0.95);
const vec3 DEEP = vec3(0.16, 0.03, 0.24);

float sq(float x) { return x * x; }

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}
float noise(vec2 x) {
    vec2 i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) { v += a * noise(p); p = p * 2.07 + vec2(5.3, 1.7); a *= 0.5; }
    return v;
}
// thin bright lines where fbm crosses the middle: veins
float veins(vec2 p) {
    float n = fbm(p);
    return pow(1.0 - abs(n * 2.0 - 1.0), 12.0);
}

void main() {
    float k = clamp(vertexColor.r, 0.0, 1.0);
    if (k < 0.004) discard;
    float t = GameTime * 24000.0 / 20.0;                    // seconds
    float aspect = ScreenSize.x / max(ScreenSize.y, 1.0);
    vec2 c = vec2((texCoord0.x - 0.5) * aspect, 0.5 - texCoord0.y) * 2.0;   // y -1..1, x by aspect

    // a heartbeat: two quick beats, then rest
    float ph = fract(t * 0.9);
    float beat = exp(-sq((ph - 0.08) * 22.0)) + 0.6 * exp(-sq((ph - 0.24) * 22.0));

    // ---- the lids: an almond opening that narrows as the gaze takes hold
    float deep = smoothstep(0.0, 1.0, k);
    // a twitch now and then once it's deep in you
    float twitch = step(0.965, hash(vec2(floor(t * 3.0), 7.0))) * smoothstep(0.55, 1.0, k);
    float open = mix(1.45, 0.34, deep) * (1.0 - 0.45 * twitch) * (1.0 - 0.05 * beat * k);
    float width = mix(aspect * 1.55, aspect * 1.02, deep);
    float xr = clamp(abs(c.x) / width, 0.0, 1.0);
    float edgeY = open * pow(max(1.0 - xr * xr, 0.0), 0.62);
    // a slow breathing wobble along the lid
    edgeY *= 1.0 + 0.035 * sin(c.x * 3.1 + t * 1.3) * deep;
    float dLid = abs(c.y) - edgeY;                           // > 0 outside the opening
    float lid = smoothstep(-0.015, 0.03, dLid);
    if (abs(c.x) > width) lid = 1.0;

    // lid flesh: almost black, with violet veins that slowly crawl
    vec2 fp = c * 2.2 + vec2(0.0, sign(c.y) * t * 0.06);
    float fv = veins(fp) * 0.9 + veins(fp * 1.9 + 3.1) * 0.5;
    vec3 flesh = vec3(0.018, 0.004, 0.028) + VIOLET * fv * (0.35 + 0.35 * beat) * smoothstep(0.0, 0.5, dLid + 0.25);
    flesh *= 0.8 + 0.2 * fbm(c * 6.0 + t * 0.1);

    // the rim: a glowing violet line along the lid's edge, and its soft glow into your sight
    float rim = exp(-sq(dLid / 0.012));
    float glow = exp(-max(-dLid, 0.0) / 0.09) * (1.0 - lid);

    // ---- inside: veins creeping in from the lids, a violet cast, the iris and the abyss in the middle
    float inside = 1.0 - lid;
    float creep = smoothstep(0.55 * (1.0 - k), 0.0, -dLid);   // how far in from the lid the veins have reached
    float iv = veins(c * 3.4 + vec2(t * 0.04, -t * 0.03)) * creep;

    float r = length(c);
    float ang = atan(c.y, c.x);
    float irisR = 0.78 * open / 1.45 + 0.18;
    float pupilR = mix(0.05, 0.27, deep) * (1.0 + 0.12 * beat);
    float fibre = fbm(vec2(ang * 8.0, r * 3.0 + t * 0.4));
    float churn = fbm(c * 3.2 + vec2(t * 0.2, -t * 0.15));
    float ring = smoothstep(irisR, irisR - 0.06, r) * smoothstep(pupilR, pupilR + 0.12, r);
    float irisLight = ring * smoothstep(0.35, 0.95, fibre * 0.6 + churn * 0.55);
    float collar = exp(-sq((r - pupilR - 0.05) / 0.025));
    float limbal = exp(-sq((r - irisR) / 0.03));
    float pupil = smoothstep(pupilR + 0.02, pupilR - 0.02, r);

    vec3 col = vec3(0.0);
    float a = 0.0;

    // a violet cast over everything you still see
    col = DEEP; a = 0.10 + 0.22 * k;
    // the iris, faint, like something enormous just behind your eyes
    col = mix(col, VIOLET, irisLight * 0.8);            a = max(a, irisLight * 0.32 * k);
    col = mix(col, PALE, collar * 0.7);                 a = max(a, collar * (0.25 + 0.25 * beat) * k);
    col = mix(col, VIOLET * 0.9, limbal * 0.6);         a = max(a, limbal * 0.22 * k);
    // the pupil: a hole of black in the middle of your sight, a faint light far down in it
    vec3 abyss = vec3(0.004, 0.0, 0.01) + VIOLET * 0.35 * pow(clamp(1.0 - r / max(pupilR, 0.001), 0.0, 1.0), 4.0) * (0.4 + 0.6 * beat);
    col = mix(col, abyss, pupil);                       a = max(a, pupil * (0.55 + 0.3 * k) * smoothstep(0.1, 0.5, k));
    // veins crawling in
    col = mix(col, vec3(0.05, 0.0, 0.09), iv);          a = max(a, iv * 0.85 * k);
    col += VIOLET * iv * 0.25 * beat;
    // the lid's glow
    col = mix(col, VIOLET * 1.2, glow * 0.6);           a = max(a, glow * 0.45 * k);
    // static, faint
    float st = hash(texCoord0 * ScreenSize * 0.5 + floor(t * 24.0));
    a *= 0.92 + 0.08 * st;

    a *= inside;
    // the lids over all of it
    col = mix(col, flesh, lid);
    a = mix(a, 0.985, lid * smoothstep(0.0, 0.25, k));
    col = mix(col, PALE * 0.6 + VIOLET * 0.8, rim * 0.9);
    a = max(a, rim * 0.9 * smoothstep(0.0, 0.2, k));

    // fade the whole thing in from nothing as it first takes hold
    a *= smoothstep(0.0, 0.12, k);
    a = clamp(a, 0.0, 0.985);
    if (a < 0.004) discard;
    fragColor = vec4(col, a);
}
