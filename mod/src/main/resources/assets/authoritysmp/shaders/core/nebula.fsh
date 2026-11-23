#version 330

// One patch of the Astral Realm's sky: stars and drifting nebulae, fading into the grey fog towards the horizon.
// The quad faces the camera from far away in one of 48 directions; vertexColor.a (one byte) = which direction.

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

const float N = 48.0;

float hash3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash3(i), hash3(i + vec3(1, 0, 0)), f.x), mix(hash3(i + vec3(0, 1, 0)), hash3(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash3(i + vec3(0, 0, 1)), hash3(i + vec3(1, 0, 1)), f.x), mix(hash3(i + vec3(0, 1, 1)), hash3(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm3(vec3 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * noise3(p);
        p = p * 2.03 + vec3(1.7, 9.2, 4.1);
        a *= 0.5;
    }
    return v;
}

void main() {
    float keep = texture(Sampler0, vec2(0.5)).a * 0.0;
    float idx = floor(vertexColor.a * 255.0 + 0.5);
    float y = 1.0 - (idx + 0.5) * 2.0 / N;
    float rad = sqrt(max(0.0, 1.0 - y * y));
    float phi = idx * 2.39996323;
    vec3 dir = vec3(cos(phi) * rad, y, sin(phi) * rad);
    vec3 up = abs(dir.y) < 0.95 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
    vec3 t = normalize(cross(up, dir));
    vec3 b = cross(dir, t);
    vec2 p = texCoord0 * 2.0 - 1.0;
    vec3 pd = normalize(dir + (p.x * t - p.y * b) * 0.62);
    float T = GameTime * 1200.0;

    // nebulae: two layers of slowly turning clouds, violet, teal and rose
    float n1 = fbm3(pd * 2.2 + vec3(T * 0.004, 0.0, -T * 0.003));
    float n2 = fbm3(pd * 4.5 + vec3(-T * 0.006, T * 0.002, 0.0) + n1);
    float dens = smoothstep(0.42, 0.85, n1 * 0.7 + n2 * 0.45);
    vec3 neb = mix(vec3(0.32, 0.12, 0.62), vec3(0.08, 0.55, 0.75), smoothstep(0.3, 0.8, n2));
    neb = mix(neb, vec3(0.85, 0.3, 0.6), smoothstep(0.65, 0.9, n1) * 0.6);
    vec3 col = vec3(0.03, 0.02, 0.07) + neb * dens * 1.15;
    // stars, some twinkling, a few bright with a cross glint
    vec3 sc = pd * 260.0;
    float h = hash3(floor(sc));
    float tw = 0.6 + 0.4 * sin(T * 3.0 + h * 40.0);
    float star = step(0.9965, h) * smoothstep(0.55, 0.0, length(fract(sc) - 0.5)) * tw;
    float big = step(0.99965, hash3(floor(pd * 60.0))) * smoothstep(0.5, 0.0, length(fract(pd * 60.0) - 0.5));
    col += vec3(1.0, 0.97, 0.92) * (star * 1.4 + big * 2.0);
    // the grey fog swallows the sky towards the horizon and below
    vec3 fog = vec3(0.486, 0.494, 0.533);
    float sky = smoothstep(-0.02, 0.35, pd.y);
    col = mix(fog, col, sky);
    float alpha = smoothstep(1.0, 0.55, length(p)) * (0.35 + 0.65 * sky);
    if (alpha < 0.004) discard;
    fragColor = vec4(col, alpha + keep);
}
