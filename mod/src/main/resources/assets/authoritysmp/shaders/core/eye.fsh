#version 330

// The Unblinking: a round, dark eye hanging in the air. texCoord0 runs 0..1 across a camera-facing quad.
// vertexColor.rg = where it looks (0.5 = straight at you), vertexColor.b = fury (when someone meets its gaze),
// vertexColor.a = how open it is (0 shut .. 1 wide).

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

const vec3 PALE = vec3(0.96, 0.84, 1.0);
const vec3 VIOLET = vec3(0.72, 0.32, 0.95);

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

void main() {
    vec2 p = vec2(texCoord0.x - 0.5, 0.5 - texCoord0.y) * 2.0;   // -1..1, y up
    float t = GameTime * 24000.0 / 20.0;                         // seconds
    vec2 gaze = (vertexColor.rg - 0.5) * 2.0 * 0.22;
    float fury = vertexColor.b;
    float open = vertexColor.a;

    float rOuter = length(p);
    if (rOuter > 1.0) discard;

    // the lids close in from above and below as it shuts
    float lidY = mix(0.02, 0.86, open) * (1.06 - 0.16 * abs(p.x));
    float lid = 1.0 - smoothstep(lidY - 0.06, lidY + 0.08, abs(p.y));
    if (lid <= 0.001) discard;

    vec2 q = p - gaze;
    float r = length(q);
    float ang = atan(q.y, q.x);

    float dilate = 0.19 + 0.04 * sin(t * 1.7) + 0.07 * fury;
    float irisR = 0.56;

    // the white of the eye is near black, with violet veins creeping in from the edge
    float vein = fbm(vec2(ang * 2.6, r * 5.0 - t * 0.35) * 1.4);
    float veins = pow(smoothstep(0.52, 0.86, vein), 2.0);
    vec3 sclera = vec3(0.022, 0.008, 0.03);
    sclera += VIOLET * veins * (0.6 + 0.4 * fury) * smoothstep(irisR, 1.0, r);

    // the iris: churning violet fibres, a bright ring round the pupil
    float fibre = fbm(vec2(ang * 9.0, r * 3.0 + t * 0.5));
    float churn = fbm(q * 4.5 + vec2(t * 0.22, -t * 0.17));
    float irisMix = smoothstep(0.25, 0.95, fibre * 0.65 + churn * 0.5);
    vec3 iris = mix(vec3(0.07, 0.02, 0.12), VIOLET * 1.05, irisMix);
    float collar = 1.0 - smoothstep(0.0, 0.10, abs(r - dilate - 0.06));
    iris += PALE * collar * (0.55 + 0.45 * sin(t * 3.1 + ang * 3.0));
    iris *= 1.0 - 0.75 * smoothstep(irisR - 0.10, irisR, r);

    vec3 col = mix(iris, sclera, smoothstep(irisR - 0.02, irisR + 0.03, r));

    // the pupil: deep, with a faint light far down in it
    float pupil = 1.0 - smoothstep(dilate - 0.025, dilate + 0.02, r);
    vec3 depth = vec3(0.006, 0.002, 0.01)
            + vec3(0.36, 0.1, 0.5) * pow(clamp(1.0 - r / max(dilate, 0.001), 0.0, 1.0), 3.0) * (0.25 + 0.2 * sin(t * 2.3));
    col = mix(col, depth, pupil);

    // a wet glint, the roundness of the ball, and a glowing rim
    float spec = pow(clamp(1.0 - length(p - vec2(-0.30, 0.34)) / 0.30, 0.0, 1.0), 2.0);
    col += PALE * spec * 0.55;
    col *= 0.35 + 0.65 * sqrt(clamp(1.0 - rOuter * rOuter, 0.0, 1.0));
    col += VIOLET * 0.7 * pow(smoothstep(0.72, 1.0, rOuter), 2.0) * (1.1 + 0.6 * fury);

    float alpha = lid * smoothstep(1.0, 0.94, rOuter);
    if (alpha < 0.03) discard;
    fragColor = vec4(col, clamp(alpha, 0.0, 1.0));
}
