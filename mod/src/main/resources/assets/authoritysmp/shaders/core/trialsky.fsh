#version 330

// One patch of a shrine trial's sky over its meadow (48 far-off patches all round you, glued to the camera, like the
// Astral Realm's). vertexColor.a (one byte) = which direction; vertexColor.r = which sky (1/255 clear blue day,
// 3/255 rot, 4/255 eclipse); vertexColor.g = how far it has faded in (0..1).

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
    for (int i = 0; i < 5; i++) { v += a * noise3(p); p = p * 2.03 + vec3(1.7, 9.2, 4.1); a *= 0.5; }
    return v;
}

void main() {
    float keep = texture(Sampler0, vec2(0.5)).a * 0.0;
    float idx = floor(vertexColor.a * 255.0 + 0.5);
    float kind = floor(vertexColor.r * 255.0 + 0.5);
    float fade = vertexColor.g;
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

    vec3 zenith, horizon, ground, sunCol;
    vec3 sunDir = normalize(vec3(0.45, 0.5, 0.74));
    if (kind > 3.5) {          // eclipse: a black sun with a burning ring, the sky smouldering towards the horizon
        zenith = vec3(0.06, 0.025, 0.02); horizon = vec3(0.78, 0.36, 0.14); ground = vec3(0.32, 0.2, 0.1); sunCol = vec3(1.0, 0.62, 0.28);
        sunDir = normalize(vec3(0.3, 0.32, 0.9));
    } else if (kind > 2.5) {   // rot: a bruised violet dusk and a sickly green moon
        zenith = vec3(0.05, 0.02, 0.09); horizon = vec3(0.3, 0.13, 0.42); ground = vec3(0.17, 0.12, 0.2); sunCol = vec3(0.72, 0.95, 0.55);
        sunDir = normalize(vec3(-0.4, 0.45, 0.8));
    } else {                   // a clear blue day
        zenith = vec3(0.2, 0.42, 0.88); horizon = vec3(0.72, 0.86, 1.0); ground = vec3(0.42, 0.62, 0.3); sunCol = vec3(1.0, 0.96, 0.82);
    }

    float h = pd.y;
    vec3 col = mix(horizon, zenith, pow(clamp(h, 0.0, 1.0), 0.55));
    // the far-off ground below the horizon (more meadow, running away into haze)
    float below = smoothstep(0.02, -0.12, h);
    vec3 far = mix(horizon, ground, smoothstep(0.0, -0.4, h));
    far *= 0.9 + 0.1 * noise3(pd * 40.0);
    col = mix(col, far, below);
    // the sun (or the moon, or the eclipse) and its glow
    float sd = dot(pd, sunDir);
    float glow = pow(max(sd, 0.0), 24.0) * 0.7 + pow(max(sd, 0.0), 4.0) * 0.18;
    col += sunCol * glow * (1.0 - below);
    float disc = smoothstep(0.9988, 0.9993, sd);
    if (kind > 3.5) {
        float ring = smoothstep(0.9975, 0.9988, sd) * (1.0 - disc);
        col = mix(col, vec3(0.0), disc);
        col += sunCol * ring * 2.5;
    } else col = mix(col, sunCol * 1.25, disc);
    // clouds drifting by (heavy, slow ones at dusk)
    if (h > 0.0) {
        vec3 cp = pd / max(h, 0.08) * 0.9 + vec3(T * 0.0025, 0.0, T * 0.0012);
        float c = fbm3(cp * 0.9);
        float cover = kind > 2.5 ? 0.5 : 0.56;
        float cl = smoothstep(cover, cover + 0.22, c) * smoothstep(0.0, 0.25, h);
        vec3 cloudCol = kind > 3.5 ? vec3(0.35, 0.14, 0.08) : kind > 2.5 ? vec3(0.22, 0.12, 0.3) : vec3(1.0);
        cloudCol *= 0.82 + 0.25 * smoothstep(0.4, 0.9, c) + glow * 0.5;
        col = mix(col, cloudCol, cl * 0.9);
    }
    // a few stars at dusk and in the eclipse
    if (kind > 2.5) {
        vec3 sc = pd * 220.0;
        float st = step(0.997, hash3(floor(sc))) * smoothstep(0.5, 0.0, length(fract(sc) - 0.5)) * smoothstep(0.1, 0.5, h);
        col += vec3(1.0, 0.95, 0.9) * st * (0.6 + 0.4 * sin(T * 2.0 + hash3(floor(sc)) * 30.0));
    }
    float alpha = smoothstep(1.0, 0.55, length(p)) * fade;
    if (alpha < 0.004) discard;
    fragColor = vec4(col, alpha + keep);
}
