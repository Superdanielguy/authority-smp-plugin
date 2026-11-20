#version 330

// The elixir bar, VV style, drawn live: a thin bevelled silver frame round a thin top track and a row of clean
// segmented cells, tall silver flame scrollwork with dark outlines at both ends, a small ornament on top in the middle
// and a filigree pendant under it. The quad covers the whole bar (aspect 6.4 : 1); texCoord0 runs 0..1 across it.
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
// the body (frame) and its two tracks, in bar units (x 0..6.4, y 0..1)
const float BX0 = 0.88, BX1 = 5.52;
const float TY0 = 0.395, TY1 = 0.455;      // thin top track
const float MY0 = 0.49, MY1 = 0.70;        // the cells
const float TX0 = 1.65, TX1 = 4.75;        // the top track is shorter than the cells
const int CELLS = 16;

float box(vec2 p, vec2 c, vec2 h, float r) {
    vec2 d = abs(p - c) - h + r;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - r;
}

// a tapered curving stroke (a flame tongue / leaf / horn) from b, heading `ang`, bending by `bend`
float tongue(vec2 p, vec2 b, float ang, float len, float w, float bend) {
    float best = 1e5;
    vec2 prev = b;
    for (int i = 1; i <= 7; i++) {
        float t = float(i) / 7.0;
        float a = ang + bend * t * t;
        vec2 c = prev + vec2(cos(a), sin(a)) * len / 7.0;
        vec2 pa = p - prev, ba = c - prev;
        float hs = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
        float tt = (float(i) - 1.0 + hs) / 7.0;
        best = min(best, length(pa - ba * hs) - w * (1.0 - tt * 0.92));
        prev = c;
    }
    return best;
}

// a scroll curl
float curl(vec2 p, vec2 c, float r0, float turns, float a0, float dir, float w) {
    vec2 q = p - c;
    float ang = atan(q.y, q.x) * dir;
    float r = length(q);
    float best = 1e5;
    float total = turns * 2.0 * PI;
    for (int k = 0; k < 3; k++) {
        float th = mod(ang - a0 * dir, 2.0 * PI) + float(k) * 2.0 * PI;
        if (th > total) continue;
        float f = th / total;
        best = min(best, abs(r - r0 * (1.0 - 0.8 * f)) - w * (1.0 - 0.6 * f));
    }
    return best;
}

// one end's scrollwork (x outwards from the frame's end, y from the bar's middle, up negative)
float endPiece(vec2 q) {
    float d = 1e5;
    // the end cap hugging the frame
    d = min(d, box(q, vec2(0.02, 0.0), vec2(0.06, 0.2), 0.05));
    // flame tongues rising up and out (VV's tall silver flames)
    d = min(d, tongue(q, vec2(0.02, -0.14), -1.35, 0.42, 0.05, -0.9));
    d = min(d, tongue(q, vec2(0.07, -0.1), -0.95, 0.36, 0.042, -0.7));
    d = min(d, tongue(q, vec2(0.10, -0.05), -0.45, 0.32, 0.036, -0.9));
    d = min(d, tongue(q, vec2(-0.04, -0.15), -1.9, 0.22, 0.03, 0.8));
    // and smaller ones curling down and out
    d = min(d, tongue(q, vec2(0.05, 0.12), 0.9, 0.3, 0.04, 0.9));
    d = min(d, tongue(q, vec2(0.10, 0.06), 0.35, 0.26, 0.032, 0.8));
    d = min(d, tongue(q, vec2(-0.02, 0.15), 1.6, 0.18, 0.028, -0.7));
    // scroll curls on the cap
    d = min(d, curl(q, vec2(0.13, -0.08), 0.07, 1.1, 2.6, 1.0, 0.018));
    d = min(d, curl(q, vec2(0.13, 0.09), 0.06, 1.1, 3.6, -1.0, 0.016));
    // finer tendrils and small curls tucked between the flames
    d = min(d, tongue(q, vec2(0.05, -0.12), -1.15, 0.2, 0.016, 1.1));
    d = min(d, tongue(q, vec2(0.11, -0.07), -0.7, 0.17, 0.014, 1.0));
    d = min(d, tongue(q, vec2(0.09, 0.09), 0.62, 0.16, 0.014, -1.0));
    d = min(d, curl(q, vec2(0.24, -0.2), 0.035, 1.2, 1.2, 1.0, 0.01));
    d = min(d, curl(q, vec2(0.22, 0.17), 0.03, 1.2, 4.6, -1.0, 0.009));
    d = min(d, curl(q, vec2(-0.02, -0.27), 0.028, 1.2, 0.4, -1.0, 0.008));
    // beads on the cap
    d = min(d, length(q - vec2(0.02, -0.17)) - 0.016);
    d = min(d, length(q - vec2(0.02, 0.17)) - 0.016);
    return d;
}

// the small ornament on top in the middle
float crest(vec2 p) {
    vec2 q = p - vec2(ASPECT * 0.5, TY0 - 0.035);
    float d = length(q * vec2(1.0, 1.15)) - 0.045;
    d = min(d, curl(p, vec2(ASPECT * 0.5 - 0.1, TY0 - 0.035), 0.045, 1.0, 0.0, -1.0, 0.012));
    d = min(d, curl(p, vec2(ASPECT * 0.5 + 0.1, TY0 - 0.035), 0.045, 1.0, PI, 1.0, 0.012));
    return d;
}

// the filigree pendant under the middle
float pendant(vec2 p) {
    vec2 q = p - vec2(ASPECT * 0.5, MY1 + 0.03);
    float d = max(abs(q.x) * 1.5 + q.y - 0.11, -q.y);
    d = min(d, curl(p, vec2(ASPECT * 0.5 - 0.13, MY1 + 0.06), 0.05, 1.1, PI * 1.5, 1.0, 0.013));
    d = min(d, curl(p, vec2(ASPECT * 0.5 + 0.13, MY1 + 0.06), 0.05, 1.1, PI * 1.5, -1.0, 0.013));
    d = min(d, tongue(p, vec2(ASPECT * 0.5 - 0.04, MY1 + 0.03), PI - 0.3, 0.3, 0.018, -0.6));
    d = min(d, tongue(p, vec2(ASPECT * 0.5 + 0.04, MY1 + 0.03), 0.3, 0.3, 0.018, 0.6));
    return d;
}

// all the silver (negative inside); the frame is a thin rim round the tracks
float silverShape(vec2 p, out float inner) {
    vec2 c = vec2((BX0 + BX1) * 0.5, (TY0 + MY1) * 0.5);
    vec2 hb = vec2((BX1 - BX0) * 0.5, (MY1 - TY0) * 0.5 + 0.03);
    float outer = box(p, c, hb, 0.05);
    inner = box(p, c, hb - vec2(0.028), 0.032);
    float rim = max(outer, -inner);
    // the divider between the thin track and the cells
    rim = min(rim, box(p, vec2(c.x, (TY1 + MY0) * 0.5), vec2(hb.x - 0.02, 0.008), 0.0));
    float d = rim;
    // rivets along the rim, top and bottom
    for (int i = 0; i < 6; i++) {
        float rx = mix(BX0 + 0.12, BX1 - 0.12, float(i) / 5.0);
        if (abs(rx - ASPECT * 0.5) < 0.3) continue;
        d = min(d, length(p - vec2(rx, c.y - hb.y + 0.014)) - 0.016);
        d = min(d, length(p - vec2(rx, c.y + hb.y - 0.014)) - 0.016);
    }
    float side = p.x < ASPECT * 0.5 ? -1.0 : 1.0;
    vec2 q = vec2(side > 0.0 ? p.x - BX1 : BX0 - p.x, p.y - c.y);
    d = min(d, endPiece(q));
    d = min(d, crest(p));
    d = min(d, pendant(p));
    return d;
}

vec3 palette(int mode, out vec3 hi, out vec3 lo) {
    if (mode == 1) { hi = vec3(0.65, 1.0, 0.6); lo = vec3(0.05, 0.40, 0.10); return vec3(0.25, 0.85, 0.30); }
    if (mode == 2) { hi = vec3(1.0, 0.55, 0.45); lo = vec3(0.45, 0.02, 0.04); return vec3(0.88, 0.16, 0.14); }
    if (mode == 3) { hi = vec3(0.95, 1.0, 1.0); lo = vec3(0.35, 0.55, 0.75); return vec3(0.72, 0.88, 1.0); }
    if (mode == 4) { hi = vec3(1.0, 0.95, 0.70); lo = vec3(0.60, 0.38, 0.08); return vec3(1.0, 0.76, 0.30); }
    hi = vec3(0.65, 0.92, 1.0); lo = vec3(0.05, 0.25, 0.60);
    return vec3(0.25, 0.62, 1.0);
}

void main() {
    float keep = texture(Sampler0, vec2(0.5)).a;
    float fill = vertexColor.r, trail = vertexColor.g, flash = vertexColor.b;
    float pk = floor(vertexColor.a * 255.0 + 0.5) - 64.0;
    int mode = int(floor(pk / 32.0));
    float low = mod(pk, 32.0) / 31.0;
    float t = GameTime * 1200.0;
    vec3 hi, lo;
    vec3 base = palette(mode, hi, lo);

    vec2 p = vec2(texCoord0.x * ASPECT, texCoord0.y);
    float aa = max(fwidth(p.y), 0.0015);

    float inner;
    float d = silverShape(p, inner);

    // a soft dark shadow, and a crisp dark outline round all the silver (that's what makes VV's ornaments read)
    float inn2;
    float ds = silverShape(p - vec2(0.01, 0.03), inn2);
    vec4 outc = vec4(0.0, 0.0, 0.0, (1.0 - smoothstep(-0.01, 0.05, ds)) * 0.45);
    float outline = 1.0 - smoothstep(0.012, 0.012 + aa * 1.5, d);
    outc = mix(outc, vec4(0.04, 0.04, 0.05, 1.0), outline * 0.95);

    // the dark inside of the frame (behind the tracks)
    float insideFrame = 1.0 - smoothstep(-aa, aa, inner);
    if (insideFrame > 0.0) outc = mix(outc, vec4(0.07, 0.07, 0.08, 1.0), insideFrame);

    // ---- the cells
    if (p.y > MY0 && p.y < MY1 && p.x > BX0 + 0.04 && p.x < BX1 - 0.04) {
        float x0 = BX0 + 0.045, x1 = BX1 - 0.045;
        float u = (p.x - x0) / (x1 - x0);
        float v = (p.y - MY0) / (MY1 - MY0);
        float cw = (x1 - x0) / float(CELLS);
        float ci = floor(u * float(CELLS));
        vec2 cc = vec2(x0 + (ci + 0.5) * cw, (MY0 + MY1) * 0.5);
        float cd = box(p, cc, vec2(cw * 0.5 - 0.011, (MY1 - MY0) * 0.5 - 0.012), 0.03);
        float inCell = 1.0 - smoothstep(-aa, aa, cd);
        // the cell's own shading: lighter at the top, a bright line under its top edge, darker at the bottom
        float shade = mix(1.15, 0.7, smoothstep(0.1, 1.0, v));
        float topLine = smoothstep(0.16, 0.08, v) * smoothstep(0.0, 0.06, v);
        vec3 empty = vec3(0.17, 0.17, 0.18) * shade + vec3(0.06) * topLine;
        vec3 cellc = empty;
        float edgeU = fill + (0.0025 * sin(v * 9.0 + t * 6.0)) * step(0.002, fill) * step(fill, 0.998);
        if (u < trail && u >= edgeU) cellc = mix(empty, mix(hi, vec3(1.0), 0.4), 0.55 + 0.15 * sin(t * 8.0));
        if (u < edgeU) {
            vec3 f = mix(mix(hi, base, 0.45), base, smoothstep(0.0, 0.3, v));
            f = mix(f, lo, smoothstep(0.55, 1.0, v));
            f += vec3(1.0) * topLine * 0.25;
            f += hi * 0.18 * exp(-pow((u - fract(t * 0.12) * 1.3 + 0.15) * 8.0, 2.0));
            f *= 1.0 + low * 0.3 * (0.5 + 0.5 * sin(t * 7.0));
            f = mix(f, hi * 1.15, smoothstep(0.02, 0.0, edgeU - u) * 0.6);
            cellc = f;
        }
        cellc = mix(cellc, vec3(1.0), flash * 0.45 * step(u, max(edgeU, trail)));
        // a faint bright border just inside each cell, and a dark lip at its bottom
        float border = smoothstep(-0.012, -0.004, cd) * inCell;
        cellc += vec3(0.14) * border * (1.0 - smoothstep(0.5, 1.0, v));
        cellc *= 1.0 - 0.35 * border * smoothstep(0.6, 1.0, v);
        // glass: a soft slanted shine across the top half and a tiny glint in the top-left corner
        float lx = (p.x - cc.x) / cw;
        float shine = smoothstep(0.55, 0.2, v) * smoothstep(0.0, 0.12, v) * (0.5 + 0.5 * smoothstep(0.35, -0.35, lx + v * 0.6));
        cellc = mix(cellc, vec3(1.0), shine * 0.16);
        cellc += vec3(0.5) * exp(-pow(length(vec2(lx + 0.32, (v - 0.2) * 0.5)) * 9.0, 2.0)) * 0.45;
        // the cell being filled glows a little
        float cellU0 = ci / float(CELLS), cellU1 = (ci + 1.0) / float(CELLS);
        if (fill > cellU0 && fill < cellU1) cellc += hi * 0.12 * (0.6 + 0.4 * sin(t * 6.0));
        outc = mix(outc, vec4(cellc, 1.0), inCell);
        // a soft glow of the elixir bleeding into the gaps between filled cells
        if (u < edgeU) outc.rgb += base * 0.12 * (1.0 - inCell) * smoothstep(0.03, 0.0, cd);
    }

    // ---- the thin top track's dark slot (its fill is drawn over it separately)
    float slot = box(p, vec2((TX0 + TX1) * 0.5, (TY0 + TY1) * 0.5), vec2((TX1 - TX0) * 0.5, (TY1 - TY0) * 0.5), 0.02);
    float inSlot = 1.0 - smoothstep(-aa, aa, slot);
    if (inSlot > 0.0) outc = mix(outc, vec4(vec3(0.12, 0.12, 0.13) * mix(1.1, 0.75, (p.y - TY0) / (TY1 - TY0)), 1.0), inSlot);

    // ---- the silver
    float metal = 1.0 - smoothstep(-aa, aa, d);
    if (metal > 0.0) {
        float e = 0.004;
        float in1, in2;
        float dx = silverShape(p + vec2(e, 0.0), in1) - d;
        float dy = silverShape(p + vec2(0.0, e), in2) - d;
        float depth = clamp(-d / 0.025, 0.0, 1.0);
        vec3 n = normalize(vec3(dx / e * (1.0 - depth), dy / e * (1.0 - depth), 0.6 + depth));
        vec3 l = normalize(vec3(-0.45, -0.75, 0.6));
        float diff = clamp(dot(n, l), 0.0, 1.0);
        float spec = pow(clamp(dot(n, normalize(l + vec3(0.0, 0.0, 1.0))), 0.0, 1.0), 30.0);
        vec3 silver = mix(vec3(0.20, 0.20, 0.23), vec3(0.88, 0.87, 0.84), diff) + spec * 0.6;
        // a crisp light edge on the side facing the light and a dark one on the other (bevel)
        float edgeBand = smoothstep(-0.008, -0.002, d);
        float facing = dot(normalize(vec2(dx, dy) + 1e-5), normalize(vec2(-0.45, -0.75)));
        silver = mix(silver, facing > 0.0 ? vec3(0.32, 0.32, 0.36) : vec3(1.0, 0.99, 0.95), edgeBand * abs(facing) * 0.7);
        // an engraved line running inside every part, like carved silver
        float groove = 1.0 - smoothstep(0.0012, 0.0012 + aa, abs(d + 0.013));
        silver = mix(silver, vec3(0.16, 0.16, 0.19), groove * 0.75);
        // and a bright line just inside the groove where the light catches its far wall
        float catchL = 1.0 - smoothstep(0.0008, 0.0008 + aa, abs(d + 0.0165));
        silver += vec3(0.22) * catchL * max(0.0, -facing);
        // fine brushed grain
        silver *= 0.96 + 0.04 * sin(p.x * 420.0 + sin(p.y * 90.0) * 2.0);
        float sweep = fract(t * 0.05) * (ASPECT + 3.0) - 1.5;
        silver += vec3(0.25) * exp(-pow((p.x - sweep - (p.y - 0.5) * 0.8) * 5.0, 2.0));
        outc = mix(outc, vec4(silver, 1.0), metal);
    }

    if (outc.a <= 0.003) discard;
    fragColor = vec4(outc.rgb, outc.a * keep) * ColorModulator;
}
