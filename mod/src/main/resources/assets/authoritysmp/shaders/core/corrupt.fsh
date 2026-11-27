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

// Corrupted sight (GUI, the whole screen): what looking into the Eye of Decay does to you. vertexColor.r = how bad.
// Purple static, tearing bands, black veins creeping in from the edges, the eye flashing in your mind.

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
    float k = vertexColor.r;
    vec2 uv = texCoord0;
    float T = GameTime * 24000.0;
    float aspect = ScreenSize.x / max(ScreenSize.y, 1.0);
    vec2 c = (uv - 0.5) * vec2(aspect, 1.0);
    float r = length(c);
    float frame = floor(T * 0.5);

    // tearing: horizontal bands that jump sideways
    float band = step(0.82 - 0.25 * k, hash(vec2(floor(uv.y * 40.0), frame)));
    // static
    float st = hash(uv * ScreenSize * 0.5 + frame);
    // black veins growing in from the edges
    float vein = pow(1.0 - abs(fbm(c * 5.0 + vec2(0.0, T * 0.003)) * 2.0 - 1.0), 10.0);
    float reach = smoothstep(1.2 - k * 0.9, 0.2, r);
    // a dark, throbbing vignette
    float throb = 0.5 + 0.5 * sin(T * 0.35);
    float vig = smoothstep(0.25, 1.0, r) * (0.55 + 0.25 * throb);
    // the eye, flashing in your head now and then
    float flash = step(0.93, hash(vec2(frame * 0.37, 2.0))) * k;
    vec2 e = c * vec2(1.0, 2.2);
    float eye = smoothstep(0.32, 0.3, length(e)) - smoothstep(0.1, 0.08, length(vec2(c.x * 6.0, c.y * 1.2)));

    vec3 purple = vec3(0.45, 0.08, 0.6);
    vec3 col = vec3(0.0);
    float a = 0.0;
    col += purple * st * (0.35 + band * 0.6);  a += st * 0.22 * k + band * 0.35 * k;
    col = mix(col, vec3(0.02, 0.0, 0.04), vein * reach); a = max(a, vein * reach * 0.95 * k);
    col = mix(col, vec3(0.05, 0.0, 0.08), vig);         a = max(a, vig * k);
    col += vec3(0.8, 0.2, 1.0) * eye * flash;           a = max(a, eye * flash * 0.7);
    // chromatic fringe at the edges
    col += vec3(0.6, 0.0, 0.3) * band * step(0.5, hash(vec2(frame, floor(uv.y * 40.0)))) * k;
    a = clamp(a, 0.0, 0.92);
    if (a < 0.003) discard;
    fragColor = vec4(col, a);
}
