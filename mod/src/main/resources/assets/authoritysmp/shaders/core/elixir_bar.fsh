#version 330

// The whole elixir bar in the VV style, drawn live: antique silver with gold accents, carved baroque scrollwork at
// both ends (C-scrolls, acanthus leaves, small curls, beads), studs along an engraved rim, a thin track on top and a
// deep track of glass capsule cells with the elixir flowing inside them.
// The quad covers the whole bar; texCoord0 runs 0..1 across it (aspect 6.4 : 1).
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
const float PI = 3.14159265;
// the main track and the thin track (in bar units: x 0..6.4, y 0..1)
const float MX0 = 1.12, MX1 = 5.28, MCY = 0.61, MR = 0.14;
const float TX0 = 1.504, TX1 = 4.896, TCY = 0.37, TR = 0.035;
const int CELLS = 14;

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

float capsule(vec2 p, float x0, float x1, float cy, float r) {
    vec2 q = vec2(clamp(p.x, x0 + r, x1 - r), cy);
    return length(p - q) - r;
}

float box(vec2 p, vec2 c, vec2 h, float r) {
    vec2 d = abs(p - c) - h + r;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - r;
}

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

// a scroll curl: a spiral arm winding inwards round c, from radius r0 down to r1 over `turns`, its width tapering
// from w0 to w1; dir = +1 / -1 for the winding, a0 = the angle where it starts
float curl(vec2 p, vec2 c, float r0, float r1, float turns, float a0, float dir, float w0, float w1) {
    vec2 q = p - c;
    float ang = atan(q.y, q.x) * dir;
    float r = length(q);
    float best = 1e5;
    float total = turns * 2.0 * PI;
    for (int k = 0; k < 3; k++) {
        float th = mod(ang - a0 * dir, 2.0 * PI) + float(k) * 2.0 * PI;
        if (th > total) continue;
        float f = th / total;
        float rr = mix(r0, r1, f);
        float w = mix(w0, w1, f);
        best = min(best, abs(r - rr) - w);
    }
    // a bead at the eye of the curl
    float ea = (a0 + total) * dir;
    vec2 eye = c + vec2(cos(ea), sin(ea)) * r1;
    best = min(best, length(p - eye) - w1 * 1.7);
    return best;
}

// an acanthus leaf: a curving tapered blade from b in direction ang, bending by `bend`, with lobes on one edge
float leaf(vec2 p, vec2 b, float ang, float len, float w, float bend) {
    float best = 1e5;
    vec2 prev = b;
    for (int i = 1; i <= 8; i++) {
        float t = float(i) / 8.0;
        float a = ang + bend * t;
        vec2 c = prev + vec2(cos(a), sin(a)) * len / 8.0;
        vec2 pa = p - prev, ba = c - prev;
        float hseg = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
        float tt = (float(i) - 1.0 + hseg) / 8.0;
        float lobe = 1.0 + 0.35 * abs(sin(tt * PI * 3.0)) * (1.0 - tt);
        float ww = w * sin(PI * min(1.0, tt * 1.05 + 0.04)) * lobe;
        best = min(best, length(pa - ba * hseg) - ww);
        prev = c;
    }
    return best;
}

float spike(vec2 q, float len, float w) {
    if (q.x < 0.0) return 1e5;
    return max(abs(q.y) - w * (1.0 - clamp(q.x / len, 0.0, 1.0)), q.x - len);
}

// one end's ornament in local coords (x outwards from the bar's end, y down from its middle); also returns the gold
float ornament(vec2 q, out float goldPart) {
    float d = 1e5;
    goldPart = 1e5;
    // the end shield joining the bar
    d = min(d, box(q, vec2(0.04, 0.0), vec2(0.08, 0.24), 0.06));
    // big C-scrolls above and below, curling back over the bar
    for (int s = -1; s <= 1; s += 2) {
        float sy = float(s);
        d = smin(d, curl(q, vec2(0.25, 0.22 * sy), 0.17, 0.035, 1.25, sy > 0.0 ? 4.4 : 1.9, -sy, 0.042, 0.011), 0.02);
        // a smaller curl tucked inside the shield
        d = min(d, curl(q, vec2(0.06, 0.13 * sy), 0.075, 0.02, 1.1, sy > 0.0 ? 3.4 : 2.9, sy, 0.022, 0.008));
        // acanthus leaves fanning out
        d = min(d, leaf(q, vec2(0.12, 0.05 * sy), 0.18 * sy, 0.55, 0.055, 0.55 * sy));
        d = min(d, leaf(q, vec2(0.14, 0.08 * sy), 0.62 * sy, 0.38, 0.045, 0.8 * sy));
        d = min(d, leaf(q, vec2(0.10, 0.03 * sy), -0.06 * sy, 0.47, 0.035, 0.25 * sy));
        // gold beads along the shield
        for (int j = 0; j < 4; j++) {
            float r = 0.026 - float(j) * 0.004;
            goldPart = min(goldPart, length(q - vec2(-0.02 + float(j) * 0.06, (0.29 + float(j) * 0.012) * sy)) - r);
        }
    }
    // a spike straight out, with a gold vein
    d = min(d, spike(q - vec2(0.18, 0.0), 0.62, 0.035));
    goldPart = min(goldPart, spike(q - vec2(0.2, 0.0), 0.4, 0.01));
    // a gold boss on the shield
    goldPart = min(goldPart, length(q - vec2(0.04, 0.0)) - 0.05);
    return min(d, goldPart);
}

vec3 palette(int mode, out vec3 hi) {
    if (mode == 1) { hi = vec3(0.80, 1.0, 0.80); return vec3(0.15, 0.85, 0.35); }
    if (mode == 2) { hi = vec3(1.0, 0.55, 0.50); return vec3(0.85, 0.05, 0.12); }
    if (mode == 3) { hi = vec3(0.97, 1.0, 1.0); return vec3(0.55, 0.85, 1.00); }
    if (mode == 4) { hi = vec3(1.0, 0.97, 0.82); return vec3(1.00, 0.72, 0.25); }
    hi = vec3(0.75, 0.95, 1.0);
    return vec3(0.20, 0.62, 1.00);
}

// the metal's shape: the plate round both tracks plus the two ornaments
float shape(vec2 p, out float gold, out float wm, out float wt) {
    wm = capsule(p, MX0, MX1, MCY, MR);
    wt = capsule(p, TX0, TX1, TCY, TR);
    float d = box(p, vec2(ASPECT * 0.5, (TCY - TR - 0.05 + MCY + MR + 0.045) * 0.5), vec2((MX1 - MX0) * 0.5 + 0.035, (MCY + MR + 0.045 - (TCY - TR - 0.05)) * 0.5), 0.05);
    // a crest on top and a point below, in the middle
    vec2 cq = p - vec2(ASPECT * 0.5, TCY - TR - 0.05);
    float crest = max(-0.11 + 1.6 * abs(cq.x) - cq.y, cq.y);
    vec2 bq = p - vec2(ASPECT * 0.5, MCY + MR + 0.045);
    float point = max(abs(bq.x) * 1.8 + bq.y - 0.07, -bq.y);
    gold = point;  // (no crest on top: the elixir count sits there)
    gold = min(gold, max(abs(p.y - (TCY - TR - 0.05) - 0.012) - 0.004, abs(p.x - ASPECT * 0.5) - 2.0));
    float side = p.x < ASPECT * 0.5 ? -1.0 : 1.0;
    vec2 q = vec2((side > 0.0 ? p.x - MX1 : MX0 - p.x) - 0.02, p.y - (TCY + MCY) * 0.5);
    float og;
    float o = ornament(q, og);
    gold = min(gold, og);
    // studs along the top and bottom edges of the plate
    float sx = fract((p.x - MX0) / 0.18 + 0.5) - 0.5;
    if (p.x > MX0 + 0.05 && p.x < MX1 - 0.05) {
        float st = min(length(vec2(sx * 0.18, p.y - (MCY + MR + 0.022))), length(vec2(sx * 0.18, p.y - (TCY - TR - 0.026))));
        gold = min(gold, st - 0.011);
    }
    return min(min(d, o), gold);
}

// how high the metal stands at p (rounded off every edge; gold parts proud), and whether it's gold
float heightAt(vec2 p, out float isGold, out float edgeOut) {
    float gold, wm, wt;
    float d = shape(p, gold, wm, wt);
    float edge = -d;
    if (wm > 0.0) edge = min(edge, wm);
    if (wt > 0.0) edge = min(edge, wt);
    edgeOut = edge;
    isGold = 1.0 - smoothstep(-0.003, 0.003, gold);
    float h = sqrt(clamp(edge / 0.03, 0.0, 1.0)) * 0.6 + smoothstep(0.0, 0.08, edge) * 0.4;
    h += isGold * 0.5 * sqrt(clamp(-gold / 0.02, 0.0, 1.0));
    return h;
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
    float aa = max(fwidth(p.y), 0.0015) * 1.1;

    float gold, wm, wt;
    float d = shape(p, gold, wm, wt);

    // shadow under everything
    float gs, wms, wts;
    float ds = shape(p - vec2(0.012, 0.04), gs, wms, wts);
    vec4 outc = vec4(0.0, 0.0, 0.0, (1.0 - smoothstep(-0.02, 0.06, ds)) * 0.55);

    // ---- metal
    float metal = 1.0 - smoothstep(-aa, aa, d);
    if (metal > 0.0) {
        // lighting from the metal's real shape (its height sampled either side), smooth at any size
        float isGold, edge, g1, e1, g2, e2;
        float e = 0.004;
        float h0 = heightAt(p, isGold, edge);
        float hxp = heightAt(p + vec2(e, 0.0), g1, e1);
        float hyp = heightAt(p + vec2(0.0, e), g2, e2);
        vec3 n = normalize(vec3(-(hxp - h0) / e * 0.022, -(hyp - h0) / e * 0.022, 1.0));
        // a faint antique tarnish across the flats
        float tarnish = fbm(p * vec2(9.0, 9.0));
        vec3 l = normalize(vec3(-0.5, -0.75, 0.55));
        float diff = clamp(dot(n, l), 0.0, 1.0);
        float spec = pow(clamp(dot(n, normalize(l + vec3(0.0, 0.0, 1.0))), 0.0, 1.0), 36.0);
        // crevices darken: near the edge but not on the bevel's crest
        float cav = 1.0 - smoothstep(0.0, 0.012, edge);
        vec3 silver = mix(vec3(0.09, 0.09, 0.10), vec3(0.78, 0.76, 0.70), 0.1 + 0.9 * diff) * (0.85 + 0.25 * tarnish);
        vec3 au = mix(vec3(0.25, 0.14, 0.03), vec3(1.0, 0.82, 0.42), 0.12 + 0.88 * diff);
        vec3 mc = mix(silver, au, isGold);
        mc *= 1.0 - cav * 0.55;
        mc += spec * mix(vec3(0.9), vec3(1.0, 0.85, 0.5), isGold);
        // engraved line round the plate, just inside its edge
        float plateEdge = box(p, vec2(ASPECT * 0.5, (TCY - TR - 0.05 + MCY + MR + 0.045) * 0.5), vec2((MX1 - MX0) * 0.5 + 0.035, (MCY + MR + 0.045 - (TCY - TR - 0.05)) * 0.5), 0.05);
        float engr = 1.0 - smoothstep(0.0, 0.004, abs(plateEdge + 0.022));
        mc *= 1.0 - engr * 0.5 * step(MX0, p.x) * step(p.x, MX1);
        // a sheen sweeping across now and then
        float sweep = fract(t * 0.05) * (ASPECT + 3.0) - 1.5;
        mc += vec3(1.0, 0.96, 0.88) * exp(-pow((p.x - sweep - (p.y - 0.5) * 0.8) * 5.0, 2.0)) * 0.25;
        outc = mix(outc, vec4(mc, 1.0), metal);
    }

    // ---- the thin track: dark glass (its gold liquid is drawn over it separately)
    float tw = 1.0 - smoothstep(-aa, aa, wt);
    if (tw > 0.0) {
        vec3 gcol = vec3(0.02, 0.022, 0.035) * (0.7 + 0.8 * smoothstep(0.0, -0.025, wt));
        outc = mix(outc, vec4(gcol, 1.0), tw);
    }

    // ---- the main track: glass capsule cells with the elixir inside
    float mw = 1.0 - smoothstep(-aa, aa, wm);
    if (mw > 0.0) {
        float u = (p.x - MX0) / (MX1 - MX0);
        float v = (p.y - (MCY - MR)) / (2.0 * MR);
        float cellW = (MX1 - MX0) / float(CELLS);
        float ci = floor(u * float(CELLS));
        float cx0 = MX0 + ci * cellW;
        // this cell's capsule (a little inset), the metal ribs between cells
        float cd = capsule(p, cx0 + 0.014, cx0 + cellW - 0.014, MCY, MR - 0.03);
        vec3 rib = vec3(0.07, 0.07, 0.08) + vec3(0.25) * smoothstep(0.02, 0.0, abs(fract(u * float(CELLS)) - 0.5) - 0.47);
        vec3 col = vec3(0.012, 0.016, 0.03);
        float inCell = 1.0 - smoothstep(-aa, aa, cd);
        if (inCell > 0.0) {
            // empty glass
            vec3 glass = vec3(0.03, 0.045, 0.08) + base * 0.05;
            float wob = 0.006 * sin(v * 14.0 + t * 7.0) + 0.004 * sin(v * 31.0 - t * 11.0);
            float edgeU = fill + wob * step(0.002, fill) * step(fill, 0.998);
            vec3 cc = glass;
            if (u > edgeU && u < trail) cc = mix(glass, mix(hi, vec3(1.0), 0.5), 0.55 + 0.2 * sin(u * 40.0 - t * 9.0));
            if (u < edgeU) {
                // elixir swirling inside the glass
                vec2 fp = vec2(u * 18.0 - t * 0.9, v * 2.6 + t * 0.15);
                float nz = fbm(fp + fbm(fp * 1.7 + t * 0.2));
                vec3 liquid = mix(base * 0.6, base * 1.05, nz);
                liquid = mix(liquid, hi, smoothstep(0.62, 0.9, nz) * 0.5);
                float streak = pow(max(0.0, sin(u * 22.0 - t * 4.0 + v * 2.0)), 16.0);
                liquid += hi * streak * 0.5;
                vec2 bc = vec2(u * 60.0, v * 1.5 + t * 0.7);
                vec2 cell = floor(bc), f = fract(bc) - 0.5;
                if (hash(cell) > 0.75) {
                    vec2 o = vec2(hash(cell + 3.1) - 0.5, hash(cell + 7.7) - 0.5) * 0.5;
                    liquid += hi * smoothstep(0.12, 0.03, length((f - o) * vec2(1.0, 2.0))) * 0.5;
                }
                liquid = mix(liquid, hi * 1.25, smoothstep(0.03, 0.0, edgeU - u) * 0.85);
                liquid *= 1.0 + low * 0.35;
                cc = liquid;
            } else {
                cc += base * smoothstep(0.06, 0.0, u - edgeU) * step(0.002, fill) * 0.7;
            }
            cc = mix(cc, hi * 1.2 + 0.2, flash * 0.55 * step(u, max(edgeU, trail)));
            // the capsule's glass: shade towards its rim, a bright streak along its top, a glint, light on the lip
            float rimShade = smoothstep(0.0, -0.035, cd);
            cc *= mix(0.45, 1.0, rimShade);
            float vy = (p.y - (MCY - MR + 0.03)) / (2.0 * (MR - 0.03));
            cc += vec3(1.0) * smoothstep(0.09, 0.0, abs(vy - 0.2)) * 0.45 * rimShade;
            cc += vec3(1.0) * smoothstep(0.06, 0.0, length(vec2((p.x - cx0 - cellW * 0.25) * 2.5, vy - 0.3))) * 0.35;
            cc += hi * smoothstep(0.08, 0.0, abs(vy - 0.86)) * 0.18;
            col = mix(rib, cc, inCell);
        } else {
            col = rib;
        }
        col *= mix(0.4, 1.0, smoothstep(0.0, -0.03, wm));
        outc = mix(outc, vec4(col, 1.0), mw);
    }

    if (outc.a <= 0.003) discard;
    fragColor = vec4(outc.rgb, outc.a * keep) * ColorModulator;
}
