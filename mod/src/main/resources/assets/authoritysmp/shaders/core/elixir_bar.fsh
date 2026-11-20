#version 330

// The whole elixir bar, drawn live: a slim bevelled iron frame with gold edging round a deep main track and a thin
// track above it, gem medallions with horns and a spike at both ends, a crest on top, and the elixir itself flowing in
// the main track. The quad covers the whole bar; texCoord0 runs 0..1 across it (aspect 6.4 : 1).
// vertexColor: r = fill, g = spent trail, b = refill flash, a = 64 + mode * 32 + low pulse (0..31).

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

const float ASPECT = 6.4;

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

// a horizontal capsule from x0 to x1 at height cy, half-height r
float capsule(vec2 p, float x0, float x1, float cy, float r) {
    vec2 q = vec2(clamp(p.x, x0 + r, x1 - r), cy);
    return length(p - q) - r;
}

float box(vec2 p, vec2 c, vec2 h) {
    vec2 d = abs(p - c) - h;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
}

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

// a horn: a tapering curve out of the medallion (side s = +1 right, -1 left; up = -1 top, +1 bottom)
float horn(vec2 p, vec2 g, float s, float up) {
    float d = 1e5;
    vec2 prev = g + vec2(s * 0.04, up * 0.075);
    for (int i = 1; i <= 12; i++) {
        float t = float(i) / 12.0;
        vec2 c = g + vec2(s * (0.04 + 0.33 * t), up * (0.075 + 0.21 * pow(t, 1.5) - 0.06 * pow(t, 4.0)));
        // distance to the segment prev..c, thickness tapering along the horn
        vec2 pa = p - prev, ba = c - prev;
        float hseg = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
        float r = mix(0.03, 0.01, (float(i) - 1.0 + hseg) / 12.0);
        d = min(d, length(pa - ba * hseg) - r);
        prev = c;
    }
    // a bead on the tip
    vec2 tip = g + vec2(s * 0.37, up * (0.075 + 0.21 - 0.06));
    d = min(d, length(p - tip) - 0.03);
    return d;
}

// a spike pointing out of the medallion
float spike(vec2 p, vec2 g, float s) {
    float x = (p.x - g.x) * s;
    if (x < 0.1) return 1e5;
    float len = 0.36, w = 0.036 * (1.0 - clamp((x - 0.1) / len, 0.0, 1.0));
    return max(abs(p.y - g.y) - w, x - 0.1 - len);
}

// the solid metal of the frame (negative inside)
float frameShape(vec2 p, out float winMain, out float winTop, out float gemD, out vec2 gemC) {
    float mx0 = 0.16 * ASPECT, mx1 = 0.84 * ASPECT, mcy = 0.595, mr = 0.165;
    float tx0 = 0.27 * ASPECT, tx1 = 0.73 * ASPECT, tcy = 0.32, tr = 0.035;
    winMain = capsule(p, mx0, mx1, mcy, mr);
    winTop = capsule(p, tx0, tx1, tcy, tr);
    float d = capsule(p, mx0 - 0.045, mx1 + 0.045, mcy, mr + 0.04);
    d = smin(d, capsule(p, tx0 - 0.03, tx1 + 0.03, tcy, tr + 0.028), 0.02);
    d = min(d, box(p, vec2(ASPECT * 0.5, (tcy + mcy - mr) * 0.5), vec2((tx1 - tx0) * 0.5 - 0.12, (mcy - mr - tcy) * 0.5 + 0.01)));
    // crest on top
    vec2 cq = p - vec2(ASPECT * 0.5, tcy - tr - 0.028);
    float crest = max(-0.095 + 1.4 * abs(cq.x) - cq.y, cq.y);
    d = min(d, crest);
    // the ends: medallions, necks, horns, spikes
    float s = p.x < ASPECT * 0.5 ? -1.0 : 1.0;
    vec2 g = vec2(s > 0.0 ? 0.8703 * ASPECT : (1.0 - 0.8703) * ASPECT, mcy);
    gemC = g;
    float med = length(p - g) - 0.131;
    float neck = box(p, vec2((g.x + (s > 0.0 ? mx1 : mx0)) * 0.5, mcy), vec2(abs(g.x - (s > 0.0 ? mx1 : mx0)) * 0.5, 0.06));
    d = smin(d, min(med, neck), 0.03);
    d = min(d, horn(p, g, s, -1.0));
    d = min(d, horn(p, g, s, 1.0));
    d = min(d, spike(p, g, s));
    gemD = length(p - g) - 0.072;
    return d;
}

vec3 palette(int mode, out vec3 hi) {
    if (mode == 1) { hi = vec3(0.75, 1.0, 0.75); return vec3(0.10, 0.85, 0.30); }
    if (mode == 2) { hi = vec3(1.0, 0.45, 0.42); return vec3(0.80, 0.02, 0.10); }
    if (mode == 3) { hi = vec3(0.95, 1.0, 1.0); return vec3(0.45, 0.80, 1.00); }
    if (mode == 4) { hi = vec3(1.0, 0.97, 0.80); return vec3(1.00, 0.70, 0.20); }
    hi = vec3(0.60, 0.95, 1.0);
    return vec3(0.08, 0.50, 1.00);
}

void main() {
    float keep = texture(Sampler0, vec2(0.5)).a;
    float fill = vertexColor.r, trail = vertexColor.g, flash = vertexColor.b;
    float pk = floor(vertexColor.a * 255.0 + 0.5) - 64.0;
    int mode = int(floor(pk / 32.0));
    float low = mod(pk, 32.0) / 31.0;
    float t = GameTime * 1200.0;
    vec3 hi;
    vec3 base = palette(mode, hi);

    vec2 p = vec2(texCoord0.x * ASPECT, texCoord0.y);
    float aa = fwidth(p.y) * 1.2;

    float winMain, winTop, gemD;
    vec2 gemC;
    float d = frameShape(p, winMain, winTop, gemD, gemC);

    vec4 outc = vec4(0.0);

    // drop shadow under everything
    float sh;
    {
        float wm, wt, gd; vec2 gc;
        float ds = frameShape(p - vec2(0.0, 0.035), wm, wt, gd, gc);
        sh = (1.0 - smoothstep(-0.02, 0.07, ds)) * 0.5;
    }
    outc = vec4(0.0, 0.0, 0.0, sh);

    // ---- the metal
    float metal = 1.0 - smoothstep(-aa, aa, d);
    if (metal > 0.0) {
        // height: bevelled up from every edge (outer edge and the window edges)
        float edgeDist = min(-d, min(winMain > 0.0 ? winMain : 1.0, winTop > 0.0 ? winTop : 1.0));
        edgeDist = min(edgeDist, gemD > 0.0 ? gemD : 1.0);
        float h = smoothstep(0.0, 0.05, edgeDist);
        float hx = dFdx(h), hy = dFdy(h);
        vec3 n = normalize(vec3(-hx / aa * 0.05, -hy / aa * 0.05, 0.35));
        vec3 l = normalize(vec3(-0.45, -0.7, 0.55));
        float diff = clamp(dot(n, l), 0.0, 1.0);
        float spec = pow(clamp(dot(n, normalize(l + vec3(0.0, 0.0, 1.0))), 0.0, 1.0), 40.0);
        // gold along the bevels (the edges), dark iron across the flats
        float gold = 1.0 - smoothstep(0.006, 0.014, edgeDist);
        vec3 iron = mix(vec3(0.05, 0.05, 0.07), vec3(0.34, 0.34, 0.38), 0.15 + 0.85 * diff);
        iron *= 0.9 + 0.1 * fbm(p * vec2(40.0, 4.0));  // brushed
        vec3 au = mix(vec3(0.28, 0.16, 0.04), vec3(1.0, 0.80, 0.38), 0.15 + 0.85 * diff);
        vec3 mc = mix(iron, au, gold) + spec * (0.4 + 0.6 * gold);
        // a slow sheen sweeping across the metal
        float sweep = fract(t * 0.06) * (ASPECT + 2.0) - 1.0;
        mc += vec3(1.0, 0.95, 0.85) * exp(-pow((p.x - sweep - (p.y - 0.5) * 0.6) * 6.0, 2.0)) * 0.22 * (0.4 + gold);
        outc = mix(outc, vec4(mc, 1.0), metal);
    }

    // ---- the gems set in the medallions
    float gem = 1.0 - smoothstep(-aa, aa, gemD);
    if (gem > 0.0) {
        vec2 gq = (p - gemC) / 0.072;
        float z = sqrt(max(0.0, 1.0 - dot(gq, gq)));
        vec3 gn = normalize(vec3(gq, z));
        float gl = clamp(dot(gn, normalize(vec3(-0.4, -0.6, 0.7))), 0.0, 1.0);
        float pulse = 0.85 + 0.15 * sin(t * 2.0) + low * 0.4;
        vec3 gc = base * (0.35 + 0.9 * gl) * pulse + hi * pow(gl, 6.0) * 0.8;
        gc += vec3(1.0) * smoothstep(0.3, 0.0, length(gq - vec2(-0.35, -0.4))) * 0.9;
        outc = mix(outc, vec4(gc, 1.0), gem);
    }

    // ---- the thin track: dark glass (the gold liquid is drawn over it separately)
    float tw = 1.0 - smoothstep(-aa, aa, winTop);
    if (tw > 0.0) {
        vec3 gcol = vec3(0.02, 0.025, 0.045) * (0.8 + 0.6 * smoothstep(0.0, -0.03, winTop));
        outc = mix(outc, vec4(gcol, 1.0), tw);
    }

    // ---- the main track: the elixir
    float mw = 1.0 - smoothstep(-aa, aa, winMain);
    if (mw > 0.0) {
        float x0 = 0.16 * ASPECT, x1 = 0.84 * ASPECT;
        float u = (p.x - x0) / (x1 - x0);
        float v = (p.y - (0.595 - 0.165)) / 0.33;
        vec3 col = vec3(0.018, 0.024, 0.045) + base * 0.04;
        col += vec3(0.05, 0.07, 0.11) * smoothstep(0.35, 0.0, abs(v - 0.25)) * (0.6 + 0.4 * sin(p.x * 3.0 - t * 0.8));
        float wob = 0.006 * sin(v * 14.0 + t * 7.0) + 0.004 * sin(v * 31.0 - t * 11.0);
        float edge = fill + wob * step(0.002, fill) * step(fill, 0.998);
        if (u > edge && u < trail) {
            float s = 0.55 + 0.25 * sin(u * 40.0 - t * 9.0);
            col = mix(col, mix(hi, vec3(1.0), 0.5), s * 0.75);
        }
        if (u < edge) {
            vec2 lp = vec2(u * 13.2, v);
            vec2 fp = vec2(lp.x * 1.4 - t * 0.9, v * 2.6 + t * 0.15);
            float nz = fbm(fp + fbm(fp * 1.7 + t * 0.2));
            float body = 0.55 + 0.45 * smoothstep(1.0, 0.25, abs(v - 0.45) * 2.0);
            vec3 liquid = mix(base * 0.55, base, nz) * body;
            liquid = mix(liquid, hi, smoothstep(0.62, 0.9, nz) * 0.55);
            float streak = pow(max(0.0, sin(lp.x * 1.3 - t * 4.0 + v * 2.0)), 18.0) * smoothstep(0.9, 0.3, abs(v - 0.5) * 2.0);
            liquid += hi * streak * 0.6;
            vec2 bc = vec2(lp.x * 3.0, v * 1.5 + t * 0.6);
            vec2 cell = floor(bc), f = fract(bc) - 0.5;
            float hh = hash(cell);
            if (hh > 0.72) {
                vec2 o = vec2(hash(cell + 3.1) - 0.5, hash(cell + 7.7) - 0.5) * 0.5;
                float br = 0.07 + 0.08 * hash(cell + 1.3);
                float bd = length((f - o) * vec2(1.0, 2.0));
                liquid += hi * (smoothstep(br, br * 0.4, bd) * 0.5);
            }
            float m = smoothstep(0.035, 0.0, edge - u);
            liquid = mix(liquid, hi * 1.25, m * 0.85);
            liquid *= 1.0 + low * 0.35;
            col = liquid;
        } else {
            col += base * smoothstep(0.08, 0.0, u - edge) * step(0.002, fill) * 0.6;
        }
        col = mix(col, hi * 1.2 + 0.2, flash * 0.6 * step(u, max(edge, trail)));
        // glass divisions, the glass reflection along the top, light on the bottom lip, shadow round the rim
        float seg = fract(u * 14.0);
        float line = smoothstep(0.03, 0.0, min(seg, 1.0 - seg));
        col = mix(col, col * 0.4, line * 0.7);
        col += vec3(1.0) * smoothstep(0.1, 0.0, abs(v - 0.2)) * 0.2;
        col += hi * smoothstep(0.1, 0.0, abs(v - 0.86)) * 0.1;
        col *= mix(0.5, 1.0, smoothstep(0.0, -0.05, winMain));
        outc = mix(outc, vec4(col, 1.0), mw);
    }

    if (outc.a <= 0.003) discard;
    fragColor = vec4(outc.rgb, outc.a * keep) * ColorModulator;
}
