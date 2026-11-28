#version 330

// A shrine wraith, drawn on a camera-facing quad: a hooded, robed figure of smoke with a hollow face and two eyes
// burning in it, its tattered hem dissolving into strands. texCoord0 runs 0..1 across the quad.
// vertexColor.rgb = its colour; vertexColor.a (one byte) = variant * 128 + glow (0..127)
// (variant 0: a Hollow, tall and gaunt; 1: a Gleaner, small and hunched with big gold eyes).
// glow: 0 calm .. 1 winding up / just hurt (its edges and eyes flare).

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
    for (int i = 0; i < 4; i++) { v += a * noise(p); p = p * 2.03 + vec2(4.1, 7.3); a *= 0.5; }
    return v;
}

// the half-width of the figure at height y (hood on top, robe widening down, sleeves at the sides)
float width(float y, float t) {
    float hood = 0.25 * sqrt(clamp(1.0 - pow((y - 0.47) / 0.37, 2.0), 0.0, 1.0));
    hood = min(hood, max(0.0, (0.9 - y) * 1.15));            // the hood comes to a point
    float robe = 0.2 + (0.24 - y) * 0.3;
    robe += 0.07 * exp(-pow((y + 0.12) / 0.17, 2.0)) * (1.0 + 0.2 * sin(t * 0.07));   // sleeves
    return y > 0.24 ? max(hood, robe * smoothstep(0.34, 0.24, y)) : robe;
}

void main() {
    vec2 p = vec2(texCoord0.x - 0.5, 0.5 - texCoord0.y) * 2.0;   // -1..1, y up
    float T = GameTime * 24000.0;
    vec3 tint = vertexColor.rgb;
    float data = floor(vertexColor.a * 255.0 + 0.5);
    float variant = step(127.5, data);
    float glow = mod(data, 128.0) / 127.0;

    // a Gleaner is small and hunched
    if (variant > 0.5) p = vec2(p.x * 1.05, p.y * 1.3 + 0.28);

    // it sways like it's hanging in water; the lower it is, the more it moves
    float low = clamp(0.5 - p.y, 0.0, 2.0);
    p.x += sin(T * 0.06 + p.y * 2.0) * 0.035 * low + sin(T * 0.13) * 0.015;

    float w = width(p.y, T);
    float d = abs(p.x) - w;
    float has = step(0.004, w);   // nothing above the hood's point

    // the hem: torn and drifting
    float tear = (noise(vec2(p.x * 9.0, T * 0.04)) - 0.5) * 0.32 + (noise(vec2(p.x * 23.0, T * 0.07)) - 0.5) * 0.12;
    float hemY = -0.72 + tear;
    float body = smoothstep(0.025, -0.025, d) * smoothstep(hemY - 0.04, hemY + 0.06, p.y);

    // strands of it trailing off below the hem
    float strand = pow(noise(vec2(p.x * 11.0, p.y * 1.6 + T * 0.05)), 3.0) * 1.6;
    strand *= smoothstep(-1.0, hemY, p.y) * (1.0 - step(hemY + 0.06, p.y)) * smoothstep(0.06, -0.04, abs(p.x) - width(-0.72, T) - 0.05);

    // inside: dark smoke turning slowly upwards, lit faintly by its own colour
    float smoke = fbm(p * vec2(3.0, 2.2) + vec2(0.0, -T * 0.018));
    vec3 inner = mix(vec3(0.015, 0.012, 0.02), tint * 0.22, smoke * smoke);

    // its edge burns
    float rim = exp(-pow(max(d, -0.2) / 0.035, 2.0)) * smoothstep(hemY - 0.05, hemY + 0.15, p.y);
    rim *= (0.75 + 0.25 * noise(vec2(p.y * 14.0, T * 0.15))) * has;

    // the face: a hollow in the hood, and two eyes in it
    vec2 f = (p - vec2(0.0, 0.43)) / vec2(0.135, 0.165);
    float face = smoothstep(1.05, 0.9, length(f));
    float eyeR = (variant > 0.5 ? 0.034 : 0.022) * (1.0 + glow * 0.6);
    float flick = 0.8 + 0.2 * sin(T * 0.9) * sin(T * 0.37);
    vec2 e1 = p - vec2(-0.052, 0.45), e2 = p - vec2(0.052, 0.45);
    float eyes = (exp(-dot(e1, e1) / (eyeR * eyeR)) + exp(-dot(e2, e2) / (eyeR * eyeR))) * flick;
    vec3 eyeCol = variant > 0.5 ? vec3(1.0, 0.86, 0.35) : mix(tint, vec3(1.0), 0.55);

    // a faint halo round it when it flares
    float halo = exp(-max(d, 0.0) * 9.0) * (0.12 + 0.45 * glow) * step(hemY, p.y) * (1.0 - body) * has;

    vec3 col = inner * body;
    col += tint * rim * (1.4 + 2.2 * glow);
    col = mix(col, vec3(0.0), face * body);
    col += eyeCol * eyes * (1.6 + glow * 2.0);
    col += tint * 0.35 * strand;
    col += tint * halo;

    float a = body * 0.93;
    a = max(a, rim * 0.9 * step(hemY - 0.05, p.y));
    a = max(a, strand * 0.55);
    a = max(a, clamp(eyes, 0.0, 1.0));
    a = max(a, halo);
    a *= smoothstep(1.0, 0.92, max(abs(p.x), abs(p.y)));
    if (a < 0.01) discard;
    fragColor = vec4(col, clamp(a, 0.0, 1.0));
}
