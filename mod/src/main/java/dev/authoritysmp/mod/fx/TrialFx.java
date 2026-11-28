package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import static dev.authoritysmp.mod.fx.Effects.p;
import static dev.authoritysmp.mod.fx.Effects.r;

/**
 * The shrine trials' effects: 71 one-off effects (the shrine waking, creatures emerging, slashes, glyphs burning on
 * the ground before a blow lands, shockwaves, pillars of light, beams...), 72 the bodies drawn round the trial's
 * invisible creatures (wraiths, lantern flames, the glow inside empty armour, the Keeper's heart) and 73 their states.
 */
final class TrialFx {
	private TrialFx() {}

	static final int F_AWAKEN = 0, F_EMERGE = 1, F_SLASH = 2, F_GLYPH = 3, F_WAVE = 4, F_PILLAR = 5, F_POP = 6, F_BEAM = 7,
			F_VICTORY = 8, F_FAIL = 9, F_STREAK = 10, F_CHARGE = 11, F_TEAR = 12, F_WALL = 13, F_HEAL = 14, F_BLOOM = 15, F_UNBLOOM = 16;

	static float cr(int rgb) { return ((rgb >> 16) & 255) / 255f; }
	static float cg(int rgb) { return ((rgb >> 8) & 255) / 255f; }
	static float cb(int rgb) { return (rgb & 255) / 255f; }

	static FxParticle dot(String sprite, Vec3 at, Vec3 v, int rgb, float s0, float s1, float a, int life) {
		FxParticle q = p(sprite, at, v);
		if (q != null) q.color(cr(rgb), cg(rgb), cb(rgb)).size(s0, s1).fade(a, 0f).life(life);
		return q;
	}

	static int lighter(int rgb, float k) { return TrialHud.mix(rgb, 0xFFFFFF, k); }

	static double distToMe(Vec3 at) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null ? 999 : mc.player.position().distanceTo(at);
	}

	// ================================================================== 71

	static void fx(ByteBuffer b) {
		int kind = b.get();
		Vec3 at = Effects.vec(b);
		int rgb = b.getInt();
		float a = b.getFloat(), bb = b.getFloat(), c = b.getFloat();
		Vec3 to = b.remaining() >= 24 ? Effects.vec(b) : null;
		switch (kind) {
			case F_AWAKEN -> Effects.ACTIVE.add(new Awaken(at, rgb, a));
			case F_EMERGE -> Effects.ACTIVE.add(new Emerge(at, rgb, a));
			case F_SLASH -> slash(at, rgb, a, bb, c);
			case F_GLYPH -> Effects.ACTIVE.add(new Glyph(at, rgb, a, (int) bb));
			case F_WAVE -> Effects.ACTIVE.add(new Wave(at, rgb, a, (int) bb));
			case F_PILLAR -> Effects.ACTIVE.add(new Pillar(at, rgb, a));
			case F_POP -> pop(at, rgb, a);
			case F_BEAM -> { if (to != null) beam(at, to, rgb, a); }
			case F_VICTORY -> Effects.ACTIVE.add(new Victory(at, rgb, a));
			case F_FAIL -> Effects.ACTIVE.add(new Fail(at, rgb, a));
			case F_STREAK -> streak(at, to, rgb, a);
			case F_CHARGE -> Effects.ACTIVE.add(new Charge(at, rgb, a, (int) bb));
			case F_TEAR -> Effects.ACTIVE.add(new Tear(at, rgb, a, (int) bb));
			case F_WALL -> wall(at, rgb);
			case F_HEAL -> heal(at, rgb, a);
			case F_BLOOM -> Effects.ACTIVE.add(new Bloom(at, rgb, a, (int) bb, false));
			case F_UNBLOOM -> Effects.ACTIVE.add(new Bloom(at, rgb, a, (int) bb, true));
			default -> {}
		}
	}

	/** the shrine wakes: a column of its light, the wall rising round the arena, the ground ringing */
	static final class Awaken implements Effects.Effect {
		final Vec3 c; final int rgb; final float radius; int age;
		Awaken(Vec3 c, int rgb, float radius) {
			this.c = c; this.rgb = rgb; this.radius = radius;
			if (distToMe(c) < radius + 20) { ScreenFx.flash(0.55f, rgb); ScreenFx.addShake(1.2f); }
		}
		@Override public boolean tick(ClientLevel level) {
			age++;
			// the column
			if (age < 70) {
				for (int i = 0; i < 6; i++) {
					double y = r(0, 34) * Math.min(1, age / 10.0);
					dot(i % 2 == 0 ? "glow" : "spark", c.add(r(-0.35, 0.35), y, r(-0.35, 0.35)), new Vec3(0, r(0.2, 0.6), 0), lighter(rgb, 0.4f), 0.35f, 0.05f, 0.9f, (int) r(10, 20));
				}
				dot("core", c.add(0, 1.6, 0), Vec3.ZERO, lighter(rgb, 0.6f), 1.6f + (float) Math.sin(age * 0.4) * 0.3f, 1.2f, 0.8f, 3);
			}
			// the wall goes up round the ring, a curtain lifting
			if (age < 40) {
				double k = age / 40.0;
				for (int i = 0; i < 30; i++) {
					double a = r(0, Math.PI * 2);
					Vec3 at = c.add(Math.cos(a) * radius, r(0, 8) * k, Math.sin(a) * radius);
					dot(i % 3 == 0 ? "spark" : "glow", at, new Vec3(0, r(0.1, 0.35), 0), rgb, 0.12f, 0f, 0.9f, (int) r(15, 30));
				}
			}
			// offerings pulled in: motes streaming inward from the edge
			if (age < 56) {
				for (int i = 0; i < 5; i++) {
					double a = r(0, Math.PI * 2), rr = r(radius * 0.4, radius);
					Vec3 at = c.add(Math.cos(a) * rr, r(0.2, 3), Math.sin(a) * rr);
					Vec3 v = c.add(0, 2.5, 0).subtract(at).scale(0.07);
					dot("glow", at, v, rgb, 0.1f, 0.02f, 0.9f, 14);
				}
			}
			if (age == 56 && distToMe(c) < radius + 20) { ScreenFx.flash(0.8f, rgb); ScreenFx.addShake(2.5f); }
			return age < 80;
		}
	}

	/** a creature coming through: light gathering in, then a flash */
	static final class Emerge implements Effects.Effect {
		final Vec3 c; final int rgb; final float s; int age;
		Emerge(Vec3 c, int rgb, float s) { this.c = c; this.rgb = rgb; this.s = s; }
		@Override public boolean tick(ClientLevel level) {
			age++;
			if (age < 12) {
				for (int i = 0; i < 6; i++) {
					Vec3 d = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(s * 2.2);
					dot("glow", c.add(d), d.scale(-0.08), rgb, 0.12f * s, 0.02f, 0.9f, 12);
				}
			}
			if (age == 12) {
				dot("core", c, Vec3.ZERO, lighter(rgb, 0.6f), 1.4f * s, 0.2f, 0.9f, 8);
				for (int i = 0; i < 24; i++) {
					Vec3 v = new Vec3(r(-1, 1), r(-0.4, 1), r(-1, 1)).normalize().scale(r(0.1, 0.3) * s);
					{ FxParticle q_ = dot(i % 2 == 0 ? "spark" : "glow", c, v, rgb, 0.1f * s, 0f, 1f, (int) r(10, 20)); if (q_ != null) q_.drag(0.88f); }
				}
				for (int i = 0; i < 10; i++) {
					FxParticle q = p("smoke", c, new Vec3(r(-1, 1), r(0, 0.5), r(-1, 1)).scale(0.06));
					if (q != null) q.color(0.1f, 0.08f, 0.12f).size(0.5f * s, 1.2f * s).fade(0.5f, 0f).life(25).unlit();
				}
			}
			return age < 14;
		}
	}

	/** a slash: an arc of light, bright in the middle of the swing */
	static void slash(Vec3 c, int rgb, float yawDeg, float size, float tiltDeg) {
		double yaw = Math.toRadians(-yawDeg), tilt = Math.toRadians(tiltDeg);
		int n = (int) (26 * Math.max(1, size / 2));
		for (int i = 0; i <= n; i++) {
			double k = i / (double) n;
			double ang = (k - 0.5) * Math.toRadians(150);
			// the arc in the swing's own plane: x across, z forward, tipped by tilt
			double lx = Math.sin(ang) * size, lz = Math.cos(ang) * size * 0.55, ly = Math.sin(ang) * Math.sin(tilt) * size * 0.6;
			double wx = lx * Math.cos(yaw) + lz * Math.sin(yaw), wz = -lx * Math.sin(yaw) + lz * Math.cos(yaw);
			Vec3 at = c.add(wx, ly, wz);
			float mid = (float) (1 - Math.abs(k - 0.5) * 2);
			Vec3 drift = new Vec3(Math.cos(ang) * Math.cos(yaw), 0, -Math.cos(ang) * Math.sin(yaw)).scale(0.05);
			dot("spark", at, drift, lighter(rgb, 0.3f + 0.5f * mid), 0.09f + 0.12f * mid, 0f, 1f, 5 + (int) (mid * 5));
			if (i % 2 == 0) dot("glow", at, drift, rgb, 0.2f + 0.2f * mid, 0f, 0.6f, 6);
		}
	}

	/** a warning burnt into the ground where a blow will land: a ring and a star that fill in, then flash */
	static final class Glyph implements Effects.Effect {
		final Vec3 c; final int rgb; final float radius; final int ticks; int age;
		Glyph(Vec3 c, int rgb, float radius, int ticks) { this.c = c; this.rgb = rgb; this.radius = radius; this.ticks = Math.max(4, ticks); }
		@Override public boolean tick(ClientLevel level) {
			age++;
			float k = Math.min(1, age / (float) ticks);
			int ring = (int) (radius * 9);
			// the outer ring, drawn once and kept alive
			if (age % 2 == 1) {
				for (int i = 0; i < ring; i++) {
					double a = i * Math.PI * 2 / ring + age * 0.01;
					dot("glow", c.add(Math.cos(a) * radius, 0.05, Math.sin(a) * radius), Vec3.ZERO, rgb, 0.09f, 0.07f, 0.55f + 0.4f * k, 3);
				}
				// the star inside it, its lines growing in from the points
				int pts = 6;
				for (int s = 0; s < pts; s++) {
					double a0 = s * Math.PI * 2 / pts, a1 = (s + 2) * Math.PI * 2 / pts;
					Vec3 p0 = c.add(Math.cos(a0) * radius, 0.05, Math.sin(a0) * radius), p1 = c.add(Math.cos(a1) * radius, 0.05, Math.sin(a1) * radius);
					int m = (int) (radius * 4);
					for (int j = 0; j <= m * k; j++) {
						Vec3 at = p0.lerp(p1, j / (double) m);
						dot("glow", at, Vec3.ZERO, lighter(rgb, 0.2f), 0.06f, 0.05f, 0.5f + 0.4f * k, 3);
					}
				}
			}
			// the inside fills with light as it's about to go
			int fill = (int) (radius * radius * 1.5 * k * k);
			for (int i = 0; i < fill / 3 + 1; i++) {
				double a = r(0, Math.PI * 2), rr = Math.sqrt(Math.random()) * radius;
				dot("glow", c.add(Math.cos(a) * rr, 0.05, Math.sin(a) * rr), new Vec3(0, r(0, 0.03), 0), rgb, 0.12f, 0f, 0.35f * k, 6);
			}
			if (age == ticks) {
				for (int i = 0; i < ring * 2; i++) {
					double a = r(0, Math.PI * 2), rr = Math.sqrt(Math.random()) * radius;
					dot("spark", c.add(Math.cos(a) * rr, 0.1, Math.sin(a) * rr), new Vec3(0, r(0.1, 0.4), 0), lighter(rgb, 0.5f), 0.1f, 0f, 1f, (int) r(8, 14));
				}
			}
			return age < ticks;
		}
	}

	/** a shockwave rolling out over the ground (the server only hurts those standing on it) */
	static final class Wave implements Effects.Effect {
		final Vec3 c; final int rgb; final float max; final int ticks; int age;
		Wave(Vec3 c, int rgb, float max, int ticks) {
			this.c = c; this.rgb = rgb; this.max = max; this.ticks = Math.max(2, ticks);
			if (distToMe(c) < max + 6) ScreenFx.addShake(Math.min(3, max / 4));
		}
		@Override public boolean tick(ClientLevel level) {
			age++;
			double rr = max * age / ticks;
			int n = (int) (rr * 7) + 6;
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2 / n + r(-0.05, 0.05);
				Vec3 at = c.add(Math.cos(a) * rr, 0.1, Math.sin(a) * rr);
				Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
				dot(i % 3 == 0 ? "spark" : "glow", at, out.scale(0.05).add(0, r(0.05, 0.22), 0), rgb, 0.14f, 0f, 0.9f, (int) r(6, 12));
				if (i % 3 == 0) {
					FxParticle q = p("smoke", at, out.scale(0.04).add(0, r(0.02, 0.08), 0));
					if (q != null) q.color(0.35f, 0.32f, 0.3f).size(0.35f, 0.8f).fade(0.45f, 0f).life((int) r(12, 22)).unlit();
				}
			}
			return age < ticks;
		}
	}

	/** a pillar of light crashing down */
	static final class Pillar implements Effects.Effect {
		final Vec3 c; final int rgb; final float radius; int age;
		Pillar(Vec3 c, int rgb, float radius) {
			this.c = c; this.rgb = rgb; this.radius = radius;
			double d = distToMe(c);
			if (d < 14) { ScreenFx.addShake((float) (2.2 * (1 - d / 14))); ScreenFx.flash((float) (0.4 * (1 - d / 14)), rgb); }
		}
		@Override public boolean tick(ClientLevel level) {
			age++;
			if (age <= 3) {
				// the strike: a solid column from the sky
				for (int i = 0; i < 40; i++) {
					double y = r(0, 30);
					dot("glow", c.add(r(-0.3, 0.3) * radius, y, r(-0.3, 0.3) * radius), new Vec3(0, -0.6, 0), lighter(rgb, 0.5f), 0.5f * radius, 0.1f, 1f, (int) r(4, 8));
				}
			}
			if (age == 2) {
				for (int i = 0; i < 50; i++) {
					double a = r(0, Math.PI * 2);
					Vec3 v = new Vec3(Math.cos(a), r(0.05, 0.6), Math.sin(a)).scale(r(0.15, 0.5));
					{ FxParticle q_ = dot(i % 2 == 0 ? "spark" : "glow", c.add(0, 0.2, 0), v, rgb, 0.15f, 0f, 1f, (int) r(10, 22)); if (q_ != null) q_.drag(0.88f); }
				}
				dot("core", c.add(0, 0.6, 0), Vec3.ZERO, lighter(rgb, 0.7f), 2.4f * radius, 0.4f, 1f, 8);
			}
			// what's left: a fading shaft of motes
			for (int i = 0; i < 3; i++) dot("glow", c.add(r(-0.5, 0.5) * radius, r(0, 6), r(-0.5, 0.5) * radius), new Vec3(0, r(0.05, 0.15), 0), rgb, 0.12f, 0f, 0.8f, 14);
			return age < 18;
		}
	}

	/** a burst of light (something dying, something breaking) */
	static void pop(Vec3 c, int rgb, float s) {
		dot("core", c, Vec3.ZERO, lighter(rgb, 0.6f), 1.2f * s, 0.1f, 1f, 7);
		int n = (int) (20 * Math.min(4, s));
		for (int i = 0; i < n; i++) {
			Vec3 v = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(0.08, 0.32) * Math.sqrt(s));
			{ FxParticle q_ = dot(i % 2 == 0 ? "spark" : "glow", c, v, i % 3 == 0 ? lighter(rgb, 0.5f) : rgb, 0.1f * (float) Math.sqrt(s), 0f, 1f, (int) r(10, 24)); if (q_ != null) q_.drag(0.9f); }
		}
		for (int i = 0; i < n / 3; i++) {
			FxParticle q = p("smoke", c, new Vec3(r(-1, 1), r(-0.5, 1), r(-1, 1)).scale(0.05 * s));
			if (q != null) q.color(0.1f, 0.08f, 0.12f).size(0.4f * s, 1f * s).fade(0.45f, 0f).life((int) r(18, 30)).unlit();
		}
	}

	static void beam(Vec3 a, Vec3 b, int rgb, float width) {
		Vec3 d = b.subtract(a);
		double len = d.length();
		int n = (int) (len * 4);
		for (int i = 0; i < n; i++) {
			Vec3 at = a.add(d.scale(i / (double) n)).add(r(-0.08, 0.08), r(-0.08, 0.08), r(-0.08, 0.08));
			dot("glow", at, Vec3.ZERO, i % 4 == 0 ? 0xFFFFFF : rgb, 0.45f * width, 0.1f, 0.9f, 3);
			if (i % 5 == 0) dot("spark", at, new Vec3(r(-0.05, 0.05), r(0, 0.08), r(-0.05, 0.05)), lighter(rgb, 0.4f), 0.08f, 0f, 1f, 8);
		}
		for (int i = 0; i < 6; i++) dot("spark", b, new Vec3(r(-1, 1), r(0, 1), r(-1, 1)).scale(0.2), rgb, 0.1f, 0f, 1f, 10);
	}

	/** a quick streak of light from a to b (or a little trail of sparks where it is) */
	static void streak(Vec3 a, Vec3 b, int rgb, float s) {
		if (b == null) {
			for (int i = 0; i < 2; i++) dot(i == 0 ? "spark" : "glow", a.add(r(-0.1, 0.1), r(-0.1, 0.1), r(-0.1, 0.1)), new Vec3(0, 0.01, 0), rgb, Math.max(0.05f, s), 0f, 0.9f, (int) r(8, 14));
			return;
		}
		Vec3 d = b.subtract(a);
		int n = (int) (d.length() * 5) + 2;
		for (int i = 0; i <= n; i++) {
			Vec3 at = a.add(d.scale(i / (double) n));
			dot(i % 2 == 0 ? "glow" : "spark", at, Vec3.ZERO, i % 3 == 0 ? lighter(rgb, 0.5f) : rgb, 0.18f * Math.max(0.3f, s), 0f, 0.9f, 4 + i * 6 / n);
		}
	}

	/** energy gathering into a point: it's about to strike */
	static final class Charge implements Effects.Effect {
		final Vec3 c; final int rgb; final float s; final int ticks; int age;
		Charge(Vec3 c, int rgb, float s, int ticks) { this.c = c; this.rgb = rgb; this.s = s; this.ticks = Math.max(2, ticks); }
		@Override public boolean tick(ClientLevel level) {
			age++;
			for (int i = 0; i < 3; i++) {
				Vec3 d = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(s * 1.2);
				dot("glow", c.add(d), d.scale(-0.12), rgb, 0.08f * s, 0.02f, 0.9f, 8);
			}
			dot("core", c, Vec3.ZERO, lighter(rgb, 0.5f), 0.35f * s * (age / (float) ticks), 0.3f * s, 0.8f, 2);
			return age < ticks;
		}
	}

	/** a tear in the world (the shrine's rift shader) that creatures come through, open for `ticks` */
	static final class Tear implements Effects.Effect {
		final Vec3 c; final int rgb; final float s; final int ticks; int age;
		ShaderQuad quad;
		Tear(Vec3 c, int rgb, float s, int ticks) { this.c = c; this.rgb = rgb; this.s = s; this.ticks = ticks; }
		@Override public boolean tick(ClientLevel level) {
			age++;
			double open = Math.min(1, age / 12.0) * Math.min(1, (ticks - age) / 12.0);
			int look = rgb == 0xCFEFFF ? 0 : rgb == 0xA45CFF || rgb == 0x8A3CFF ? 2 : 1;
			if (quad == null || !quad.isAlive()) quad = ShaderQuad.spawn(ShaderQuad.RIFT, c.x, c.y, c.z);
			if (quad != null) quad.data(rgb, look * 64 + (int) Math.round(Math.max(0, open) * 63)).size(s * 1.3f);
			if (age % 2 == 0) dot("glow", c.add(r(-0.3, 0.3) * s, r(-1, 1) * s, r(-0.3, 0.3) * s), new Vec3(r(-0.03, 0.03), r(0, 0.03), r(-0.03, 0.03)), rgb, 0.1f, 0f, 0.8f, 14);
			if (age >= ticks) { if (quad != null) quad.remove(); return false; }
			return true;
		}
	}

	/** the trial is won: light rising all over the arena, and a rain of it after */
	static final class Victory implements Effects.Effect {
		final Vec3 c; final int rgb; final float radius; int age;
		Victory(Vec3 c, int rgb, float radius) {
			this.c = c; this.rgb = rgb; this.radius = radius;
			if (distToMe(c) < radius + 20) { ScreenFx.flash(0.6f, rgb); ScreenFx.addShake(1f); }
		}
		@Override public boolean tick(ClientLevel level) {
			age++;
			for (int i = 0; i < 10; i++) {
				double a = r(0, Math.PI * 2), rr = Math.sqrt(Math.random()) * radius;
				Vec3 at = c.add(Math.cos(a) * rr, r(0, 1), Math.sin(a) * rr);
				if (age < 30) dot(i % 2 == 0 ? "spark" : "glow", at, new Vec3(0, r(0.15, 0.45), 0), i % 3 == 0 ? 0xFFFFFF : rgb, 0.12f, 0f, 1f, (int) r(20, 40));
				else dot("glow", at.add(0, r(6, 12), 0), new Vec3(0, -r(0.05, 0.12), 0), lighter(rgb, 0.3f), 0.08f, 0.03f, 0.9f, (int) r(40, 70));
			}
			return age < 70;
		}
	}

	/** the trial is lost: the light falls in on itself and goes out */
	static final class Fail implements Effects.Effect {
		final Vec3 c; final int rgb; final float radius; int age;
		Fail(Vec3 c, int rgb, float radius) {
			this.c = c; this.rgb = rgb; this.radius = radius;
			if (distToMe(c) < radius + 20) ScreenFx.flash(0.5f, 0x1A0810);
		}
		@Override public boolean tick(ClientLevel level) {
			age++;
			for (int i = 0; i < 8; i++) {
				double a = r(0, Math.PI * 2);
				Vec3 at = c.add(Math.cos(a) * radius, r(0, 6), Math.sin(a) * radius);
				Vec3 v = c.add(0, 1, 0).subtract(at).scale(0.05);
				dot("glow", at, v, rgb, 0.1f, 0f, 0.7f, 20);
				FxParticle q = p("smoke", at, v);
				if (q != null) q.color(0.05f, 0.04f, 0.06f).size(0.6f, 1.4f).fade(0.6f, 0f).life(24).unlit();
			}
			return age < 40;
		}
	}

	/** the meadow spreading out from the shrine: a running edge of green and petals, the ground bursting into grass
	 *  behind it (or, going back, the white swallowing it again from the edge in) */
	static final class Bloom implements Effects.Effect {
		final Vec3 c; final int rgb; final float radius; final int ticks; final boolean back; int age;
		Bloom(Vec3 c, int rgb, float radius, int ticks, boolean back) {
			this.c = c; this.rgb = rgb; this.radius = radius; this.ticks = Math.max(4, ticks); this.back = back;
			if (distToMe(c) < radius + 10) { ScreenFx.addShake(1.4f); ScreenFx.flash(back ? 0.6f : 0.35f, back ? 0xFFFFFF : rgb); }
		}
		@Override public boolean tick(ClientLevel level) {
			age++;
			double k = Math.min(1, age / (double) ticks);
			k = back ? 1 - k : Math.sqrt(k);
			double rr = radius * k;
			var grass = net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState();
			int n = (int) (rr * 3) + 8;
			for (int i = 0; i < n; i++) {
				double a = r(0, Math.PI * 2);
				Vec3 at = c.add(Math.cos(a) * rr, 0.15, Math.sin(a) * rr);
				Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
				if (back) {
					dot("glow", at.add(0, r(0, 1.5), 0), out.scale(-0.05).add(0, r(0.02, 0.1), 0), 0xFFFFFF, 0.35f, 0.1f, 0.9f, (int) r(10, 18));
					continue;
				}
				dot(i % 3 == 0 ? "spark" : "glow", at, out.scale(0.06).add(0, r(0.05, 0.25), 0), i % 4 == 0 ? 0xFFF2A0 : rgb, 0.12f, 0f, 1f, (int) r(8, 16));
				if (i % 3 == 0) level.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, grass),
						at.x, at.y, at.z, out.x * 0.2, r(0.2, 0.5), out.z * 0.2);
				if (i % 5 == 0) {
					// petals tossed up and drifting down
					int petal = new int[]{0xFF6A8A, 0xFFE26A, 0x8AB4FF, 0xFFFFFF, 0xD08AFF}[(int) r(0, 5)];
					FxParticle q = dot("drop", at.add(0, 0.3, 0), out.scale(r(0.02, 0.08)).add(0, r(0.12, 0.3), 0), petal, 0.1f, 0.08f, 1f, (int) r(30, 50));
					if (q != null) q.gravity(0.06f);
				}
			}
			return age < ticks;
		}
	}

	static void wall(Vec3 at, int rgb) {
		for (int i = 0; i < 14; i++) {
			double a = i * Math.PI * 2 / 14;
			Vec3 o = new Vec3(Math.cos(a) * 0.6, Math.sin(a) * 0.6, 0);
			dot("glow", at.add(o.x, o.y, o.z * 0), new Vec3(0, 0, 0), rgb, 0.16f, 0f, 0.8f, 8);
		}
		for (int i = 0; i < 8; i++) dot("spark", at, new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).scale(0.15), lighter(rgb, 0.5f), 0.07f, 0f, 1f, 8);
	}

	static void heal(Vec3 at, int rgb, float s) {
		for (int i = 0; i < 30; i++) {
			double a = r(0, Math.PI * 2), rr = r(0.3, 1) * s * 0.6;
			dot(i % 2 == 0 ? "glow" : "spark", at.add(Math.cos(a) * rr, r(-1, 0.5), Math.sin(a) * rr), new Vec3(0, r(0.04, 0.12), 0), rgb, 0.12f, 0f, 1f, (int) r(16, 28));
		}
	}

	// ================================================================== 72 / 73: the creatures' bodies

	static final Map<Integer, Aura> AURAS = new HashMap<>();

	static void aura(ByteBuffer b) {
		int id = b.getInt(), type = b.get(), rgb = b.getInt(), extra = b.getInt();
		Aura old = AURAS.get(id);
		if (old != null) old.done = true;
		Aura a = new Aura(id, type, rgb, extra);
		AURAS.put(id, a);
		Effects.ACTIVE.add(a);
	}

	static void mobState(ByteBuffer b) {
		Aura a = AURAS.get(b.getInt());
		int s = b.get();
		if (a == null) return;
		if (s == 1) a.hurt = 5;
		else a.state = s;
	}

	static final class Aura implements Effects.Effect {
		final int id, type, rgb, extra;
		int age, gone, hurt, state;
		boolean done;
		ShaderQuad quad;
		Vec3 last;

		Aura(int id, int type, int rgb, int extra) { this.id = id; this.type = type; this.rgb = rgb; this.extra = extra; }

		@Override public boolean tick(ClientLevel level) {
			age++;
			Entity e = level.getEntity(id);
			if (done || e == null || !e.isAlive() || e.isRemoved()) {
				if (!done && e == null && ++gone < 60) { if (quad != null) quad.remove(); quad = null; return true; }
				if (quad != null) quad.remove();
				if (AURAS.get(id) == this) AURAS.remove(id);
				return false;
			}
			gone = 0;
			if (hurt > 0) hurt--;
			Vec3 pos = e.position();
			double yaw = Math.toRadians(e.getYRot());
			Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			float h = e.getBbHeight();
			float flare = Math.max(hurt / 5f, state == 2 ? 0.75f + 0.25f * (float) Math.sin(age * 0.6) : 0f);
			if (state == 4) flare = 1;
			switch (type) {
				case 1 -> wisp(pos, flare);
				case 2 -> wraith(pos, h, flare, 0, 1.3f);
				case 3 -> knight(pos, fwd, h, flare);
				case 4 -> { wraith(pos, h, flare, 1, 0.8f); gleaner(pos, h); }
				case 5 -> echo(pos, h, flare);
				case 6 -> rival(pos, fwd, h, flare);
				case 7 -> offering(pos, h, flare);
				case 8 -> keeper(pos, fwd, h, flare);
				default -> {}
			}
			last = pos;
			return true;
		}

		void wisp(Vec3 pos, float flare) {
			Vec3 core = pos.add(0, 0.42, 0);
			int c = extra == 1 ? 0x9A5CFF : rgb;
			dot("core", core, Vec3.ZERO, lighter(c, 0.4f + 0.4f * flare), 0.55f + 0.1f * (float) Math.sin(age * 0.7) + flare * 0.3f, 0.4f, 0.85f, 2);
			if (age % 2 == 0) dot("spark", core.add(r(-0.08, 0.08), 0.1, r(-0.08, 0.08)), new Vec3(0, r(0.03, 0.07), 0), lighter(c, 0.3f), 0.06f, 0f, 1f, (int) r(6, 12));
			if (last != null && last.distanceTo(pos) > 0.05) dot("glow", core, Vec3.ZERO, c, 0.22f, 0f, 0.7f, 10);
		}

		void wraith(Vec3 pos, float h, float flare, int variant, float size) {
			int c = extra == 1 ? 0x9A5CFF : rgb;
			Vec3 at = pos.add(0, h * 0.55 + 0.05, 0);
			// its body is the server's 3D shroud; round it: smoke curling off the torn hem, a glow when it flares
			float sc = variant == 1 ? 0.55f : 1f;
			if (age % 2 == 0) {
				FxParticle q = p("smoke", pos.add(r(-0.4, 0.4) * sc, r(0.25, 0.6) * sc, r(-0.4, 0.4) * sc), new Vec3(r(-0.01, 0.01), r(-0.01, 0.01), r(-0.01, 0.01)));
				if (q != null) q.color(0.07f, 0.06f, 0.09f).size(0.4f * sc, 0.8f * sc).fade(0.45f, 0f).life((int) r(18, 30)).unlit();
			}
			if (flare > 0.4f && age % 2 == 0) dot("glow", at.add(r(-0.5, 0.5) * sc, r(-0.6, 0.8) * sc, r(-0.5, 0.5) * sc), new Vec3(0, 0.03, 0), c, 0.12f * sc, 0f, 0.9f, 10);
			if (age % 5 == 0) dot("glow", pos.add(r(-0.3, 0.3), r(0.2, h), r(-0.3, 0.3)), new Vec3(0, r(0.01, 0.03), 0), c, 0.06f, 0f, 0.8f, 20);
		}

		void knight(Vec3 pos, Vec3 fwd, float h, float flare) {
			int c = extra == 1 ? 0x9A5CFF : rgb;
			// the light inside the empty armour
			Vec3 chest = pos.add(0, h * 0.68, 0).add(fwd.scale(0.02));
			dot("core", chest, Vec3.ZERO, lighter(c, 0.3f + flare * 0.5f), 0.45f + flare * 0.25f + 0.05f * (float) Math.sin(age * 0.3), 0.3f, 0.75f, 2);
			// flame behind the visor
			Vec3 visor = pos.add(0, h * 0.9, 0).add(fwd.scale(0.18));
			if (age % 2 == 0) {
				dot("spark", visor.add(r(-0.08, 0.08), 0, r(-0.08, 0.08)), new Vec3(0, r(0.04, 0.09), 0).add(fwd.scale(-0.01)), lighter(c, 0.4f), 0.07f + flare * 0.04f, 0f, 1f, (int) r(6, 12));
			}
			// no legs inside: a ghost of mist where they'd be
			if (age % 2 == 0) {
				FxParticle q = p("smoke", pos.add(r(-0.25, 0.25), r(0, 0.5), r(-0.25, 0.25)), new Vec3(0, r(0.005, 0.02), 0));
				if (q != null) q.color(cr(c) * 0.3f, cg(c) * 0.3f, cb(c) * 0.3f).size(0.3f, 0.6f).fade(0.45f, 0f).life(20).unlit();
			}
			if (flare > 0.5f && age % 2 == 0) dot("glow", pos.add(r(-0.6, 0.6), r(0.3, h), r(-0.6, 0.6)), new Vec3(0, 0.05, 0), c, 0.1f, 0f, 0.9f, 10);
		}

		void gleaner(Vec3 pos, float h) {
			if (age % 2 == 0) dot("spark", pos.add(r(-0.2, 0.2), r(0.2, h), r(-0.2, 0.2)), new Vec3(0, r(0, 0.02), 0), 0xFFE27A, 0.06f, 0f, 1f, (int) r(10, 18));
			dot("glow", pos.add(0, h + 0.55, 0), Vec3.ZERO, 0xFFE27A, 0.5f + 0.08f * (float) Math.sin(age * 0.4), 0.4f, 0.55f, 2);
		}

		void echo(Vec3 pos, float h, float flare) {
			// static flickering over its body, and after-images where it was
			for (int i = 0; i < 2; i++) {
				Vec3 at = pos.add(r(-0.3, 0.3), r(0.1, h), r(-0.3, 0.3));
				dot(i == 0 ? "glow" : "spark", at, Vec3.ZERO, i == 0 ? 0xC9D6FF : 0x5A6AFF, 0.05f, 0f, 0.9f, (int) r(3, 7));
			}
			if (last != null && last.distanceTo(pos) > 0.15 && age % 2 == 0) {
				for (int i = 0; i < 6; i++) dot("glow", last.add(r(-0.2, 0.2), i * h / 6, r(-0.2, 0.2)), Vec3.ZERO, 0x7A8AFF, 0.2f, 0.05f, 0.35f, 10);
			}
			if (flare > 0.5f) dot("core", pos.add(0, h * 0.6, 0), Vec3.ZERO, 0xDDE6FF, 0.6f, 0.2f, 0.4f, 3);
		}

		void rival(Vec3 pos, Vec3 fwd, float h, float flare) {
			int c = rgb;
			Vec3 chest = pos.add(0, h * 0.68, 0);
			dot("core", chest, Vec3.ZERO, lighter(c, 0.3f + flare * 0.5f), 0.55f + flare * 0.3f, 0.4f, 0.75f, 2);
			Vec3 visor = pos.add(0, h * 0.9, 0).add(fwd.scale(0.22));
			if (age % 2 == 0) dot("spark", visor.add(r(-0.1, 0.1), 0, r(-0.1, 0.1)), new Vec3(0, r(0.04, 0.1), 0), lighter(c, 0.4f), 0.08f, 0f, 1f, 10);
			// its authority hangs about it
			Vec3 at = pos.add(r(-0.7, 0.7), r(0, h), r(-0.7, 0.7));
			switch (extra) {
				case 1 -> { if (age % 2 == 0) { FxParticle q = dot("drop", pos.add(r(-0.4, 0.4), r(0.6, h), r(-0.4, 0.4)), Vec3.ZERO, 0xB0101A, 0.1f, 0.05f, 1f, 24); if (q != null) q.gravity(0.6f); } }
				case 2 -> dot("spark", at, new Vec3(0, r(0.05, 0.12), 0), age % 3 == 0 ? 0xFFD24A : 0xFF6A1A, 0.1f, 0f, 1f, 14);
				case 3 -> { if (age % 3 == 0) { Vec3 a2 = at.add(r(-0.4, 0.4), r(-0.4, 0.4), r(-0.4, 0.4)); for (int i = 0; i < 4; i++) dot("spark", at.lerp(a2, i / 3.0), Vec3.ZERO, 0xE8F6FF, 0.05f, 0f, 1f, 3); } }
				case 4 -> { if (age % 2 == 0) { FxParticle q = dot("drop", at, new Vec3(r(-0.02, 0.02), -0.01, r(-0.02, 0.02)), 0x5BCF3A, 0.12f, 0.08f, 0.9f, 30); if (q != null) q.gravity(0.08f); } }
				default -> { FxParticle q = dot("glow", at, new Vec3(0, r(0.005, 0.02), 0), 0x7A3AB0, 0.12f, 0.04f, 0.7f, 30); }
			}
			if (flare > 0.5f && age % 2 == 0) dot("glow", pos.add(r(-0.8, 0.8), r(0.3, h), r(-0.8, 0.8)), new Vec3(0, 0.06, 0), c, 0.14f, 0f, 0.9f, 10);
		}

		void offering(Vec3 pos, float h, float flare) {
			Vec3 core = pos.add(0, h * 0.62, 0);
			FxParticle q = p("core", core, Vec3.ZERO);
			if (q != null) q.color(0.08f, 0.02f, 0.12f).size(1.1f + flare * 0.3f, 1f).fade(0.95f, 0.6f).life(2).unlit();
			dot("glow", core, Vec3.ZERO, 0x8A3CFF, 1.4f + flare * 0.5f + 0.1f * (float) Math.sin(age * 0.25), 1f, 0.35f, 2);
			for (int i = 0; i < 2; i++) {
				Vec3 d = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(1.6, 2.6));
				dot("glow", core.add(d), d.scale(-0.07), 0x8A3CFF, 0.07f, 0f, 0.9f, 14);
			}
			if (age % 3 == 0) {
				FxParticle dr = dot("drop", core.add(r(-0.3, 0.3), -0.3, r(-0.3, 0.3)), Vec3.ZERO, 0x3A1060, 0.1f, 0.06f, 0.9f, 22);
				if (dr != null) dr.gravity(0.5f);
			}
		}

		void keeper(Vec3 pos, Vec3 fwd, float h, float flare) {
			boolean rage = state == 3;
			int c = rage ? 0xFF5A3A : rgb;
			// its heart, burning
			Vec3 heart = pos.add(0, h * 0.6, 0).add(fwd.scale(0.25));
			float beat = (float) Math.max(0, Math.sin(age * (rage ? 0.45 : 0.2)));
			dot("core", heart, Vec3.ZERO, lighter(c, 0.3f + 0.4f * beat), 1.2f + beat * 0.6f + flare * 0.5f, 1f, 0.8f, 2);
			if (age % 2 == 0) {
				Vec3 d = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(1.5, 3));
				dot("glow", heart.add(d), d.scale(-0.08), c, 0.12f, 0f, 0.9f, 16);
			}
			// two eyes in the helm
			Vec3 side = new Vec3(fwd.z, 0, -fwd.x);
			Vec3 eyes = pos.add(0, h * 0.88, 0).add(fwd.scale(0.55));
			for (int s = -1; s <= 1; s += 2) dot("glow", eyes.add(side.scale(0.22 * s)), Vec3.ZERO, lighter(c, 0.5f), 0.28f + flare * 0.15f, 0.2f, 1f, 2);
			// its crown throws off sparks; light falls off its armour
			if (age % 2 == 0) dot("spark", pos.add(r(-0.7, 0.7), h + 0.6, r(-0.7, 0.7)), new Vec3(0, r(0.05, 0.12), 0), lighter(c, 0.4f), 0.1f, 0f, 1f, 14);
			if (age % 2 == 0) { FxParticle q = dot("glow", pos.add(r(-1, 1), r(1, h), r(-1, 1)), new Vec3(0, -0.03, 0), c, 0.1f, 0f, 0.8f, 30); }
			// mist round its feet
			if (age % 3 == 0) {
				FxParticle q = p("smoke", pos.add(r(-1.5, 1.5), 0.1, r(-1.5, 1.5)), new Vec3(r(-0.02, 0.02), 0.01, r(-0.02, 0.02)));
				if (q != null) q.color(cr(c) * 0.35f, cg(c) * 0.35f, cb(c) * 0.35f).size(0.8f, 1.6f).fade(0.4f, 0f).life(30).unlit();
			}
			if (state == 4 && age % 2 == 0) pop(pos.add(r(-1, 1), r(0.5, h), r(-1, 1)), c, 0.6f);
			if (flare > 0.5f && age % 2 == 0) dot("glow", pos.add(r(-1.5, 1.5), r(0.5, h), r(-1.5, 1.5)), new Vec3(0, 0.08, 0), c, 0.18f, 0f, 0.9f, 10);
		}
	}
}
