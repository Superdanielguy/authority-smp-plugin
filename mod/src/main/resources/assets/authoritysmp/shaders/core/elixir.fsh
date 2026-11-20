#version 330

// The elixir bar's liquid (GUI). The quad covers one track; texCoord0 runs 0..1 across it.
// vertexColor carries the data: r = fill, g = spent trail, b = refill flash,
// a = 64 + mode * 32 + low pulse (0..31), modes 0 elixir, 1 lucky, 2 lifeblood, 3 frozen, 4 seraph, 5 gold terminal track.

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

void main() {
    // keeps the sampler bound (the quad is drawn with a plain white texture)
    float keep = texture(Sampler0, vec2(0.5)).a;

    float fill = vertexColor.r, trail = vertexColor.g, flash = vertexColor.b;
    float pk = floor(vertexColor.a * 255.0 + 0.5);
    pk -= 64.0;
    int mode = int(floor(pk / 32.0));
    float low = mod(pk, 32.0) / 31.0;
    float t = GameTime * 1200.0;   // seconds-ish

    vec3 base, hi;
    if (mode == 1) { base = vec3(0.10, 0.85, 0.30); hi = vec3(0.75, 1.0, 0.75); }
    else if (mode == 2) { base = vec3(0.80, 0.02, 0.10); hi = vec3(1.0, 0.45, 0.42); }
    else if (mode == 3) { base = vec3(0.45, 0.80, 1.00); hi = vec3(0.95, 1.0, 1.0); }
    else if (mode == 4) { base = vec3(1.00, 0.70, 0.20); hi = vec3(1.0, 0.97, 0.80); }
    else if (mode == 5) { base = vec3(0.95, 0.62, 0.12); hi = vec3(1.0, 0.92, 0.55); }
    else { base = vec3(0.08, 0.50, 1.00); hi = vec3(0.60, 0.95, 1.0); }

    vec2 uv = texCoord0;
    if (mode == 5) {
        // the thin top track, VV style: a flat orange fill with a light top line and a darker bottom, no liquid
        if (uv.x > fill) discard;
        vec3 c = mix(vec3(1.0, 0.78, 0.35), vec3(0.95, 0.52, 0.08), smoothstep(0.0, 0.55, uv.y));
        c = mix(c, vec3(0.62, 0.30, 0.03), smoothstep(0.6, 1.0, uv.y));
        c += vec3(0.35) * smoothstep(0.3, 0.1, uv.y) * smoothstep(0.0, 0.1, uv.y);
        c = mix(c, vec3(1.0, 0.95, 0.75), smoothstep(0.012, 0.0, fill - uv.x) * 0.7);
        // a bright tip where the orange ends, a dark lip along the bottom and fine stripes moving along it
        float tip = smoothstep(0.03, 0.0, fill - uv.x);
        c += vec3(1.0, 0.85, 0.5) * tip * 0.6;
        c *= 1.0 - 0.35 * smoothstep(0.78, 1.0, uv.y);
        c *= 0.93 + 0.07 * sin(uv.x * 260.0 - t * 4.0);
        c = mix(c, vec3(1.0), flash * 0.4);
        fragColor = vec4(c, keep) * ColorModulator;
        return;
    }
    float aspect = 13.2;
    vec2 p = vec2(uv.x * aspect, uv.y);

    // capsule shape with soft edges
    float r = 0.5;
    vec2 q = vec2(clamp(p.x, r, aspect - r), 0.5);
    float d = length(p - q) - r;
    float inside = 1.0 - smoothstep(-0.06, 0.02, d);
    if (inside <= 0.001) discard;

    // empty glass: deep and dark, with a faint drifting sheen
    vec3 col = vec3(0.018, 0.024, 0.045) + base * 0.04;
    col += vec3(0.05, 0.07, 0.11) * smoothstep(0.35, 0.0, abs(uv.y - 0.25)) * (0.6 + 0.4 * sin(p.x * 0.7 - t * 0.8));

    // the surface at the fill line wobbles
    float wob = 0.006 * sin(uv.y * 14.0 + t * 7.0) + 0.004 * sin(uv.y * 31.0 - t * 11.0);
    float edge = fill + wob * step(0.002, fill) * step(fill, 0.998);

    // the spent trail: pale, shimmering, fading
    if (uv.x > edge && uv.x < trail) {
        float s = 0.55 + 0.25 * sin(p.x * 3.0 - t * 9.0);
        col = mix(col, mix(hi, vec3(1.0), 0.5), s * 0.75);
    }

    if (uv.x < edge) {
        // the liquid: swirling as it flows, brighter through the middle, darker underneath
        vec2 fp = vec2(p.x * 1.4 - t * 0.9, uv.y * 2.6 + t * 0.15);
        float n = fbm(fp + fbm(fp * 1.7 + t * 0.2));
        float body = 0.55 + 0.45 * smoothstep(1.0, 0.25, abs(uv.y - 0.45) * 2.0);
        vec3 liquid = mix(base * 0.55, base, n) * body;
        liquid = mix(liquid, hi, smoothstep(0.62, 0.9, n) * 0.55);
        // streaks of energy running along it
        float streak = pow(max(0.0, sin(p.x * 1.3 - t * 4.0 + uv.y * 2.0)), 18.0) * smoothstep(0.9, 0.3, abs(uv.y - 0.5) * 2.0);
        liquid += hi * streak * 0.6;
        // bubbles rising
        vec2 bc = vec2(p.x * 3.0, uv.y * 1.5 + t * 0.6);
        vec2 cell = floor(bc), f = fract(bc) - 0.5;
        float h = hash(cell);
        if (h > 0.72) {
            vec2 o = vec2(hash(cell + 3.1) - 0.5, hash(cell + 7.7) - 0.5) * 0.5;
            float br = 0.07 + 0.08 * hash(cell + 1.3);
            float bd = length((f - o) * vec2(1.0, 2.0));
            liquid += hi * (smoothstep(br, br * 0.4, bd) * 0.5 + smoothstep(br * 0.5, 0.0, length(f - o - vec2(-0.02, 0.03))) * 0.4);
        }
        // the bright meniscus at the surface
        float m = smoothstep(0.035, 0.0, edge - uv.x);
        liquid = mix(liquid, hi * 1.25, m * 0.85);
        // low: it throbs
        liquid *= 1.0 + low * 0.35;
        col = liquid;
    } else {
        // light from the surface spilling into the empty glass
        float glow = smoothstep(0.08, 0.0, uv.x - edge) * step(0.002, fill);
        col += base * glow * 0.6;
    }

    // the refill flash
    col = mix(col, hi * 1.2 + 0.2, flash * 0.6 * step(uv.x, max(edge, trail)));

    // segment marks (glass divisions), the glass sheen along the top and light on the bottom lip
    if (mode != 5) {
        float seg = fract(uv.x * 14.0);
        float line = smoothstep(0.03, 0.0, min(seg, 1.0 - seg));
        col = mix(col, col * 0.35, line * 0.75);
        col += vec3(1.0) * line * 0.06 * smoothstep(0.6, 0.0, abs(uv.y - 0.3));
    }
    col += vec3(1.0) * smoothstep(0.13, 0.0, abs(uv.y - 0.2)) * 0.22;
    col += hi * smoothstep(0.12, 0.0, abs(uv.y - 0.86)) * 0.12;
    // inner shadow round the rim
    col *= mix(0.55, 1.0, smoothstep(0.0, -0.22, d));

    fragColor = vec4(col, inside * keep) * ColorModulator;
}
