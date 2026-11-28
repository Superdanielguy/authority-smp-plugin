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
 * <li>36 rift: a round tear of white light (see {@link Rift}).</li>
 * <li>37 guiding orb: a glowing orb in your authority's colour drifting onward, leaving a trail.</li>
 * <li>38 state: entering the Spirit World (a white flash; from then on a soft white glow at the edges of the screen and
 * motes of light drifting all round you), leaving it, or an offering accepted (a burst in your colour).</li>
 * </ul>
 */
public final class Spirit {
    private Spirit() {}

    static final Map<Integer, Rift> RIFTS = new HashMap<>();
    static boolean inside, astral;
    static int authRgb = 0xBFE8FF;
    static int age;
    static boolean hidCoords;

    static float rr(int rgb) { return ((rgb >> 16) & 255) / 255f; }
    static float gg(int rgb) { return ((rgb >> 8) & 255) / 255f; }
    static float bb(int rgb) { return (rgb & 255) / 255f; }

    static void rift(ByteBuffer b) {
        int id = b.getInt();
        Vec3 at = vec(b);
        int rgb = b.getInt();
        int style = b.get();
        boolean exit = style == 1;
        int state = b.get();
        Rift r = RIFTS.get(id);
        if (state == 1) {
            if (r != null) r.collapse = 0;
            return;
        }
        if (r == null || r.done) {
            r = new Rift(id, at, rgb, exit);
            r.style = style;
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
            astral = false;
            ScreenFx.flash(1f, 0xFFFFFF);
        } else if (s == 3) {
            astral = true;
            inside = false;
            ScreenFx.flash(0.9f, 0x6A4AC8);
        } else if (s == 0) {
            if (inside) ScreenFx.flash(0.8f, 0xFFFFFF);
            if (astral) ScreenFx.flash(0.8f, 0x6A4AC8);
            inside = false;
            astral = false;
            shrine = null;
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

    static net.minecraft.core.BlockPos shrine;

    static void shrine(ByteBuffer b) {
        boolean on = b.get() != 0;
        int x = b.getInt(), y = b.getInt(), z = b.getInt();
        shrine = on ? new net.minecraft.core.BlockPos(x, y, z) : null;
    }

    /** your shrine can't even begin to break (no cracks, nothing to put back); the barrier ground never can */
    public static boolean unbreakable(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        if (!inside) return false;
        return shrine != null && Math.abs(pos.getX() - shrine.getX()) <= 13 && Math.abs(pos.getZ() - shrine.getZ()) <= 13
                && pos.getY() >= shrine.getY() && pos.getY() <= shrine.getY() + 11 && !level.getBlockState(pos).isAir();
    }

    /** no selection outline on the Spirit World's invisible barrier ground (it should look like endless light) */
    public static boolean hideOutline() {
        Minecraft mc = Minecraft.getInstance();
        if (!(inside || astral) || mc.level == null || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)) return false;
        return mc.level.getBlockState(hit.getBlockPos()).is(net.minecraft.world.level.block.Blocks.BARRIER);
    }

    /** every tick: the Spirit World's air */
    static void tick(Minecraft mc) {
        if (mc.level == null) { inside = false; astral = false; hidCoords = false; RIFTS.clear(); clearSky(); return; }
        // no coordinates in the Spirit World: F3 shows the reduced screen while you're inside
        if (mc.player != null) {
            if (inside) { mc.player.setReducedDebugInfo(true); hidCoords = true; }
            else if (hidCoords) { mc.player.setReducedDebugInfo(false); hidCoords = false; }
        }
        if (mc.isPaused()) return;
        age++;
        if (astral && mc.player != null) { astralTick(mc); return; }
        clearSky();
        if (!inside || mc.player == null) return;
        if (!TrialHud.underSky()) ScreenFx.holdVignette(0.28f, 0xFFFFFF);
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

    // ------------------------------------------------------------------ the Astral Realm: a sky of stars and nebulae over a sea of grey fog

    static final int SKY = 48;
    static final ShaderQuad[] SKYQ = new ShaderQuad[SKY];

    static void clearSky() {
        for (int i = 0; i < SKY; i++) if (SKYQ[i] != null) { SKYQ[i].remove(); SKYQ[i] = null; }
    }

    static void astralTick(Minecraft mc) {
        // the sky: 48 far-off patches all round you, each drawn by the nebula shader, glued to the camera
        Vec3 cam = mc.player.getEyePosition();
        double R = 150;
        for (int i = 0; i < SKY; i++) {
            double y = 1 - (i + 0.5) * 2.0 / SKY, rad = Math.sqrt(Math.max(0, 1 - y * y)), phi = i * 2.39996323;
            Vec3 d = new Vec3(Math.cos(phi) * rad, y, Math.sin(phi) * rad);
            ShaderQuad q = SKYQ[i];
            if (q == null || !q.isAlive()) {
                q = ShaderQuad.spawn(ShaderQuad.NEBULA, cam.x + d.x * R, cam.y + d.y * R, cam.z + d.z * R);
                if (q == null) break;
                q.data(0xFFFFFF, i).size((float) (R * 0.62));
                SKYQ[i] = q;
            }
            q.jumpTo(cam.x + d.x * R, cam.y + d.y * R, cam.z + d.z * R);
        }
        ScreenFx.holdVignette(0.3f, 0x2A2440);
        // the grey fog rolling round your feet, and the odd mote of starlight
        Vec3 c = mc.player.position();
        for (int i = 0; i < 4; i++) {
            Vec3 at = c.add(r(-16, 16), r(-0.6, 1.2), r(-16, 16));
            FxParticle q = p("smoke", at, new Vec3(r(-0.02, 0.02), r(-0.002, 0.004), r(-0.02, 0.02)));
            if (q != null) q.color(0.55f, 0.56f, 0.6f).size((float) r(1.5, 2.5), (float) r(3, 5)).fade(0.28f, 0f).life((int) r(60, 110)).unlit();
        }
        if (age % 2 == 0) {
            Vec3 at = c.add(r(-12, 12), r(0.5, 6), r(-12, 12));
            FxParticle q = p("glow", at, new Vec3(0, r(0.003, 0.012), 0));
            if (q != null) q.color(0.7f + (float) r(0, 0.3), 0.6f, 1f).size(0f, (float) r(0.05, 0.14)).fade(0.9f, 0f).life((int) r(40, 80));
        }
    }

    // ------------------------------------------------------------------ the rift

    /**
     * A round tear of light, in the Spirit World's own white: a blazing core under a soft bloom, four vortex arms of
     * sparkles winding into it, three rings turning at different speeds, rays flaring out from the rim, motes of light
     * drawn in from all round, a pool of light on the ground beneath. It hums and chimes as you near it, and the edges
     * of your sight go white. It blooms open with a shockwave and folds away to a point when it closes.
     */
    static final class Rift implements Effect {
        final int id;
        final Vec3 at;
        final int rgb;
        final boolean exit;
        int keep = 30, t, opening = -1, collapse = -1, nextSound, style;
        boolean done;
        ShaderQuad body;

        Rift(int id, Vec3 at, int rgb, boolean exit) { this.id = id; this.at = at; this.rgb = rgb; this.exit = exit; }

        static final double R = 1.7;

        @Override
        public boolean tick(ClientLevel level) {
            t++;
            if (collapse < 0 && --keep < 0) collapse = 0;
            if (collapse >= 0 && ++collapse > 16) {
                implode();
                if (body != null) body.remove();
                done = true;
                RIFTS.remove(id);
                return false;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return true;
            Vec3 eye = mc.player.getEyePosition();
            double dist = eye.distanceTo(at);
            if (dist > 110) return true;
            // a disc facing you, turning about the vertical
            double nx = eye.x - at.x, nz = eye.z - at.z, nl = Math.max(1e-4, Math.hypot(nx, nz));
            nx /= nl; nz /= nl;
            Vec3 right = new Vec3(-nz, 0, nx), up = new Vec3(0, 1, 0), toward = new Vec3(nx, 0, nz);
            if (opening == 0) shockwave(right, up);
            double grow = opening >= 0 ? ease(Math.min(1, (opening++) / 18.0)) : 1;
            double shrink = collapse >= 0 ? 1 - ease(collapse / 16.0) : 1;
            double s = grow * shrink, rad = R * s;
            // the rift itself: drawn by the rift shader on a quad facing you
            if (body == null || !body.isAlive()) body = ShaderQuad.spawn(ShaderQuad.RIFT, at.x, at.y, at.z);
            if (body != null) {
                body.moveTo(at.x, at.y, at.z);
                body.size(3.6f).data(rgb, style * 64 + (int) Math.round(Math.max(0, Math.min(1, s)) * 63));
            }
            float cr = rr(rgb), cg = gg(rgb), cb = bb(rgb);
            double spin = t * 0.09;
            float breathe = (float) (1 + 0.08 * Math.sin(t * 0.15));
            // the rift's body (the glowing vortex, rings and halo) is drawn by the server as layered images; these are the sparks round it
            // the vortex: four arms of sparkles winding inward
            for (int arm = 0; arm < 4; arm++) {
                for (int k = 0; k < 2; k++) {
                    double rho = r(0.3, 1.05);
                    double ang = arm * Math.PI / 2 + spin * 1.6 + Math.log(rho) * 2.6 + r(-0.12, 0.12);
                    Vec3 q = at.add(right.scale(Math.cos(ang) * rho * rad)).add(up.scale(Math.sin(ang) * rho * rad)).add(toward.scale(0.02));
                    Vec3 tangent = right.scale(-Math.sin(ang)).add(up.scale(Math.cos(ang)));
                    Vec3 v = tangent.scale(0.05 * s).add(at.subtract(q).scale(0.07));
                    FxParticle g = p("spark", q, v);
                    if (g != null) {
                        float w = (float) (1 - rho * 0.5);
                        g.color(Math.min(1, cr * 0.5f + 0.55f * w + 0.2f), Math.min(1, cg * 0.5f + 0.55f * w + 0.2f), Math.min(1, cb * 0.5f + 0.55f * w + 0.25f))
                                .size((float) ((k == 0 ? 0.12 : 0.2) * s), 0.02f).fade(1f, 0f).life(9);
                    }
                }
            }
            // rays flaring out from the rim
            if (t % 5 == 0) {
                for (int k = 0; k < 3; k++) {
                    double ang = r(0, Math.PI * 2);
                    Vec3 dir = right.scale(Math.cos(ang)).add(up.scale(Math.sin(ang)));
                    double len = r(0.8, 2.2) * s;
                    for (int j = 0; j < 8; j++) {
                        double f = j / 8.0;
                        Vec3 q = at.add(dir.scale(rad * 1.02 + f * len));
                        FxParticle g = p("glow", q, dir.scale(0.02));
                        if (g != null) g.color(1f, 1f, Math.min(1, 0.9f + cb * 0.1f)).size((float) (0.22 * (1 - f) * s), 0f).fade((float) (0.8 * (1 - f)), 0f).life(7);
                    }
                }
            }
            // motes of light drawn in from all round
            for (int i = 0; i < 4; i++) {
                Vec3 off = new Vec3(r(-1, 1), r(-0.6, 1), r(-1, 1)).normalize().scale(r(3, 6) * s);
                Vec3 q = at.add(off);
                FxParticle g = p("glow", q, off.scale(-0.035));
                if (g != null) g.color(1f, 1f, 1f).size(0.02f, (float) (0.16 * s)).fade(0.1f, 1f).life(26);
            }
            // a pool of light on the ground beneath
            if (t % 3 == 0) {
                FxParticle pool = p("glow", at.add(0, -rad - 0.75, 0));
                if (pool != null) pool.color(1f, 1f, 1f).size((float) (2.8 * s), (float) (3.2 * s)).fade(0.25f, 0f).life(8);
            }
            // close by: it hums and chimes, and your sight whitens at the edges
            if (dist < 18 && --nextSound < 0) {
                nextSound = 30 + rnd().nextInt(30);
                float v = (float) Math.max(0.15, 1 - dist / 18);
                level.playLocalSound(at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.AMBIENT, 0.9f * v, exit ? 1.3f : 0.7f, false);
                level.playLocalSound(at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.AMBIENT, 1.2f * v, (float) r(0.5, 1.2), false);
                if (dist < 8) level.playLocalSound(at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.AMBIENT, 1f * v, 0.5f, false);
            }
            if (dist < 9) {
                float k = (float) (1 - dist / 9);
                ScreenFx.holdVignette(0.2f + 0.55f * k, 0xFFFFFF);
                if (t % 20 == 0) ScreenFx.flash(0.12f * k, 0xFFFFFF);
                ScreenFx.addShake(0.12f * k);
            }
            return true;
        }

        static double ease(double x) { return 1 - Math.pow(1 - x, 3); }

        /** a ring of light bursting outward as the rift tears open */
        void shockwave(Vec3 right, Vec3 up) {
            for (int i = 0; i < 64; i++) {
                double ang = i * Math.PI * 2 / 64;
                Vec3 dir = right.scale(Math.cos(ang)).add(up.scale(Math.sin(ang)));
                FxParticle g = p(i % 2 == 0 ? "glow" : "spark", at, dir.scale(0.45));
                if (g != null) g.color(1f, 1f, 1f).size(0.35f, 0f).fade(1f, 0f).life(16).drag(0.86f);
            }
            FxParticle f = p("glow", at);
            if (f != null) f.color(1f, 1f, 1f).size(1f, 9f).fade(0.9f, 0f).life(12);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) mc.level.playLocalSound(at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.AMBIENT, 2f, 0.6f, false);
        }

        /** a closing rift folds in on itself and vanishes in a flash */
        void implode() {
            for (int i = 0; i < 50; i++) {
                Vec3 v = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(0.1, 0.35));
                FxParticle g = p(i % 2 == 0 ? "glow" : "spark", at, v);
                if (g != null) g.color(1f, 1f, Math.min(1, 0.85f + bb(rgb) * 0.15f)).size((float) r(0.15, 0.35), 0f).fade(1f, 0f).life((int) r(10, 22)).drag(0.88f);
            }
            FxParticle f = p("glow", at);
            if (f != null) f.color(1f, 1f, 1f).size(5f, 0f).fade(0.9f, 0f).life(12);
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
