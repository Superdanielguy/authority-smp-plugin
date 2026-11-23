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
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p = p * 2.07 + vec2(1.7, 9.2);
        a *= 0.5;
    }
    return v;
}

void main() {
    float keep = texture(Sampler0, vec2(0.5)).a * 0.0;
    float data = floor(vertexColor.a * 255.0 + 0.5);
    float style = floor(data / 64.0);
    float open = mod(data, 64.0) / 63.0;
    vec3 tint = vertexColor.rgb;
    float T = GameTime * 1200.0;

    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    float ang = atan(p.y, p.x);
    float R = 0.5 * open;                       // the opening's edge, in quad space
    float rn = r / max(R, 0.001);              // 1 at the edge

    // the vortex: spiral arms of flowing noise winding into the heart
    float lr = log(max(rn, 0.02));
    float sw = ang + lr * 2.4 - T * 1.6;
    float arms = 0.5 + 0.5 * cos(4.0 * sw);
    float flow = fbm(vec2(sw * 1.6, lr * 2.2 + T * 0.9));
    float fine = fbm(vec2(sw * 5.0, lr * 6.0 + T * 1.7));
    float inside = smoothstep(1.02, 0.82, rn);
    float body = inside * clamp(arms * 0.55 + flow * 0.9 + fine * 0.35 - 0.45, 0.0, 1.0);
    float filaments = inside * pow(abs(sin((sw * 6.0 + flow * 7.0))), 18.0) * 0.8;
    float heart = exp(-rn * rn * 9.0) * 1.3 + exp(-rn * rn * 2.5) * 0.35;
    float horizon = exp(-pow((rn - 0.9) / 0.07, 2.0)) * 0.6;     // a darker band just inside the rim

    // the rim: a hot thin ring that flickers, a chromatic fringe outside it
    float flick = 0.75 + 0.5 * noise(vec2(ang * 9.0 + T * 4.0, T * 2.0));
    float rim = exp(-pow((rn - 1.0) / 0.028, 2.0)) * flick;
    float fringe = exp(-pow((rn - 1.06) / 0.05, 2.0)) * 0.45;
    // a ring of runes turning slowly beyond it
    float runeBand = exp(-pow((rn - 1.22) / 0.03, 2.0));
    float runes = runeBand * step(0.55, noise(vec2(floor((ang / 6.2831 + T * 0.02) * 48.0), 3.0))) * 0.9;
    // light pouring out: soft glow and turning rays
    float out1 = max(rn - 1.0, 0.0);
    float glow = exp(-out1 * 2.6) * 0.5 * step(1.0, rn) + exp(-out1 * 7.0) * 0.35 * step(1.0, rn);
    float rays = pow(max(0.0, cos(ang * 6.0 + T * 0.4 + noise(vec2(ang * 2.0, T * 0.3)) * 2.5)), 14.0) * exp(-out1 * 1.5) * 0.55 * step(1.0, rn);
    // sparks falling inward along the arms
    vec2 cell = vec2(sw * 8.0, lr * 10.0 + T * 6.0);
    float spark = step(0.985, hash(floor(cell))) * inside * smoothstep(0.35, 0.0, length(fract(cell) - 0.5));

    vec3 core = vec3(1.0);
    vec3 armCol = mix(tint, vec3(1.0), 0.35);
    if (style > 1.5) {
        // the Astral Realm: deep violet and teal, a field of stars inside the opening
        armCol = mix(vec3(0.45, 0.2, 0.95), vec3(0.15, 0.85, 0.95), flow);
        core = vec3(0.95, 0.85, 1.0);
        float star = step(0.992, hash(floor(p * 90.0 + vec2(T * 0.5, 0.0)))) * inside;
        body += star * 1.5;
    }
    vec3 col = armCol * (body + filaments) * 1.1 + core * (heart + rim * 1.4) + tint * (glow + rays) + vec3(0.9, 0.95, 1.0) * runes
            + mix(tint, vec3(0.6, 0.8, 1.0), 0.5) * fringe + vec3(1.0) * spark;
    col *= 1.0 - horizon * 0.5;
    float alpha = clamp(body * 0.9 + filaments + heart + rim + fringe + glow + rays + runes + spark, 0.0, 1.0);
    alpha *= smoothstep(1.0, 0.86, r) * smoothstep(0.0, 0.08, open);
    if (alpha < 0.004) discard;
    fragColor = vec4(min(col, vec3(1.6)), alpha + keep);
}
