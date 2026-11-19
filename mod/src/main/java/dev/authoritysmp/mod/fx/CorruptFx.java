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
 * Corruption's Corrosion: a spat ball of swirling violet acid that drips and trails as it arcs, bursting into a
 * bubbling, fuming pool that eats at whoever stands in it.
 */
final class CorruptFx {
	private CorruptFx() {}

	static final int VIOLET = 0xA43CFF, ACID = 0xD08CFF, DARK = 0x5A1690;

	static final Map<Integer, Shot> SHOTS = new HashMap<>();

	static void clear() { SHOTS.clear(); }

	static boolean isLocal(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && e == mc.player;
	}

	/** droplets of acid flung out of a point */
	static void splash(Vec3 at, int n, double speed) {
		for (int i = 0; i < n; i++) {
			Vec3 v = new Vec3(r(-1, 1), r(0.2, 1.3), r(-1, 1)).normalize().scale(r(0.12, speed));
			FxParticle d = p("drop", at, v);
			if (d == null) return;
			float k = (float) r(0.55, 1);
			d.color(0.55f * k, 0.12f * k, 0.85f * k).size((float) r(0.07, 0.15), 0.04f).fade(1f, 0.6f).life((int) r(25, 50)).gravity(0.9f).drag(0.96f).physics(true);
		}
	}

	static void fume(Vec3 at, double up) {
		FxParticle s = p("smoke", at, new Vec3(r(-0.02, 0.02), up, r(-0.02, 0.02)));
		if (s != null) s.color(0.32f, 0.08f, 0.45f).size(0.35f, 1.2f).fade(0.45f, 0f).life((int) r(25, 45)).unlit();
	}

	// ------------------------------------------------------------------ 52: the acid ball in flight

	/** the plugin sends where the ball is every tick; this one keeps drawing it between those */
	static Effects.Effect shot(int id, Vec3 at) {
		Shot s = SHOTS.get(id);
		if (s != null && !s.done) {
			s.push(at);
			return null;
		}
		s = new Shot(id, at);
		SHOTS.put(id, s);
		return s;
	}

	static final class Shot implements Effects.Effect, Shade.Shaded {
		final int id;
		final List<Vec3> trail = new ArrayList<>();
		Vec3 prev, cur;
		int age, idle;
		boolean done;

		Shot(int id, Vec3 at) {
			this.id = id;
			prev = cur = at;
			trail.add(at);
		}

		void push(Vec3 at) {
			prev = cur;
			cur = at;
			trail.add(at);
			if (trail.size() > 7) trail.remove(0);
			idle = 0;
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				Shade.flash(cur, 1.6, VIOLET, 6);
				splash(cur, 8, 0.25);
			}
			if (++idle > 3) {
				done = true;
				SHOTS.remove(id, this);
				return false;
			}
			// acid dripping off it and a wisp of fumes behind
			if (rnd().nextFloat() < 0.8f) {
				FxParticle d = p("drop", cur, new Vec3(r(-0.03, 0.03), -0.02, r(-0.03, 0.03)));
				if (d != null) d.color(0.6f, 0.15f, 0.9f).size(0.12f, 0.05f).life(30).gravity(0.9f).physics(true);
			}
			if (age % 2 == 0) fume(cur, 0.02);
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			if (done) return;
			Vec3 at = prev.lerp(cur, pt);
			double t = age + pt;
			b.billboard(Shade.Kind.GLOW, at, 2.4, 0, 0, Shade.argb(VIOLET, 0.75));
			b.billboard(Shade.Kind.ORB, at, 1.0, t * 0.12, id & 511, Shade.argb(VIOLET, 0.95));
			// a tapering smear of acid-light along where it's been
			Vec3 last = at;
			for (int i = trail.size() - 2, k = 0; i >= 0; i--, k++) {
				Vec3 q = trail.get(i);
				double w = 0.55 * (1 - k / 7.0);
				b.beam(Shade.Kind.BEAM, q, last, w, (int) (q.distanceTo(last) * 10), Shade.argb(VIOLET, 0.85 * (1 - k / 7.0)));
				last = q;
			}
		}
	}

	// ------------------------------------------------------------------ 53: the acid pool

	static final class Pool implements Effects.Effect, Shade.Shaded {
		final Vec3 c;
		final double radius;
		final int ticks, seed;
		int age;

		Pool(ClientLevel level, Vec3 at, double radius, int ticks) {
			Vec3 g = ground(level, at.add(0, 0.2, 0));
			this.c = g.distanceTo(at) < 3 ? g : at;
			this.radius = Math.max(0.6, radius);
			this.ticks = Math.max(10, ticks);
			this.seed = (int) r(0, 900);
		}

		float alpha(double t) {
			return (float) Math.min(1, Math.min(t / 5, (ticks - t) / 20));
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age >= ticks) return false;
			if (age == 0) {
				// the splash: a violet flash, a ring of acid over the ground, droplets everywhere
				Shade.flash(c.add(0, 0.6, 0), 3.5 + radius, VIOLET, 9);
				Shade.shock(c, radius * 3, 12, VIOLET, 70);
				Shade.bill(Shade.Kind.RING, c.add(0, 0.5, 0), 9, ACID).size(0.4, radius * 2.6).alpha(1, 0).param(100).start();
				splash(c.add(0, 0.3, 0), 50, 0.6);
				for (int i = 0; i < 10; i++) fume(c.add(r(-radius, radius), 0.1, r(-radius, radius)), r(0.02, 0.06));
				shakeNear(c, 0.7f, 10);
			}
			float a = alpha(age);
			double rr = radius * 1.25;
			// bubbles swelling and popping all over the surface
			if (rnd().nextFloat() < 0.7f * a) {
				double an = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * rr;
				Vec3 at = c.add(Math.cos(an) * d, 0.06, Math.sin(an) * d);
				Shade.bill(Shade.Kind.GLOW, at.add(0, 0.08, 0), (int) r(5, 9), ACID).size(0.1, r(0.35, 0.6)).alpha(0.9f, 0).start();
				if (rnd().nextFloat() < 0.5f) {
					FxParticle q = p("drop", at, new Vec3(r(-0.04, 0.04), r(0.08, 0.16), r(-0.04, 0.04)));
					if (q != null) q.color(0.65f, 0.2f, 0.95f).size(0.08f, 0.03f).life(14).gravity(0.9f).physics(true);
				}
			}
			// toxic fumes rising off it
			if (age % 2 == 0 && rnd().nextFloat() < a) {
				double an = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * rr;
				fume(c.add(Math.cos(an) * d, 0.15, Math.sin(an) * d), r(0.015, 0.04));
			}
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				double dx = mc.player.getX() - c.x, dz = mc.player.getZ() - c.z;
				if (dx * dx + dz * dz < rr * rr && Math.abs(mc.player.getY() - c.y) < 2) ScreenFx.holdVignette(0.35f * a, 0x4A0C70);
			}
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			double t = age + pt;
			float a = alpha(t);
			if (a <= 0) return;
			Vec3 g = c.add(0, 0.035, 0);
			// the pool itself (two splats of acid on top of each other), a faint rune circle eaten into the ground under
			// it, and a low haze of fumes round its edge
			b.flat(Shade.Kind.SIGIL, c.add(0, 0.025, 0), radius * 1.55, t * 0.008, 1, Shade.argb(DARK, 0.5 * a));
			b.flat(Shade.Kind.BLOOD, g, radius * 1.35, seed * 0.01, seed, Shade.argb(0x8A28D0, 0.92 * a));
			b.flat(Shade.Kind.BLOOD, g.add(0, 0.008, 0), radius * 0.9, -seed * 0.02, seed + 211, Shade.argb(0xB050FF, 0.7 * a));
			b.flat(Shade.Kind.GLOW, g.add(0, 0.012, 0), radius * 1.2, 0, 0, Shade.argb(VIOLET, 0.35 * a * (0.8 + 0.2 * Math.sin(t * 0.2))));
			b.cylinder(Shade.Kind.AURA, c, radius * 1.15, 0.9, 28, seed, Shade.argb(VIOLET, 0.32 * a));
		}
	}

	// ------------------------------------------------------------------ 54: someone being eaten by the acid

	static final class Corrode implements Effects.Effect, Shade.Shaded {
		final int id, ticks;
		int age;

		Corrode(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			if (age == 0) {
				splash(e.position().add(0, e.getBbHeight() * 0.5, 0), 14, 0.3);
				if (isLocal(e)) ScreenFx.flash(0.4f, 0x4A0C70);
			}
			// acid running down them, hissing as it eats at their armour
			if (rnd().nextFloat() < 0.6f) {
				Vec3 at = e.position().add(r(-0.3, 0.3), e.getBbHeight() * r(0.3, 0.95), r(-0.3, 0.3));
				FxParticle d = p("drop", at, new Vec3(0, -0.03, 0));
				if (d != null) d.color(0.6f, 0.15f, 0.9f).size(0.09f, 0.04f).life(20).gravity(0.6f).physics(true);
			}
			if (age % 3 == 0) fume(e.position().add(r(-0.3, 0.3), e.getBbHeight() * r(0.2, 0.9), r(-0.3, 0.3)), 0.03);
			if (isLocal(e)) ScreenFx.holdVignette(0.25f * (1 - (float) age / ticks), 0x4A0C70);
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || Shade.selfView(e)) return;
			double t = age + pt;
			float a = (float) Math.min(1, Math.min(t / 4, (ticks - t) / 10));
			b.cylinder(Shade.Kind.AURA, Shade.pos(e, pt), 0.55, e.getBbHeight() * 1.05, 14, id % 300, Shade.argb(VIOLET, 0.4 * a));
		}
	}
}
