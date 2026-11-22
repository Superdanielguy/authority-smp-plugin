#version 330

// Infernal Body's thermometer (GUI), drawn over the hunger bar. The quad is the whole thermometer, 8.4 : 1.
// vertexColor carries the data: r = how hot (0..1, burns out at 1), g = danger throb (0..1),
// b = flare (a sudden jump in heat, like a fire blast), a = 64/255 + water (0..1) * 191/255 (it's boiling over).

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
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = p * 2.03 + vec2(1.7, 9.2);
        a *= 0.5;
    }
    return v;
}

float sdSeg(vec2 p, vec2 a, vec2 b, float r) {
    vec2 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h) - r;
}

void main() {
    float keep = texture(Sampler0, vec2(0.5)).a;
    float heat = vertexColor.r, danger = vertexColor.g, flare = vertexColor.b;
    float water = clamp((vertexColor.a * 255.0 - 64.0) / 191.0, 0.0, 1.0);
    float t = GameTime * 1200.0;

    const float A = 8.4;
    vec2 uv = texCoord0;
    vec2 p = vec2(uv.x * A, uv.y);

    // the shape: a round bulb on the left and a long tube with a rounded cap, in a dark iron casing
    vec2 bc = vec2(0.5, 0.5);
    float bulbR = 0.44, tubeR = 0.2;
    vec2 t0 = vec2(0.62, 0.5), t1 = vec2(A - 0.32, 0.5);
    float dOuter = min(length(p - bc) - bulbR, sdSeg(p, t0, t1, tubeR + 0.06));
    float dGlass = min(length(p - bc) - (bulbR - 0.08), sdSeg(p, t0, t1, tubeR));
    float dInner = min(length(p - bc) - (bulbR - 0.16), sdSeg(p, t0, t1, tubeR - 0.07));
    float aa = fwidth(dOuter) * 1.2 + 0.002;
    float shape = 1.0 - smoothstep(-aa, aa, dOuter);
    if (shape <= 0.001) discard;

    // the casing: dark metal with a warm brass rim catching the heat
    vec3 col = vec3(0.10, 0.08, 0.07);
    float rim = smoothstep(aa * 2.0, 0.0, abs(dOuter + 0.03));
    col = mix(col, vec3(0.72, 0.52, 0.28) * (0.75 + 0.25 * (1.0 - uv.y)), rim * 0.85);
    col += vec3(1.0, 0.45, 0.1) * rim * heat * 0.35;

    float inGlass = 1.0 - smoothstep(-aa, aa, dGlass);
    if (inGlass > 0.0) {
        // the empty glass: smoky and dark, a little warmer the hotter it gets
        vec3 glass = vec3(0.05, 0.035, 0.03) + vec3(0.12, 0.04, 0.0) * heat;
        // tick marks along the tube, every quarter
        float tx = (p.x - 1.0) / (A - 1.6);
        if (tx > 0.0 && tx < 1.0) {
            float q = fract(tx * 4.0);
            float mark = smoothstep(0.012, 0.0, min(q, 1.0 - q)) * step(0.62, uv.y);
            glass += vec3(0.55, 0.42, 0.3) * mark * 0.6;
        }

        // the fill: from the bulb along the tube to the current heat (with a boiling wobble at the top)
        float wob = 0.03 * sin(uv.y * 12.0 + t * 9.0) * (0.4 + water);
        float level = 0.95 + (A - 1.4) * heat + wob;
        float inLiquid = (1.0 - smoothstep(-aa, aa, dInner)) * (length(p - bc) < bulbR - 0.16 ? 1.0 : step(p.x, level));
        if (inLiquid > 0.0) {
            // molten: flowing fire, white-hot as it nears the top, blood red when it's about to burn out
            vec2 fp = vec2(p.x * 1.6 - t * 1.6, uv.y * 3.0 + t * 0.4);
            float n = fbm(fp + fbm(fp * 1.8 - t * 0.3));
            vec3 cool = vec3(0.85, 0.22, 0.02), hot = vec3(1.0, 0.62, 0.12), white = vec3(1.0, 0.95, 0.78);
            vec3 base = mix(cool, hot, smoothstep(0.0, 0.6, heat));
            vec3 liquid = mix(base * 0.6, base, n);
            liquid = mix(liquid, white, smoothstep(0.65, 0.95, n) * (0.25 + 0.6 * heat));
            // brighter through the core of the tube
            liquid *= 0.75 + 0.45 * smoothstep(0.25, 0.0, abs(uv.y - 0.48));
            // the bulb glows like a coal
            float bulb = smoothstep(bulbR, 0.0, length(p - bc));
            liquid += vec3(1.0, 0.55, 0.15) * bulb * (0.35 + 0.25 * sin(t * 5.0));
            // boiling: bubbles racing up the column when you're in water
            vec2 bcell = vec2(p.x * 4.0 - t * (3.0 + 6.0 * water), uv.y * 2.0);
            vec2 cell = floor(bcell), f = fract(bcell) - 0.5;
            if (hash(cell) > 0.7 - 0.25 * water) {
                vec2 o = vec2(hash(cell + 3.1) - 0.5, hash(cell + 7.7) - 0.5) * 0.4;
                liquid += white * smoothstep(0.16, 0.05, length(f - o)) * (0.35 + 0.5 * water);
            }
            // the hot meniscus at the top of the column
            float m = smoothstep(0.35, 0.0, level - p.x) * step(1.0, p.x);
            liquid = mix(liquid, white * 1.3, m * 0.8);
            // danger: the whole column throbs red
            liquid = mix(liquid, vec3(1.0, 0.08, 0.04) * (0.8 + 0.6 * n), danger * (0.45 + 0.35 * sin(t * 14.0)));
            liquid += white * flare * 0.6;
            glass = mix(glass, liquid, inLiquid);
        } else {
            // light from the column spilling into the glass ahead of it
            glass += vec3(1.0, 0.5, 0.12) * smoothstep(0.9, 0.0, p.x - level) * 0.35 * (0.4 + heat);
            // steam curling inside the empty glass when it's boiling
            float s = fbm(vec2(p.x * 2.0 + t * 0.5, uv.y * 4.0 - t * 2.5));
            glass += vec3(0.7, 0.72, 0.75) * smoothstep(0.55, 0.8, s) * water * 0.35;
        }
        // the glass: a sharp highlight along the top, a soft one underneath, and shading round the edge
        glass += vec3(1.0) * smoothstep(0.07, 0.0, abs(uv.y - 0.33)) * 0.28 * step(0.8, p.x);
        glass += vec3(1.0, 0.85, 0.7) * smoothstep(0.08, 0.0, abs(uv.y - 0.66)) * 0.08;
        vec2 hl = p - (bc + vec2(-0.14, -0.16));
        glass += vec3(1.0) * smoothstep(0.12, 0.0, length(hl)) * 0.45;
        glass *= mix(0.6, 1.0, smoothstep(0.0, -0.12, dGlass));
        col = mix(col, glass, inGlass);
    }

    fragColor = vec4(col, shape * keep) * ColorModulator;
}
