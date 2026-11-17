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
 * The other Wrath blood techniques: Sanguine Siphoning (a crimson vortex, glowing blood streams pulled out of the
 * victims into the caster), Scarlet Undulation (a burning red eye that leaves a streak, crimson afterimages, blood
 * blinks), and Bloodflow Reversal (a spiral of blood that becomes a ring where blood falls upwards, cursing the caught).
 */
final class Blood {
	private Blood() {}

	static final Map<Integer, Scarlet> SCARLET = new HashMap<>();

	static void clear() { SCARLET.clear(); }

	static boolean isLocal(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && e == mc.player;
	}

	static FxParticle crimson(String sprite, Vec3 at, Vec3 v, float bright) {
		FxParticle q = p(sprite, at, v);
		return q == null ? null : q.color(0.55f + 0.45f * bright, 0.02f + 0.18f * bright * bright, 0.04f + 0.12f * bright * bright);
	}

	static Vec3 chest(Entity e) { return e.position().add(0, e.getBbHeight() * 0.6, 0); }

	// ------------------------------------------------------------------ 21: Sanguine Siphoning cast

	static final class Sanguine implements Effects.Effect {
		final int id, ticks;
		int age;

		Sanguine(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			Vec3 c = chest(e);
			if (age == 0) {
				// a crimson pulse marks the reach (10 blocks)
				ring(e.position().add(0, 0.15, 0), 0.6, 60, 0.45f, 0.9f, 0.03f, 0.05f, 14, 0.75);
				FxParticle f = p("core", c);
				if (f != null) f.color(1f, 0.3f, 0.3f).size(2.8f, 0.3f).fade(0.9f, 0f).life(6);
				shakeNear(c, 0.6f, 12);
				if (isLocal(e)) ScreenFx.flash(0.4f);
			}
			// a vortex of blood motes spiralling in from the edge of its reach
			for (int i = 0; i < 10; i++) {
				double a = r(0, Math.PI * 2), d = r(3, 10);
				Vec3 at = c.add(Math.cos(a) * d, r(-1, 1.5), Math.sin(a) * d);
				Vec3 in = c.subtract(at).normalize().scale(r(0.25, 0.45));
				Vec3 sw = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.2);
				FxParticle q = crimson("glow", at, in.add(sw), (float) r(0.2, 1));
				if (q != null) q.size((float) r(0.15, 0.28), 0.03f).fade(0.9f, 0.2f).life((int) r(12, 20)).drag(0.95f);
			}
			// a beating heart of blood in their chest
			float beat = (float) Math.pow(Math.max(0, Math.sin(age * 0.6)), 4);
			FxParticle h = crimson("glow", c, Vec3.ZERO, 0.6f);
			if (h != null) h.size(1.2f + beat * 1.4f, 0.8f).fade(0.35f + beat * 0.3f, 0f).life(3);
			if (isLocal(e)) ScreenFx.holdVignette(0.25f + beat * 0.15f);
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 22: a blood stream from a victim into the caster

	static final class Drain implements Effects.Effect {
		final int from, to, ticks;
		final List<double[]> beads = new ArrayList<>();
		final double side;
		int age;

		Drain(int from, int to, int ticks) {
			this.from = from;
			this.to = to;
			this.ticks = Math.max(1, ticks);
			this.side = r(-1, 1);
		}

		Vec3 at(Vec3 a, Vec3 b, double t) {
			// a curve that bows out to one side and up
			Vec3 mid = a.lerp(b, 0.5).add(0, 1.2, 0).add(Effects.side(b.subtract(a)).scale(side * 1.5));
			double u = 1 - t;
			return a.scale(u * u).add(mid.scale(2 * u * t)).add(b.scale(t * t));
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity a = level.getEntity(from), b = level.getEntity(to);
			if (a == null || b == null || (age >= ticks && beads.isEmpty())) return false;
			Vec3 pa = chest(a), pb = chest(b);
			if (age < ticks) {
				beads.add(new double[]{0, r(0.07, 0.11)});
				if (age % 2 == 0) bloodSplash(level, pa, 2, 0.15);
			}
			for (int i = beads.size() - 1; i >= 0; i--) {
				double[] bd = beads.get(i);
				Vec3 now = at(pa, pb, bd[0]);
				FxParticle core = crimson("glow", now, Vec3.ZERO, 0.9f);
				if (core != null) core.size(0.32f, 0.1f).fade(1f, 0f).life(4);
				FxParticle drop = crimson("drop", now, new Vec3(0, -0.02, 0), 0.3f);
				if (drop != null) drop.size(0.14f, 0.05f).fade(0.9f, 0f).life(8).gravity(0.3f);
				bd[0] += bd[1];
				if (bd[0] >= 1) {
					beads.remove(i);
					FxParticle pulse = crimson("glow", pb, Vec3.ZERO, 1f);
					if (pulse != null) pulse.size(0.9f, 0.1f).fade(0.7f, 0f).life(5);
				}
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 23: the bite (first time a victim is siphoned)

	static final class Bite implements Effects.Effect {
		final int id;

		Bite(int id) { this.id = id; }

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null) return false;
			Vec3 c = chest(e);
			bloodSplash(level, c, 24, 0.45);
			FxParticle f = p("core", c);
			if (f != null) f.color(1f, 0.85f, 0.85f).size(1.6f, 0.2f).fade(0.9f, 0f).life(4);
			ring(c, 0.3, 20, 0.3f, 1f, 0.08f, 0.1f, 8, 0.3);
			if (isLocal(e)) {
				ScreenFx.flash(0.6f);
				ScreenFx.addShake(1.2f);
			}
			return false;
		}
	}

	// ------------------------------------------------------------------ 24: Scarlet Undulation

	static Effects.Effect scarlet(int id, boolean on) {
		Scarlet s = SCARLET.get(id);
		if (!on) {
			if (s != null) s.ending = true;
			return null;
		}
		if (s != null && !s.done) return null;
		s = new Scarlet(id);
		SCARLET.put(id, s);
		return s;
	}

	static final class Scarlet implements Effects.Effect {
		final int id;
		int age;
		boolean ending, done;
		Vec3 last;

		Scarlet(int id) { this.id = id; }

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || ending || !e.isAlive()) {
				done = true;
				SCARLET.remove(id, this);
				return false;
			}
			Vec3 look = e.getLookAngle();
			Vec3 right = Effects.side(look).scale(-1);
			Vec3 eye = e.getEyePosition().add(look.scale(0.28)).add(right.scale(0.11));
			if (age == 0) {
				for (int i = 0; i < 30; i++) {
					FxParticle q = crimson("glow", eye, new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(0.05, 0.25)), (float) r(0.3, 1));
					if (q != null) q.size(0.2f, 0f).fade(1f, 0f).life((int) r(8, 16)).drag(0.9f);
				}
				if (isLocal(e)) ScreenFx.flash(0.5f);
			}
			// the burning right eye, leaving a streak when the head turns
			FxParticle core = p("core", eye);
			if (core != null) core.color(1f, 0.35f, 0.3f).size(0.16f, 0.1f).fade(1f, 0f).life(3);
			FxParticle glow = crimson("glow", eye, Vec3.ZERO, 0.8f);
			if (glow != null) glow.size(0.45f, 0.05f).fade(0.8f, 0f).life(9);
			// a red haze clinging to them
			if (age % 2 == 0) {
				Vec3 at = e.position().add(r(-0.4, 0.4), r(0, e.getBbHeight()), r(-0.4, 0.4));
				FxParticle h = crimson("smoke", at, new Vec3(0, 0.02, 0), 0.1f);
				if (h != null) h.size(0.25f, 0.7f).fade(0.4f, 0f).life(18).unlit();
			}
			// crimson afterimages when they move fast
			Vec3 pos = e.position();
			if (last != null && pos.distanceTo(last) > 0.3) {
				for (int i = 0; i < 6; i++) {
					Vec3 at = last.add(r(-0.25, 0.25), r(0.1, e.getBbHeight()), r(-0.25, 0.25));
					FxParticle q = crimson("glow", at, Vec3.ZERO, 0.4f);
					if (q != null) q.size(0.3f, 0f).fade(0.6f, 0f).life(10);
				}
			}
			last = pos;
			if (isLocal(e)) ScreenFx.holdVignette(0.2f);
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 25: blood blink (teleport behind the target)

	static final class Blink implements Effects.Effect {
		final Vec3 a, b;

		Blink(Vec3 a, Vec3 b) {
			this.a = a;
			this.b = b;
		}

		@Override
		public boolean tick(ClientLevel level) {
			// a crimson silhouette left where they stood
			for (int i = 0; i < 30; i++) {
				Vec3 at = a.add(r(-0.3, 0.3), r(-1, 0.8), r(-0.3, 0.3));
				FxParticle q = crimson("glow", at, new Vec3(0, r(0.01, 0.04), 0), (float) r(0, 0.6));
				if (q != null) q.size(0.3f, 0f).fade(0.8f, 0f).life((int) r(12, 22));
			}
			// the streak between
			double len = a.distanceTo(b);
			int n = Math.max(2, (int) (len / 0.25));
			for (int i = 0; i <= n; i++) {
				Vec3 at = a.lerp(b, (double) i / n);
				FxParticle q = crimson("glow", at, Vec3.ZERO, 0.9f);
				if (q != null) q.size(0.35f, 0f).fade(0.9f, 0f).life(8);
			}
			// arrival burst
			bloodSplash(level, b, 16, 0.35);
			ring(b.add(0, -0.9, 0), 0.3, 24, 0.3f, 1f, 0.05f, 0.08f, 8, 0.35);
			FxParticle f = p("core", b);
			if (f != null) f.color(1f, 0.4f, 0.35f).size(1.8f, 0.2f).fade(0.9f, 0f).life(4);
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && (mc.player.position().distanceTo(b) < 2.5)) {
				ScreenFx.flash(0.45f);
				ScreenFx.addShake(1f);
			}
			return false;
		}
	}

	// ------------------------------------------------------------------ 26: a small blood burst (Scarlet hits and jumps)

	static final class Burst implements Effects.Effect {
		final Vec3 at;
		final float power;

		Burst(Vec3 at, float power) {
			this.at = at;
			this.power = power;
		}

		@Override
		public boolean tick(ClientLevel level) {
			bloodSplash(level, at, (int) (10 + 20 * power), 0.25 + 0.3 * power);
			FxParticle f = crimson("glow", at, Vec3.ZERO, 1f);
			if (f != null) f.size(1.2f + 1.5f * power, 0.2f).fade(0.8f, 0f).life(5);
			ring(at, 0.25, 18, 0.28f, 1f, 0.05f, 0.08f, 7, 0.25 + 0.2 * power);
			shakeNear(at, 0.3f + 0.5f * power, 6);
			return false;
		}
	}

	// ------------------------------------------------------------------ 27: Bloodflow Reversal

	static final class Bloodflow implements Effects.Effect {
		final Vec3 c;
		final float radius;
		final int expand, hold;
		int age;

		Bloodflow(Vec3 c, float radius, int expand, int hold) {
			this.c = c;
			this.radius = radius;
			this.expand = Math.max(1, expand);
			this.hold = hold;
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				FxParticle f = p("core", c.add(0, 1, 0));
				if (f != null) f.color(1f, 0.3f, 0.3f).size(3.5f, 0.3f).fade(0.9f, 0f).life(6);
				bloodSplash(level, c.add(0, 0.3, 0), 40, 0.5);
				debris(level, c.add(0, 0.2, 0), 14);
				shakeNear(c, 1f, 16);
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null && mc.player.position().distanceTo(c) < 3) ScreenFx.flash(0.5f);
			}
			if (age < expand) {
				// eight arms of blood spiral out over the ground
				double rr = radius * (age + 1) / expand;
				for (int j = 0; j < 8; j++) {
					double a = Math.toRadians(j * 45 + age * 64);
					Vec3 at = c.add(Math.cos(a) * rr, 0.12, Math.sin(a) * rr);
					FxParticle q = crimson("glow", at, new Vec3(0, 0.01, 0), 0.8f);
					if (q != null) q.size(0.5f, 0.1f).fade(1f, 0f).life(14);
					FxParticle d = crimson("drop", at, new Vec3(r(-0.04, 0.04), r(0.05, 0.12), r(-0.04, 0.04)), 0.2f);
					if (d != null) d.size(0.12f, 0.05f).fade(1f, 0.6f).life(20).gravity(0.8f).physics(true);
				}
				// a dark pool spreading under it
				if (age % 2 == 0) {
					double a = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * rr;
					FxParticle q = crimson("smoke", c.add(Math.cos(a) * d, 0.05, Math.sin(a) * d), Vec3.ZERO, 0f);
					if (q != null) q.size(0.8f, 1.6f).fade(0.5f, 0f).life(40).unlit();
				}
			} else if (age < expand + hold) {
				int k = age - expand;
				if (k == 0) {
					// the reversal: the ring snaps shut and the blood starts falling upwards
					ring(c.add(0, 0.2, 0), radius, 80, 0.55f, 1f, 0.1f, 0.12f, 10, -0.05);
					FxParticle f = crimson("glow", c.add(0, 1, 0), Vec3.ZERO, 1f);
					if (f != null) f.size(radius * 2.2f, 2f).fade(0.35f, 0f).life(10);
					shakeNear(c, 1.4f, 16);
				}
				// the ring of blood turning
				for (int i = 0; i < 48; i++) {
					double a = Math.PI * 2 * i / 48 + k * 0.08;
					double pulse = 0.5 + 0.5 * Math.sin(a * 4 - k * 0.4);
					Vec3 at = c.add(Math.cos(a) * radius, 0.15, Math.sin(a) * radius);
					FxParticle q = crimson("glow", at, Vec3.ZERO, (float) pulse);
					if (q != null) q.size(0.3f + 0.15f * (float) pulse, 0.2f).fade(0.85f, 0f).life(2);
				}
				// blood falling up: drops lift off the ground inside the ring and rise into the air
				for (int i = 0; i < 8; i++) {
					double a = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * radius;
					Vec3 at = c.add(Math.cos(a) * d, 0.1, Math.sin(a) * d);
					FxParticle q = crimson("drop", at, new Vec3(0, r(0.02, 0.06), 0), (float) r(0, 0.6));
					if (q != null) q.size(0.13f, 0.04f).fade(1f, 0f).life((int) r(25, 40)).gravity(-0.25f).drag(0.98f);
				}
				// a wall of red light rising off the ring
				if (k % 2 == 0) {
					for (int i = 0; i < 10; i++) {
						double a = r(0, Math.PI * 2);
						Vec3 at = c.add(Math.cos(a) * radius, r(0, 0.5), Math.sin(a) * radius);
						FxParticle q = crimson("glow", at, new Vec3(0, r(0.05, 0.1), 0), 0.5f);
						if (q != null) q.size(0.4f, 0f).fade(0.45f, 0f).life((int) r(18, 28));
					}
				}
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null) {
					double dx = mc.player.getX() - c.x, dz = mc.player.getZ() - c.z;
					if (dx * dx + dz * dz < radius * radius) ScreenFx.holdVignette(0.3f);
				}
			} else {
				// it bursts upwards and is gone
				for (int i = 0; i < 40; i++) {
					double a = Math.PI * 2 * i / 40;
					Vec3 at = c.add(Math.cos(a) * radius, 0.3, Math.sin(a) * radius);
					FxParticle q = crimson("glow", at, new Vec3(0, r(0.2, 0.45), 0), (float) r(0.2, 1));
					if (q != null) q.size(0.35f, 0f).fade(0.9f, 0f).life((int) r(10, 18)).drag(0.92f);
				}
				return false;
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 28: cursed by Bloodflow Reversal

	static final class Curse implements Effects.Effect {
		final int id, ticks;
		int age;

		Curse(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			Vec3 feet = e.position();
			double h = e.getBbHeight();
			if (age == 0) {
				bloodSplash(level, chest(e), 20, 0.35);
				FxParticle f = crimson("glow", chest(e), Vec3.ZERO, 1f);
				if (f != null) f.size(2f, 0.2f).fade(0.9f, 0f).life(6);
				if (isLocal(e)) {
					ScreenFx.flash(0.7f, 0x500008);
					ScreenFx.addShake(1.5f);
				}
			}
			// their blood being pulled up out of them in a dark helix
			for (int s = 0; s < 2; s++) {
				double a = age * 0.5 + s * Math.PI;
				double y = (age * 0.1 + s * h * 0.5) % (h + 0.4);
				FxParticle q = crimson("glow", feet.add(Math.cos(a) * 0.55, y, Math.sin(a) * 0.55), new Vec3(0, 0.03, 0), 0.25f);
				if (q != null) q.size(0.2f, 0f).fade(0.9f, 0f).life(10);
			}
			if (age % 3 == 0) {
				FxParticle d = crimson("drop", feet.add(r(-0.3, 0.3), r(0, h), r(-0.3, 0.3)), new Vec3(0, 0.05, 0), 0.2f);
				if (d != null) d.size(0.12f, 0.04f).fade(1f, 0f).life(25).gravity(-0.2f);
			}
			if (isLocal(e)) ScreenFx.holdVignette(0.35f * (1 - (float) age / ticks), 0x500008);
			age++;
			return true;
		}
	}
}
