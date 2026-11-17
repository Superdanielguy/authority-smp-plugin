package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.authoritysmp.mod.fx.Effects.*;

/**
 * Sky ultimates. Judgment Tempest / the Zeus form: real glowing lightning (white-hot cores in blue light, branching,
 * flickering), arcs, impacts, the flash-step streak and the storm cloud. Seraphic Descent: wings of glowing feathers,
 * the halo, the beam of light it descends in, and feather bursts.
 */
final class SkyFx {
	private SkyFx() {}

	static final Map<Integer, Zeus> ZEUS = new HashMap<>();
	static final Map<Integer, Storm> STORMS = new HashMap<>();
	static final Map<Integer, Seraph> SERAPHS = new HashMap<>();

	static void clear() {
		ZEUS.clear();
		STORMS.clear();
		SERAPHS.clear();
	}

	static double dist(Vec3 at) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null ? 1e9 : mc.player.position().distanceTo(at);
	}

	static boolean isLocal(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && e == mc.player;
	}

	/** an electric point: white-hot core in blue light */
	static void zap(Vec3 at, float core, float glow, float alpha, int life) {
		FxParticle c = p("core", at);
		if (c != null) c.color(0.92f, 0.97f, 1f).size(core, core * 0.6f).fade(alpha, 0f).life(life);
		FxParticle g = p("glow", at);
		if (g != null) g.color(0.35f, 0.65f, 1f).size(glow, glow * 0.7f).fade(alpha * 0.55f, 0f).life(life);
	}

	/** a jagged lightning path from a to b with `n` segments and sideways jitter `j` */
	static List<Vec3> jagged(Vec3 a, Vec3 b, int n, double j) {
		List<Vec3> pts = new ArrayList<>();
		Vec3 d = b.subtract(a);
		double jx = 0, jy = 0, jz = 0;
		pts.add(a);
		for (int i = 1; i < n; i++) {
			double t = (double) i / n, f = 1 - t;
			jx += r(-j, j);
			jy += r(-j, j) * 0.4;
			jz += r(-j, j);
			pts.add(a.add(d.scale(t)).add(jx * f, jy * f, jz * f));
		}
		pts.add(b);
		return pts;
	}

	static void drawPath(List<Vec3> pts, float core, float glow, float alpha, double step) {
		for (int i = 1; i < pts.size(); i++) {
			Vec3 a = pts.get(i - 1), b = pts.get(i);
			double len = a.distanceTo(b);
			int n = Math.max(1, (int) Math.ceil(len / step));
			for (int k = 0; k < n; k++) zap(a.lerp(b, (double) k / n), core, glow, alpha, 2);
		}
	}

	// ------------------------------------------------------------------ 13: lightning bolt

	static final class Bolt implements Effects.Effect {
		final List<List<Vec3>> paths = new ArrayList<>();
		final Vec3 bottom;
		final int width;
		int age;

		Bolt(Vec3 top, Vec3 bottom, int width) {
			this.bottom = bottom;
			this.width = Math.max(1, Math.min(3, width));
			double len = top.distanceTo(bottom);
			List<Vec3> main = jagged(top, bottom, Math.max(3, (int) (len / 1.1)), 0.9);
			paths.add(main);
			// branches forking off the main bolt
			int forks = 2 + this.width;
			for (int f = 0; f < forks && main.size() > 4; f++) {
				Vec3 s = main.get((int) r(1, main.size() * 0.75));
				Vec3 e = s.add(r(-3, 3), -r(1.5, 4), r(-3, 3));
				paths.add(jagged(s, e, 4, 0.5));
			}
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				FxParticle c = p("core", bottom.add(0, 0.3, 0));
				if (c != null) c.color(0.9f, 0.96f, 1f).size(2f + width * 1.5f, 0.5f).fade(1f, 0f).life(5);
				shakeNear(bottom, 0.5f + width * 0.5f, 30);
				if (dist(bottom) < 40) ScreenFx.flash(0.15f + width * 0.1f, 0xCFE6FF);
			}
			// flicker: bright, dim, bright, then fades
			float a = switch (age) { case 0 -> 1f; case 1 -> 0.45f; case 2 -> 0.95f; case 3 -> 0.6f; default -> 0.3f; };
			float core = 0.12f + width * 0.06f, glow = 0.45f + width * 0.25f;
			for (int i = 0; i < paths.size(); i++) {
				if (i > 0 && age > 2) break;
				float s = i == 0 ? 1f : 0.55f;
				drawPath(paths.get(i), core * s, glow * s, a, 0.35);
			}
			return ++age < 5;
		}
	}

	// ------------------------------------------------------------------ 14: small arc

	static final class Arc implements Effects.Effect {
		final List<Vec3> pts;
		int age;

		Arc(Vec3 a, Vec3 b) {
			pts = jagged(a, b, Math.max(2, (int) (a.distanceTo(b) / 0.35)), 0.22);
		}

		@Override
		public boolean tick(ClientLevel level) {
			drawPath(pts, 0.06f, 0.2f, age == 1 ? 0.5f : 0.95f, 0.18);
			return ++age < 3;
		}
	}

	// ------------------------------------------------------------------ 16: impact

	static final class Shock implements Effects.Effect {
		final Vec3 g;
		final boolean big;
		int age;

		Shock(Vec3 g, boolean big) {
			this.g = g;
			this.big = big;
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				float s = big ? 1.8f : 1f;
				FxParticle c = p("core", g.add(0, 0.4, 0));
				if (c != null) c.color(0.95f, 0.98f, 1f).size(3f * s, 0.4f).fade(1f, 0f).life(6);
				FxParticle gl = p("glow", g.add(0, 0.4, 0));
				if (gl != null) gl.color(0.35f, 0.65f, 1f).size(6f * s, 2f).fade(0.6f, 0f).life(10);
				ring(g.add(0, 0.15, 0), 0.4, big ? 64 : 36, 0.4f * s, 0.55f, 0.8f, 1f, 12, big ? 0.9 : 0.55);
				ring(g.add(0, 0.2, 0), 0.3, big ? 40 : 24, 0.3f, 1f, 0.95f, 0.7f, 8, big ? 0.6 : 0.4);
				for (int i = 0; i < (big ? 60 : 30); i++) {
					Vec3 v = new Vec3(r(-1, 1), r(0.1, 1), r(-1, 1)).normalize().scale(r(0.15, big ? 0.8 : 0.5));
					FxParticle q = p("spark", g.add(0, 0.3, 0), v);
					if (q != null) q.color(0.8f, 0.92f, 1f).size(0.12f, 0f).fade(1f, 0.2f).life((int) r(10, 22)).gravity(0.6f).drag(0.95f).physics(true);
				}
				for (int i = 0; i < (big ? 10 : 5); i++) {
					FxParticle q = p("smoke", g.add(r(-0.6, 0.6), r(0, 0.4), r(-0.6, 0.6)), new Vec3(0, r(0.02, 0.06), 0));
					if (q != null) q.color(0.2f, 0.22f, 0.26f).size(0.5f, 1.6f).fade(0.5f, 0f).life((int) r(25, 40)).unlit();
				}
				debris(level, g, big ? 20 : 8);
				shakeNear(g, big ? 2f : 0.8f, big ? 24 : 14);
			}
			// crackling arcs along the ground after the hit
			if (age < 6) {
				Vec3 a = g.add(r(-1.5, 1.5), 0.1, r(-1.5, 1.5));
				drawPath(jagged(a, a.add(r(-1.2, 1.2), 0.05, r(-1.2, 1.2)), 4, 0.2), 0.05f, 0.18f, 0.8f, 0.2);
			}
			return ++age < 6;
		}
	}

	// ------------------------------------------------------------------ 17: flash step

	static final class Dash implements Effects.Effect {
		final Vec3 a, b;
		int age;

		Dash(Vec3 a, Vec3 b) {
			this.a = a;
			this.b = b;
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				double len = a.distanceTo(b);
				int n = Math.max(2, (int) (len / 0.2));
				Vec3 dir = b.subtract(a).normalize();
				for (int i = 0; i <= n; i++) {
					Vec3 at = a.lerp(b, (double) i / n);
					FxParticle c = p("core", at);
					if (c != null) c.color(0.95f, 0.98f, 1f).size(0.38f, 0f).fade(1f, 0f).life(10);
					FxParticle g = p("glow", at);
					if (g != null) g.color(0.35f, 0.65f, 1f).size(1.1f, 0.2f).fade(0.5f, 0f).life(14);
					if (i % 3 == 0) {
						FxParticle s = p("spark", at, dir.scale(r(0.05, 0.2)).add(r(-0.1, 0.1), r(-0.1, 0.1), r(-0.1, 0.1)));
						if (s != null) s.color(0.85f, 0.95f, 1f).size(0.1f, 0f).fade(1f, 0f).life((int) r(8, 14));
					}
				}
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null && (mc.player.position().distanceTo(a) < 3 || mc.player.position().distanceTo(b) < 3)) {
					ScreenFx.flash(0.35f, 0xCFE6FF);
					ScreenFx.addShake(1f);
				}
			}
			return ++age < 2;
		}
	}

	// ------------------------------------------------------------------ 15: the Zeus form

	static Effects.Effect zeus(int id, int ticks) {
		Zeus z = ZEUS.get(id);
		if (ticks <= 0) {
			if (z != null) z.left = 0;
			return null;
		}
		if (z != null && !z.done) {
			z.left = ticks;
			return null;
		}
		z = new Zeus(id, ticks);
		ZEUS.put(id, z);
		return z;
	}

	static final class Zeus implements Effects.Effect {
		final int id;
		int left, age;
		boolean done;
		Vec3 last;

		Zeus(int id, int ticks) {
			this.id = id;
			this.left = ticks;
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || left-- <= 0) {
				done = true;
				ZEUS.remove(id, this);
				return false;
			}
			Vec3 feet = e.position();
			double h = e.getBbHeight(), sc = Math.min(1, age / 20.0);
			double yaw = Math.toRadians(e.getYRot());
			Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)), back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
			// arcs crawling over the body
			for (int k = 0; k < 2; k++) {
				Vec3 a = feet.add(r(-0.5, 0.5), r(0.1, h), r(-0.5, 0.5));
				drawPath(jagged(a, a.add(r(-0.7, 0.7), r(-0.5, 0.5), r(-0.7, 0.7)), 4, 0.2), 0.05f, 0.18f, 0.9f, 0.18);
			}
			// a golden crown of lightning
			for (int k = 0; k < 5; k++) {
				double a = age * 0.16 + k * Math.PI * 2 / 5;
				Vec3 b = feet.add(Math.cos(a) * 0.42 * sc, h + 0.25, Math.sin(a) * 0.42 * sc);
				FxParticle q = p("glow", b);
				if (q != null) q.color(1f, 0.9f, 0.4f).size(0.2f, 0.1f).fade(0.95f, 0f).life(2);
				if (age % 2 == 0) {
					FxParticle t = p("spark", b, new Vec3(0, r(0.04, 0.1), 0));
					if (t != null) t.color(1f, 0.97f, 0.75f).size(0.08f, 0f).fade(1f, 0f).life(5);
				}
			}
			// a mantle of lightning wings off the shoulders, flickering
			if (age % 2 == 0) {
				for (int s = -1; s <= 1; s += 2) {
					Vec3 sh = feet.add(0, h * 0.78, 0).add(right.scale(0.25 * s));
					for (int j = 0; j < 3; j++) {
						double ang = Math.toRadians(20 + j * 28);
						Vec3 dir = back.scale(Math.cos(ang)).add(right.scale(s * Math.sin(ang))).add(0, 0.55 - j * 0.4, 0);
						drawPath(jagged(sh, sh.add(dir.scale(1.5 * sc)), 3, 0.15), 0.05f, 0.2f, 0.85f, 0.2);
					}
				}
			}
			// blue light around them
			FxParticle halo = p("glow", feet.add(0, h * 0.5, 0));
			if (halo != null) halo.color(0.35f, 0.65f, 1f).size(3f, 3f).fade(0.14f, 0f).life(2);
			// afterimage wake when moving fast
			if (last != null && feet.distanceTo(last) > 0.25) {
				for (int k = 0; k < 4; k++) {
					Vec3 at = last.lerp(feet, k / 4.0).add(r(-0.2, 0.2), r(0.2, h), r(-0.2, 0.2));
					FxParticle q = p("glow", at);
					if (q != null) q.color(0.5f, 0.8f, 1f).size(0.35f, 0f).fade(0.7f, 0f).life(12);
				}
			}
			last = feet;
			if (isLocal(e)) ScreenFx.holdVignette(0.22f, 0x7FC4FF);
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 18: the storm cloud

	static Effects.Effect storm(int id, Vec3 at, float radius, float height, int windup, int ticks) {
		Storm s = STORMS.get(id);
		if (ticks <= 0) {
			if (s != null) s.ending = true;
			return null;
		}
		if (s != null && !s.done) return null;
		s = new Storm(id, at, radius, height, windup, ticks);
		STORMS.put(id, s);
		return s;
	}

	static final class Storm implements Effects.Effect {
		final int id, windup, total;
		final float radius, height;
		/** where the storm was called: it stays there */
		final Vec3 c;
		int age;
		boolean ending, done;

		Storm(int id, Vec3 c, float radius, float height, int windup, int total) {
			this.id = id;
			this.c = c;
			this.radius = radius;
			this.height = height;
			this.windup = Math.max(1, windup);
			this.total = total;
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (ending || age > total + 40) {
				done = true;
				STORMS.remove(id, this);
				return false;
			}
			Vec3 top = c.add(0, height, 0);
			double grow = Math.min(1, (double) age / windup);
			// the cloud: dark, heavy, slowly turning
			int n = (int) (14 * grow) + 2;
			for (int i = 0; i < n; i++) {
				double a = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * radius * (0.4 + 0.6 * grow);
				Vec3 at = top.add(Math.cos(a) * d, r(-1.5, 1.5), Math.sin(a) * d);
				Vec3 tan = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.08);
				FxParticle q = p("smoke", at, tan);
				float sh = (float) r(0.08, 0.18);
				if (q != null) q.color(sh, sh + 0.02f, sh + 0.06f).size((float) r(3, 5), (float) r(5, 7)).fade(0.55f, 0f).life((int) r(30, 50)).unlit();
			}
			// lightning flickering inside the cloud
			if (age % 5 == 0 || r(0, 1) < 0.1) {
				double a = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * radius * grow;
				Vec3 at = top.add(Math.cos(a) * d, r(-1, 1), Math.sin(a) * d);
				FxParticle q = p("glow", at);
				if (q != null) q.color(0.6f, 0.8f, 1f).size((float) r(5, 9), 2f).fade(0.45f, 0f).life(3);
				if (r(0, 1) < 0.5) drawPath(jagged(at, at.add(r(-5, 5), r(-1, 1), r(-5, 5)), 6, 0.6), 0.1f, 0.4f, 0.8f, 0.4);
			}
			// static rising off the ground under it
			if (age % 2 == 0) {
				double a = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * radius;
				FxParticle q = p("spark", c.add(Math.cos(a) * d, 0.1, Math.sin(a) * d), new Vec3(0, r(0.05, 0.15), 0));
				if (q != null) q.color(0.7f, 0.88f, 1f).size(0.1f, 0f).fade(1f, 0f).life((int) r(10, 20));
			}
			// everyone under it: the sky goes dark
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				double dx = mc.player.getX() - c.x, dz = mc.player.getZ() - c.z;
				if (dx * dx + dz * dz < radius * radius) ScreenFx.holdVignette((float) (0.4 * grow), 0x0B1630);
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 19: Seraphic Descent wings

	static Effects.Effect seraph(int id, int state) {
		Seraph s = SERAPHS.get(id);
		if (state == 0) {
			if (s != null) s.ending = true;
			return null;
		}
		boolean fresh = s == null || s.done;
		if (fresh) {
			s = new Seraph(id);
			SERAPHS.put(id, s);
		}
		if (state == 2) s.glide = true;
		else if (state == 1) s.glide = false;
		else if (state == 3) {
			s.glide = false;
			s.flap = 12;
		} else if (state == 4) s.descend = 0;
		return fresh ? s : null;
	}

	static final class Seraph implements Effects.Effect {
		final int id;
		int age, flap, descend = -1;
		boolean glide, ending, done;

		Seraph(int id) { this.id = id; }

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || ending || age > 20 * 600) {
				if (e != null) fade(e);
				done = true;
				SERAPHS.remove(id, this);
				return false;
			}
			Vec3 c = e.position();
			int t = age;
			double sc = Math.min(1, age / 20.0);
			double fl = flap > 0 ? flap : 0;
			if (flap > 0) flap--;
			wings(e, c, t, sc, glide, fl);
			halo(e, c, t);
			if (descend >= 0) descent(level, e, c);
			if (glide) {
				// streams of light off the wingtips
				double yaw = Math.toRadians(e.getYRot());
				Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)), back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
				for (int s = -1; s <= 1; s += 2) {
					Vec3 tip = c.add(right.scale(2.45 * s)).add(back.scale(0.6)).add(0, 1.9, 0);
					FxParticle q = p("glow", tip);
					if (q != null) q.color(1f, 0.97f, 0.85f).size(0.35f, 0f).fade(0.8f, 0f).life(22);
				}
			}
			age++;
			return true;
		}

		/** the same wing shape as the plugin's, made of glowing feathers */
		void wings(Entity e, Vec3 c, int t, double sc, boolean glide, double fl) {
			double yaw = e.getYRot();
			double rx = -cosd(yaw), rz = -sind(yaw), bx = sind(yaw), bz = -cosd(yaw);
			double w = 0.5 - 0.5 * cosd(t * 11.25);
			double cm = w, alpha = 14 - 28 * w, phi = 30, ry = e.isCrouching() ? 1.1 : 1.35;
			if (fl > 0) {
				double sw = sind(t * 55);
				alpha = (22 + fl) * sw - 8;
				cm = 0.5 - 0.5 * sw;
			}
			if (glide) {
				phi = 8;
				alpha = 5 * sind(t * 10);
				cm = 0.15 * w;
			}
			double phi2 = phi - 10 * cm;
			for (int s = 1; s >= -1; s -= 2) {
				for (int f = 0; f < 8; f++) {
					double th = 55 - 9 * f + alpha;
					double len = (1.2 + 1.4 * sind(22.5 * (f + 0.5))) * sc;
					for (int k = 1; k <= 6; k++) {
						double uu0 = k / 6.0, uu = uu0 * uu0, rr = uu0 * len;
						double hh = rr * cosd(th), vv = rr * sind(th) - 0.35 * uu * sc;
						hh = hh * (1 - 0.42 * cm * uu);
						vv = vv - 0.15 * cm * uu * sc;
						double pc = phi2 - 60 * cm * uu;
						double xr = s * (0.25 + hh * cosd(pc)), zb = 0.25 + hh * sind(pc);
						Vec3 at = c.add(rx * xr + bx * zb, ry + vv, rz * xr + bz * zb);
						FxParticle q = p("glow", at);
						float gold = (float) uu0;
						// a soft glow round the plugin's wing particles, so the feathers shine
						if (q != null) q.color(1f, 1f - 0.12f * gold, 1f - 0.55f * gold).size(0.3f + 0.1f * (float) uu0, 0.2f).fade(0.32f, 0.1f).life(2);
						if (k == 6 && age % 3 == 0) {
							FxParticle tip = p("core", at);
							if (tip != null) tip.color(1f, 0.95f, 0.75f).size(0.14f, 0f).fade(1f, 0f).life(4);
						}
					}
				}
			}
			// a soft light behind the wings
			FxParticle back = p("glow", c.add(bx * 0.5, ry + 0.4, bz * 0.5));
			if (back != null) back.color(1f, 0.92f, 0.65f).size((float) (3.5 * sc), (float) (3.5 * sc)).fade(0.12f, 0f).life(2);
		}

		void halo(Entity e, Vec3 c, int t) {
			double hy = (e.isCrouching() ? 1.95 : 2.2) + 0.05 * sind(t * 9);
			for (int k = 0; k < 20; k++) {
				double a = Math.toRadians(k * 18 + t * 6);
				FxParticle q = p("glow", c.add(0.45 * Math.cos(a), hy, 0.45 * Math.sin(a)));
				if (q != null) q.color(1f, 0.85f, 0.4f).size(0.22f, 0.15f).fade(0.4f, 0.1f).life(2);
			}
			FxParticle g = p("glow", c.add(0, hy, 0));
			if (g != null) g.color(1f, 0.9f, 0.55f).size(1.2f, 1.2f).fade(0.18f, 0f).life(2);
		}

		/** cast: a beam of light comes down from the sky onto them, with feathers falling through it */
		void descent(ClientLevel level, Entity e, Vec3 c) {
			int d = descend++;
			if (d > 30) {
				descend = -1;
				return;
			}
			double reach = Math.min(1, d / 6.0), top = 30;
			float fadeA = d < 20 ? 1f : (30 - d) / 10f;
			for (int i = 0; i < 24; i++) {
				double y = top - top * reach * i / 24.0;
				Vec3 at = c.add(r(-0.15, 0.15), y, r(-0.15, 0.15));
				FxParticle q = p("glow", at);
				if (q != null) q.color(1f, 0.92f, 0.6f).size(1.6f, 1.4f).fade(0.25f * fadeA, 0f).life(2);
				FxParticle k = p("core", at);
				if (k != null) k.color(1f, 1f, 0.9f).size(0.35f, 0.3f).fade(0.9f * fadeA, 0f).life(2);
			}
			if (d == 6) {
				ring(c.add(0, 0.15, 0), 0.4, 48, 0.4f, 1f, 0.9f, 0.6f, 14, 0.6);
				FxParticle f = p("core", c.add(0, 1, 0));
				if (f != null) f.color(1f, 0.97f, 0.85f).size(5f, 0.5f).fade(0.9f, 0f).life(8);
				shakeNear(c, 1.2f, 20);
				if (dist(c) < 30) ScreenFx.flash(0.4f, 0xFFF0C0);
			}
			if (d < 24) feather(c.add(r(-1.5, 1.5), r(2, 8), r(-1.5, 1.5)), new Vec3(r(-0.02, 0.02), -0.03, r(-0.02, 0.02)));
		}

		void fade(Entity e) {
			Vec3 c = e.position().add(0, 1.3, 0);
			for (int i = 0; i < 26; i++) feather(c.add(r(-1, 1), r(-0.5, 0.8), r(-1, 1)), new Vec3(r(-0.15, 0.15), r(0, 0.15), r(-0.15, 0.15)));
		}
	}

	static double cosd(double d) { return Math.cos(Math.toRadians(d)); }

	static double sind(double d) { return Math.sin(Math.toRadians(d)); }

	/** a soft glowing feather drifting down */
	static void feather(Vec3 at, Vec3 v) {
		FxParticle q = p("glow", at, v);
		if (q != null) q.color(1f, (float) r(0.92, 1), (float) r(0.75, 0.95)).size((float) r(0.12, 0.2), 0.04f).fade(0.95f, 0f).life((int) r(30, 55)).gravity(0.03f).drag(0.92f);
	}

	// ------------------------------------------------------------------ 20: feather bursts

	static final class Feathers implements Effects.Effect {
		final Vec3 at;
		final int kind;

		Feathers(Vec3 at, int kind) {
			this.at = at;
			this.kind = kind;
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (kind == 2) {
				// smash: golden shockwave, a pillar of light and feathers everywhere
				FxParticle c = p("core", at.add(0, 0.5, 0));
				if (c != null) c.color(1f, 0.95f, 0.75f).size(4.5f, 0.4f).fade(1f, 0f).life(7);
				ring(at.add(0, 0.15, 0), 0.5, 60, 0.5f, 1f, 0.85f, 0.45f, 14, 0.85);
				ring(at.add(0, 0.25, 0), 0.4, 36, 0.35f, 1f, 1f, 0.95f, 10, 0.55);
				for (int h = 0; h < 12; h++) {
					FxParticle q = p("glow", at.add(0, h * 0.5, 0), new Vec3(0, 0.05, 0));
					if (q != null) q.color(1f, 0.92f, 0.6f).size(1.2f - h * 0.07f, 0f).fade(0.5f, 0f).life(12);
				}
				for (int i = 0; i < 40; i++) feather(at.add(0, 0.6, 0), new Vec3(r(-1, 1), r(0.2, 1), r(-1, 1)).normalize().scale(r(0.15, 0.5)));
				debris(level, at, 18);
				shakeNear(at, 1.8f, 18);
				if (dist(at) < 8) ScreenFx.flash(0.35f, 0xFFE9B0);
			} else {
				// jump: a beat of the wings throws off a ring of light and feathers
				ring(at.add(0, 0.2, 0), 0.4, 32, 0.35f, 1f, 0.97f, 0.85f, 10, 0.45);
				for (int i = 0; i < 20; i++) {
					double a = Math.PI * 2 * i / 20;
					feather(at.add(0, 1, 0), new Vec3(Math.cos(a) * r(0.15, 0.3), r(-0.05, 0.1), Math.sin(a) * r(0.15, 0.3)));
				}
			}
			return false;
		}
	}
}
