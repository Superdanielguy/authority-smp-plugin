package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import static dev.authoritysmp.mod.fx.Effects.*;

/**
 * The Spirit World's visuals.
 * <ul>
 * <li>36 rift: a tear in the air facing you, a void-black core inside a rotating ring of light, sparks spiralling in,
 * arcs of energy cracking off the rim, shards orbiting it, a pulsing flare and a swirl of dust at its foot; your
 * screen trembles and tints as you get close. Collapsing rifts implode; new ones burst open.</li>
 * <li>37 guiding orb: a glowing orb in your authority's colour drifting onward, leaving a trail.</li>
 * <li>38 state: entering the Spirit World (a white flash; from then on a soft white glow at the edges of the screen and
 * motes of light drifting all round you), leaving it, or an offering accepted (a burst in your colour).</li>
 * </ul>
 */
final class Spirit {
    private Spirit() {}

    static final Map<Integer, Rift> RIFTS = new HashMap<>();
    static boolean inside;
    static int authRgb = 0xBFE8FF;
    static int age;

    static float rr(int rgb) { return ((rgb >> 16) & 255) / 255f; }
    static float gg(int rgb) { return ((rgb >> 8) & 255) / 255f; }
    static float bb(int rgb) { return (rgb & 255) / 255f; }

    static void rift(ByteBuffer b) {
        int id = b.getInt();
        Vec3 at = vec(b);
        int rgb = b.getInt();
        boolean exit = b.get() != 0;
        int state = b.get();
        Rift r = RIFTS.get(id);
        if (state == 1) {
            if (r != null) r.collapse = 0;
            return;
        }
        if (r == null || r.done) {
            r = new Rift(id, at, rgb, exit);
            RIFTS.put(id, r);
            ACTIVE.add(r);
            if (state == 2) r.opening = 0;
        }
        r.keep = 30;
    }

    static void orb(ByteBuffer b) {
        Vec3 at = vec(b);
        int rgb = b.getInt();
        Vec3 v = new Vec3(b.getFloat(), b.getFloat(), b.getFloat());
        int life = b.getInt();
        ACTIVE.add(new Orb(at, v, rgb, life));
    }

    static void state(ByteBuffer b) {
        int s = b.get();
        authRgb = b.getInt();
        if (s == 1) {
            inside = true;
            ScreenFx.flash(1f, 0xFFFFFF);
        } else if (s == 0) {
            inside = false;
            ScreenFx.flash(0.8f, 0xFFFFFF);
        } else if (s == 2) {
            ScreenFx.flash(0.55f, authRgb);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                Vec3 c = mc.player.position().add(0, 1, 0);
                for (int i = 0; i < 70; i++) {
                    Vec3 v = new Vec3(r(-1, 1), r(-0.4, 1.2), r(-1, 1)).normalize().scale(r(0.1, 0.45));
                    FxParticle q = p(i % 3 == 0 ? "spark" : "glow", c, v);
                    if (q != null) q.color(rr(authRgb), gg(authRgb), bb(authRgb)).size((float) r(0.15, 0.4), 0f).fade(1f, 0f).life((int) r(20, 40)).drag(0.9f);
                }
            }
        }
    }

    /** every tick: the Spirit World's air */
    static void tick(Minecraft mc) {
        if (mc.level == null) { inside = false; RIFTS.clear(); return; }
        if (mc.isPaused()) return;
        age++;
        if (!inside || mc.player == null) return;
        ScreenFx.holdVignette(0.28f, 0xFFFFFF);
        Vec3 c = mc.player.position();
        for (int i = 0; i < 5; i++) {
            Vec3 at = c.add(r(-14, 14), r(-1, 7), r(-14, 14));
            FxParticle q = p("glow", at, new Vec3(r(-0.01, 0.01), r(0.005, 0.02), r(-0.01, 0.01)));
            if (q != null) {
                boolean tint = rnd().nextInt(5) == 0;
                q.color(tint ? rr(authRgb) : 1f, tint ? gg(authRgb) : 1f, tint ? bb(authRgb) : 1f).size(0f, (float) r(0.08, 0.22)).fade(0.9f, 0f).life((int) r(40, 80));
            }
        }
        if (age % 6 == 0) {
            Vec3 at = c.add(r(-20, 20), r(2, 10), r(-20, 20));
            FxParticle q = p("glow", at);
            if (q != null) q.color(1f, 1f, 1f).size((float) r(1.5, 3), 0f).fade(0.18f, 0f).life((int) r(40, 70));
        }
    }

    // ------------------------------------------------------------------ the rift

    static final class Rift implements Effect {
        final int id;
        final Vec3 at;
        final int rgb;
        final boolean exit;
        int keep = 30, t, opening = -1, collapse = -1;
        boolean done;

        Rift(int id, Vec3 at, int rgb, boolean exit) { this.id = id; this.at = at; this.rgb = rgb; this.exit = exit; }

        @Override
        public boolean tick(ClientLevel level) {
            t++;
            if (collapse < 0 && --keep < 0) collapse = 0;
            if (collapse >= 0 && ++collapse > 14) {
                implode();
                done = true;
                RIFTS.remove(id);
                return false;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return true;
            Vec3 eye = mc.player.getEyePosition();
            double dist = eye.distanceTo(at);
            if (dist > 96) return true;
            // the rift's plane faces you (turning only about the vertical)
            double nx = eye.x - at.x, nz = eye.z - at.z, nl = Math.max(1e-4, Math.hypot(nx, nz));
            nx /= nl; nz /= nl;
            Vec3 right = new Vec3(-nz, 0, nx), up = new Vec3(0, 1, 0), toward = new Vec3(nx, 0, nz);
            double grow = opening >= 0 ? Math.min(1, (opening++) / 16.0) : 1;
            double shrink = collapse >= 0 ? 1 - collapse / 14.0 : 1;
            double s = grow * shrink;
            double W = 1.05 * s, H = 1.9 * s;
            float cr = rr(rgb), cg = gg(rgb), cb = bb(rgb);
            double spin = t * 0.07;
            // the void at its heart
            for (int i = 0; i < 2; i++) {
                FxParticle core = p("core", at.add(toward.scale(-0.05)).add(right.scale(r(-0.25, 0.25) * W)).add(up.scale(r(-0.5, 0.5) * H)));
                if (core != null) core.color(0.03f, 0.0f, 0.06f).size((float) (1.5 * s), (float) (1.2 * s)).fade(0.9f, 0.6f).life(4).unlit();
            }
            FxParticle deep = p("glow", at.add(toward.scale(-0.08)));
            if (deep != null) deep.color(cr * 0.5f, cg * 0.3f, cb * 0.7f).size((float) (2.4 * s), (float) (2.0 * s)).fade(0.35f, 0f).life(4);
            // the ring of light, two counter-rotating bands
            for (int band = 0; band < 2; band++) {
                int n = 18;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n + (band == 0 ? spin : -spin * 1.4);
                    double wob = 1 + 0.06 * Math.sin(t * 0.3 + i * 1.7) + band * 0.12;
                    Vec3 q = at.add(right.scale(Math.cos(a) * W * wob)).add(up.scale(Math.sin(a) * H * wob));
                    FxParticle g = p(band == 0 ? "glow" : "spark", q);
                    if (g != null) {
                        float w = band == 0 ? 1f : 0.65f;
                        g.color(Math.min(1, cr * w + 0.35f), Math.min(1, cg * w + 0.35f), Math.min(1, cb * w + 0.35f)).size((float) ((band == 0 ? 0.34 : 0.18) * s), 0.02f).fade(1f, 0f).life(5);
                    }
                }
            }
            // sparks spiralling into the core
            for (int i = 0; i < 6; i++) {
                double a = r(0, Math.PI * 2);
                Vec3 q = at.add(right.scale(Math.cos(a) * W * 1.25)).add(up.scale(Math.sin(a) * H * 1.15));
                Vec3 in = at.subtract(q).scale(0.09).add(right.scale(Math.sin(a) * 0.05)).add(up.scale(-Math.cos(a) * 0.05));
                FxParticle g = p("spark", q, in);
                if (g != null) g.color(cr, cg, cb).size((float) (0.14 * s), 0.01f).fade(1f, 0.2f).life(11);
            }
            // energy arcs cracking off the rim
            if (t % 7 == 0) arc(right, up, toward, W, H, cr, cg, cb);
            // shards orbiting slowly
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + t * 0.025;
                double rad = 2.1 * s + 0.2 * Math.sin(t * 0.05 + i);
                Vec3 q = at.add(Math.cos(a) * rad, Math.sin(t * 0.04 + i * 2) * 1.1, Math.sin(a) * rad);
                FxParticle g = p("spark", q);
                if (g != null) g.color(1f, 1f, 1f).size((float) (0.12 * s), 0.05f).fade(0.9f, 0f).life(3);
            }
            // a pulsing flare
            if (t % 16 == 0) {
                FxParticle f = p("glow", at);
                if (f != null) f.color(cr, cg, cb).size((float) (4.5 * s), (float) (2.5 * s)).fade(0.45f, 0f).life(14);
            }
            // dust swirling round its foot, drawn up into it
            Vec3 foot = at.add(0, -2.0, 0);
            for (int i = 0; i < 3; i++) {
                double a = r(0, Math.PI * 2), rad = r(1.2, 2.8) * s;
                Vec3 q = foot.add(Math.cos(a) * rad, 0.1, Math.sin(a) * rad);
                Vec3 v = new Vec3(-Math.sin(a) * 0.08 - Math.cos(a) * 0.03, 0.05, Math.cos(a) * 0.08 - Math.sin(a) * 0.03);
                FxParticle g = p("smoke", q, v);
                if (g != null) g.color(0.75f + cr * 0.25f, 0.75f + cg * 0.25f, 0.8f + cb * 0.2f).size(0.3f, 0.7f).fade(0.35f, 0f).life(30).unlit();
            }
            // close up: the world trembles and tints
            if (dist < 7) {
                float k = (float) (1 - dist / 7);
                ScreenFx.holdVignette(0.25f + 0.45f * k, rgb);
                ScreenFx.addShake(0.25f * k);
            }
            return true;
        }

        void arc(Vec3 right, Vec3 up, Vec3 toward, double W, double H, float cr, float cg, float cb) {
            double a = r(0, Math.PI * 2);
            Vec3 p0 = at.add(right.scale(Math.cos(a) * W)).add(up.scale(Math.sin(a) * H));
            Vec3 dir = p0.subtract(at).normalize();
            Vec3 cur = p0;
            for (int k = 0; k < 9; k++) {
                Vec3 next = cur.add(dir.scale(r(0.15, 0.35))).add(r(-0.18, 0.18), r(-0.18, 0.18), r(-0.18, 0.18));
                for (int j = 0; j < 3; j++) {
                    Vec3 q = cur.add(next.subtract(cur).scale(j / 3.0));
                    FxParticle g = p("spark", q);
                    if (g != null) g.color(Math.min(1, cr + 0.5f), Math.min(1, cg + 0.5f), Math.min(1, cb + 0.5f)).size(0.09f, 0.02f).fade(1f, 0f).life(4);
                }
                cur = next;
            }
        }

        /** a closing rift folds in on itself and pops */
        void implode() {
            for (int i = 0; i < 40; i++) {
                Vec3 v = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(0.1, 0.35));
                FxParticle g = p(i % 2 == 0 ? "glow" : "spark", at, v);
                if (g != null) g.color(rr(rgb), gg(rgb), bb(rgb)).size((float) r(0.15, 0.35), 0f).fade(1f, 0f).life((int) r(10, 22)).drag(0.88f);
            }
            FxParticle f = p("glow", at);
            if (f != null) f.color(1f, 1f, 1f).size(4f, 0f).fade(0.8f, 0f).life(10);
        }
    }

    // ------------------------------------------------------------------ the guiding orb

    static final class Orb implements Effect {
        Vec3 at;
        final Vec3 v;
        final int rgb, life;
        int t;

        Orb(Vec3 at, Vec3 v, int rgb, int life) { this.at = at; this.v = v; this.rgb = rgb; this.life = life; }

        @Override
        public boolean tick(ClientLevel level) {
            if (++t > life) return false;
            at = at.add(v).add(0, Math.sin(t * 0.25) * 0.01, 0);
            double in = Math.min(1, t / 8.0), out = Math.min(1, (life - t) / 10.0);
            float a = (float) (in * out);
            float cr = rr(rgb), cg = gg(rgb), cb = bb(rgb);
            float pulse = (float) (1 + 0.18 * Math.sin(t * 0.4));
            FxParticle core = p("glow", at);
            if (core != null) core.color(Math.min(1, cr + 0.6f), Math.min(1, cg + 0.6f), Math.min(1, cb + 0.6f)).size(0.32f * pulse, 0.3f * pulse).fade(a, a * 0.8f).life(2);
            FxParticle halo = p("glow", at);
            if (halo != null) halo.color(cr, cg, cb).size(1.1f * pulse, 1.0f * pulse).fade(0.45f * a, 0.3f * a).life(2);
            if (t % 2 == 0) {
                FxParticle tr = p("spark", at.add(r(-0.1, 0.1), r(-0.1, 0.1), r(-0.1, 0.1)), new Vec3(r(-0.01, 0.01), -0.01, r(-0.01, 0.01)));
                if (tr != null) tr.color(cr, cg, cb).size(0.1f, 0f).fade(0.8f * a, 0f).life(18);
            }
            return true;
        }
    }
}
