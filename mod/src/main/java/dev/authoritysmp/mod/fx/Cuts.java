package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import static dev.authoritysmp.mod.fx.Blood.chest;
import static dev.authoritysmp.mod.fx.Blood.crimson;
import static dev.authoritysmp.mod.fx.Blood.isLocal;
import static dev.authoritysmp.mod.fx.Effects.*;

/**
 * Wrath skills: Lacerate (a dash wrapped in whirling blades of blood, glowing cuts on whoever it passes, bleeding
 * wounds), Vendetta (a crimson sigil winding up under the caster, then a sealing field that chains the weapons of
 * anyone inside) and Lifeblood (the heart lit up: a pulsing crimson aura for as long as it lasts).
 */
final class Cuts {
	private Cuts() {}

	static final Map<Integer, Lifeblood> LIFEBLOOD = new HashMap<>();

	static void clear() { LIFEBLOOD.clear(); }

	static Vec3 flat(Vec3 v) {
		Vec3 f = new Vec3(v.x, 0, v.z);
		return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
	}

	static Vec3 rndDir() { return new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize(); }

	// ------------------------------------------------------------------ 31: Lacerate dash

	static final class Lacerate implements Effects.Effect {
		final int id, ticks;
		final boolean extra;
		int age;
		Vec3 last;

		Lacerate(int id, int ticks, boolean extra) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
			this.extra = extra;
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age > ticks) return false;
			Vec3 pos = e.position();
			Vec3 c = pos.add(0, e.getBbHeight() * 0.55, 0);
			Vec3 fwd = flat(e.getLookAngle());
			if (age == 0) launch(level, e, pos, fwd);

			// the blood ribbon left behind: two strands at the hips, a hot thin core inside each
			if (last != null) {
				Vec3 s = side(fwd);
				for (int k = -1; k <= 1; k += 2) {
					Vec3 a = last.add(0, e.getBbHeight() * 0.5, 0).add(s.scale(0.3 * k)), b = c.add(s.scale(0.3 * k));
					int n = Math.max(2, (int) (a.distanceTo(b) / 0.18));
					for (int i = 0; i < n; i++) {
						Vec3 at = a.lerp(b, (double) i / n).add(0, Math.sin((age * 4 + i) * 0.7) * 0.08 * k, 0);
						FxParticle g = crimson("glow", at, Vec3.ZERO, 0.35f);
						if (g != null) g.size(extra ? 0.42f : 0.32f, 0.02f).fade(0.7f, 0f).life(10);
						if (i % 2 == 0) {
							FxParticle h = p("core", at);
							if (h != null) h.color(1f, 0.45f, 0.4f).size(0.07f, 0f).fade(0.9f, 0f).life(6);
						}
					}
				}
				if (rnd().nextFloat() < 0.7f) {
					FxParticle d = p("drop", c, new Vec3(r(-0.05, 0.05), r(0, 0.05), r(-0.05, 0.05)));
					if (d != null) d.color((float) r(0.45, 0.75), 0f, 0.02f).size(0.12f, 0.06f).life(30).gravity(0.85f).physics(true).unlit();
				}
			}
			last = pos;

			// a blade of blood whirls round them on every swing (the plugin hits every 3 ticks)
			if (age % 3 == 0) {
				int n = age / 3;
				float sign = n % 2 == 0 ? 1 : -1;
				ACTIVE_ADD(new Slash(id, sign, (float) (sign * r(18, 32)), extra ? 2.2 : 1.75, extra));
				if (extra) ACTIVE_ADD(new Slash(id, -sign, (float) (-sign * r(35, 50)), 1.6, true));
			}

			if (isLocal(e)) {
				ScreenFx.holdVignette(extra ? 0.4f : 0.28f);
				if (age < 4) ScreenFx.addShake(extra ? 0.6f : 0.35f);
			}
			age++;
			if (age > ticks) finish(level, e);
			return true;
		}

		void launch(ClientLevel level, Entity e, Vec3 pos, Vec3 fwd) {
			// a crimson flash at the feet and a fan of blood thrown backwards
			FxParticle f = p("core", pos.add(0, 0.9, 0));
			if (f != null) f.color(1f, 0.6f, 0.55f).size(1.3f, 0.1f).fade(0.9f, 0f).life(4);
			FxParticle g = crimson("glow", pos.add(0, 0.9, 0), Vec3.ZERO, 0.7f);
			if (g != null) g.size(3f, 0.4f).fade(0.7f, 0f).life(8);
			ring(pos.add(0, 0.12, 0), 0.4, 32, 0.4f, 1f, 0.05f, 0.08f, 8, 0.45);
			for (int i = 0; i < 26; i++) {
				Vec3 v = fwd.scale(-r(0.2, 0.55)).add(side(fwd).scale(r(-0.35, 0.35))).add(0, r(0.05, 0.35), 0);
				FxParticle d = p("drop", pos.add(0, r(0.3, 1.3), 0), v);
				if (d != null) d.color((float) r(0.45, 0.85), 0f, 0.02f).size((float) r(0.09, 0.16), 0.05f).life((int) r(25, 45)).gravity(0.9f).drag(0.95f).physics(true).unlit();
			}
			debris(level, pos.add(0, 0.3, 0), 8);
			shakeNear(pos, extra ? 0.7f : 0.45f, 10);
			Shade.shock(ground(level, pos), extra ? 3.5 : 2.6, 10, Shade.BLOOD, 70);
			Shade.flash(pos.add(0, 0.9, 0), extra ? 3.5 : 2.5, Shade.BLOOD, 6);
			WStyle.bloom(pos.add(0, 0.9, 0), extra ? 0.8 : 0.55);
			if (isLocal(e)) ScreenFx.flash(extra ? 0.45f : 0.3f);
		}

		void finish(ClientLevel level, Entity e) {
			Vec3 c = chest(e);
			for (int i = 0; i < 10; i++) {
				FxParticle sm = crimson("smoke", c.add(r(-0.5, 0.5), r(-0.6, 0.4), r(-0.5, 0.5)), new Vec3(0, r(0.01, 0.04), 0), 0.05f);
				if (sm != null) sm.size(0.4f, 1.1f).fade(0.45f, 0f).life((int) r(20, 35)).unlit();
			}
		}
	}

	/** effects started from inside another effect's tick go to the next-tick list */
	static void ACTIVE_ADD(Effects.Effect e) { Effects.later(e); }

	/** one blade of blood swept round the entity over 3 ticks */
	static final class Slash implements Effects.Effect, Shade.Shaded {
		final int id;
		final float sign, tilt;
		final double radius;
		final boolean extra;
		int age;
		static final int N = 27;

		Slash(int id, float sign, float tilt, double radius, boolean extra) {
			this.id = id;
			this.sign = sign;
			this.tilt = tilt;
			this.radius = radius;
			this.extra = extra;
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= 9) return false;
			if (age >= 3) { age++; return true; } // the shader blade burns out
			Vec3 c = e.position().add(0, e.getBbHeight() * 0.55, 0);
			Vec3 f = flat(e.getLookAngle()), s = side(f);
			double t = Math.tan(Math.toRadians(tilt));
			int from = age * N / 3, to = (age + 1) * N / 3;
			for (int j = from; j < to; j++) {
				double u = (double) j / (N - 1);
				double a = Math.toRadians(-95 + 190 * u) * sign;
				Vec3 dir = f.scale(Math.cos(a)).add(s.scale(Math.sin(a)));
				Vec3 tan = f.scale(-Math.sin(a)).add(s.scale(Math.cos(a))).scale(sign);
				// thickest in the middle of the swing, thin at both tips
				float w = (float) Math.sin(Math.PI * u);
				Vec3 at = c.add(dir.scale(radius)).add(0, Math.sin(a) * t * radius * 0.6, 0);
				FxParticle edge = p("spark", at, tan.scale(0.08));
				if (edge != null) edge.color(1f, 0.88f, 0.82f).size(0.08f + 0.16f * w, 0f).life(4);
				FxParticle g = crimson("glow", at, tan.scale(0.05), 0.8f);
				if (g != null) g.size(0.25f + 0.45f * w, 0.05f).fade(0.85f, 0f).life(5);
				Vec3 in = c.add(dir.scale(radius * 0.82)).add(0, Math.sin(a) * t * radius * 0.5, 0);
				FxParticle dark = extra ? p("glow", in) : crimson("glow", in, Vec3.ZERO, 0.1f);
				if (dark != null) {
					if (extra) dark.color(0.12f, 0f, 0.02f);
					dark.size(0.2f + 0.35f * w, 0.02f).fade(extra ? 0.75f : 0.5f, 0f).life(6).unlit();
				}
				if (rnd().nextFloat() < 0.25f) {
					FxParticle d = p("drop", at, tan.scale(0.2).add(dir.scale(0.12)).add(0, 0.1, 0));
					if (d != null) d.color((float) r(0.5, 0.85), 0f, 0.02f).size(0.1f, 0.05f).life(30).gravity(0.9f).physics(true).unlit();
				}
			}
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null) return;
			double t = age + pt;
			Vec3 c = Shade.pos(e, pt).add(0, e.getBbHeight() * 0.55, 0);
			Vec3 f = flat(e.getViewVector(pt)), s = side(f);
			// the blade's plane: forward and sideways, tipped by the tilt
			Vec3 ey = s.scale(sign).add(0, Math.tan(Math.toRadians(tilt)) * 0.6, 0).normalize();
			double sweep = Math.min(1, t / 3);
			double a0 = Math.toRadians(-95), a1 = Math.toRadians(-95 + 190 * sweep);
			int burn = (int) (Math.max(0, (t - 3) / 6) * 1000);
			int col = Shade.argb(extra ? 0xFF2A20 : Shade.BLOOD, 1);
			b.arc(Shade.Kind.SLASH, c, f, ey, radius * 0.62, radius * 1.08, a0, a1, 18, Math.min(999, burn), col);
			if (extra) b.arc(Shade.Kind.SLASH, c, f, ey, radius * 0.5, radius * 0.72, a0, a1, 14, Math.min(999, burn + 150), Shade.argb(0x700008, 0.9));
		}
	}

	// ------------------------------------------------------------------ 32: a Lacerate cut on someone

	static final class Cut implements Effects.Effect {
		final int id, by;
		final boolean extra;

		Cut(int id, int by, boolean extra) {
			this.id = id;
			this.by = by;
			this.extra = extra;
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null) return false;
			Entity a = level.getEntity(by);
			Vec3 c = chest(e);
			Vec3 d = a == null ? flat(e.getLookAngle()).scale(-1) : flat(c.subtract(a.position()));
			Vec3 s = side(d);
			double ang = Math.toRadians(r(30, 60) * (rnd().nextBoolean() ? 1 : -1));
			line(c, d, s.scale(Math.cos(ang)).add(0, Math.sin(ang), 0));
			if (extra) line(c, d, s.scale(Math.cos(-ang)).add(0, Math.sin(-ang), 0));
			// blood sprays out of the wound the way the blade went
			for (int i = 0; i < (extra ? 22 : 14); i++) {
				Vec3 v = d.scale(r(0.1, 0.35)).add(rndDir().scale(0.12)).add(0, r(0.05, 0.25), 0);
				FxParticle q = p("drop", c, v);
				if (q != null) q.color((float) r(0.5, 0.9), 0f, 0.02f).size((float) r(0.08, 0.15), 0.05f).life((int) r(25, 45)).gravity(0.9f).drag(0.95f).physics(true).unlit();
			}
			FxParticle f = crimson("glow", c, Vec3.ZERO, 1f);
			if (f != null) f.size(1.4f, 0.1f).fade(0.75f, 0f).life(4);
			if (isLocal(e)) {
				ScreenFx.flash(0.3f);
				ScreenFx.addShake(0.6f);
			}
			return false;
		}

		/** a glowing slit across the body: white-hot in the middle, red at the ends, dragged through by the blade */
		void line(Vec3 c, Vec3 d, Vec3 dir) {
			Vec3 m = c.add(d.scale(-0.25));
			Shade.beam(Shade.Kind.BEAM, m.add(dir.scale(-0.8)), m.add(dir.scale(0.8)), 9, Shade.BLOOD).size(0.35, 0.05).alpha(1, 0).param(16).start();
			for (int i = -8; i <= 8; i++) {
				double u = i / 8.0;
				float w = (float) (1 - Math.abs(u));
				Vec3 at = c.add(dir.scale(u * 0.75)).add(d.scale(-0.25));
				FxParticle sp = p("spark", at, d.scale(0.06));
				if (sp != null) sp.color(1f, 0.6f + 0.35f * w, 0.55f + 0.3f * w).size(0.06f + 0.14f * w, 0f).life(5 + (int) (3 * w));
				FxParticle g = crimson("glow", at, d.scale(0.03), 0.9f);
				if (g != null) g.size(0.18f + 0.3f * w, 0f).fade(0.8f, 0f).life(7);
			}
		}
	}

	// ------------------------------------------------------------------ 33: one bleed tick

	static final class Bleed implements Effects.Effect {
		final int id;

		Bleed(int id) { this.id = id; }

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null) return false;
			// a spurt from a random wound on the body
			Vec3 wound = e.position().add(r(-0.25, 0.25), e.getBbHeight() * r(0.35, 0.85), r(-0.25, 0.25));
			Vec3 out = flat(wound.subtract(e.position()));
			for (int i = 0; i < 8; i++) {
				FxParticle q = p("drop", wound, out.scale(r(0.06, 0.18)).add(rndDir().scale(0.05)).add(0, r(0.02, 0.15), 0));
				if (q != null) q.color((float) r(0.45, 0.8), 0f, 0.02f).size((float) r(0.07, 0.12), 0.04f).life((int) r(20, 35)).gravity(0.9f).physics(true).unlit();
			}
			FxParticle g = crimson("glow", wound, Vec3.ZERO, 0.6f);
			if (g != null) g.size(0.55f, 0f).fade(0.7f, 0f).life(6);
			if (rnd().nextFloat() < 0.35f) Shade.pool(ground(level, e.position()), 0.55, 90);
			FxParticle sm = crimson("smoke", wound, new Vec3(0, 0.015, 0), 0f);
			if (sm != null) sm.size(0.2f, 0.6f).fade(0.35f, 0f).life(18).unlit();
			if (isLocal(e)) ScreenFx.flash(0.18f);
			return false;
		}
	}

	// ------------------------------------------------------------------ 34: Vendetta wind-up

	static final class Vendetta implements Effects.Effect, Shade.Shaded {
		final int id, ticks;
		int age, nextBeat;

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null) return;
			double t = age + pt;
			double f = Math.min(1, t / 22.0);
			double r1 = 2.4 - 1.3 * f;
			Vec3 feet = Shade.pos(e, pt).add(0, 0.06, 0);
			b.flat(Shade.Kind.SIGIL, feet, r1 * 1.08, t * 0.03, 0, Shade.argb(Shade.BLOOD, 0.45 + 0.55 * f));
			b.flat(Shade.Kind.SIGIL, feet, r1 * 0.7, -t * 0.05, 1, Shade.argb(Shade.DARK_BLOOD, 0.4 + 0.5 * f));
			Vec3 c = Shade.chest(e, pt);
			if (!Shade.selfView(e)) b.billboard(Shade.Kind.GLOW, c, 1 + 2.4 * f, 0, 0, Shade.argb(Shade.BLOOD, 0.5 + 0.4 * f));
			if (!Shade.selfView(e)) b.billboard(Shade.Kind.ORB, c, 0.25 + 0.55 * f, t * 0.05, id % 500, Shade.argb(Shade.BLOOD, 0.7 + 0.3 * f));
			if (age >= 22) b.cylinder(Shade.Kind.AURA, Shade.pos(e, pt), r1, 1.2, 24, 9, Shade.argb(Shade.BLOOD, 0.45));
		}

		Vendetta(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			float f = Math.min(1f, age / 22f);
			Vec3 feet = e.position().add(0, 0.08, 0), c = chest(e);

			// the sigil under them: two rings turning against each other, tightening as it charges
			double r1 = 2.4 - 1.3 * f, r2 = r1 * 0.72;
			int n = 30;
			for (int i = 0; i < n; i += (age % 2 == 0 ? 1 : 2)) {
				double a = Math.PI * 2 * i / n + age * 0.12;
				FxParticle q = crimson("glow", feet.add(Math.cos(a) * r1, 0, Math.sin(a) * r1), Vec3.ZERO, 0.6f + 0.4f * f);
				if (q != null) q.size(0.22f + 0.1f * f, 0.15f).fade(0.85f, 0f).life(2);
			}
			for (int i = 0; i < 20; i++) {
				double a = Math.PI * 2 * i / 20 - age * 0.18;
				FxParticle q = p("glow", feet.add(Math.cos(a) * r2, 0, Math.sin(a) * r2));
				if (q != null) q.color(0.2f, 0f, 0.03f).size(0.25f, 0.2f).fade(0.8f, 0f).life(2).unlit();
			}
			// six marks between the rings, each one a little blade pointing in
			for (int k = 0; k < 6; k++) {
				double a = Math.PI * 2 * k / 6 + age * 0.12;
				Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
				for (int j = 0; j < 4; j++) {
					double rr = r2 + (r1 - r2) * j / 3.0;
					FxParticle q = p("spark", feet.add(dir.scale(rr)));
					if (q != null) q.color(1f, 0.25f + 0.15f * j, 0.2f).size(0.07f + 0.03f * (3 - j), 0f).life(2);
				}
			}
			// blood drawn up out of the ground, spiralling into the chest
			int streams = 2 + (int) (4 * f);
			for (int i = 0; i < streams; i++) {
				double a = r(0, Math.PI * 2), rad = r1 * r(0.9, 1.1);
				Vec3 from = feet.add(Math.cos(a) * rad, 0, Math.sin(a) * rad);
				int life = (int) r(8, 13);
				Vec3 to = c.subtract(from);
				FxParticle d = p("drop", from, to.scale(1.0 / life).add(side(to).scale(r(0.05, 0.12))));
				if (d != null) d.color((float) r(0.55, 0.9), 0f, 0.03f).size(0.14f, 0.05f).fade(0.95f, 0.5f).life(life);
			}
			// the heart of it, swelling in the chest
			float s = 0.2f + 0.5f * f;
			FxParticle h = p("core", c);
			if (h != null) h.color(1f, 0.75f, 0.7f).size(s * 0.6f, s * 0.4f).life(2);
			FxParticle g = crimson("glow", c, Vec3.ZERO, 0.7f);
			if (g != null) g.size(s * 2.6f, s * 2f).fade(0.6f, 0f).life(3);
			if (rnd().nextFloat() < 0.35f) {
				FxParticle sm = crimson("smoke", feet.add(r(-r1, r1), 0, r(-r1, r1)), new Vec3(0, r(0.02, 0.05), 0), 0f);
				if (sm != null) sm.size(0.35f, 0.9f).fade(0.4f, 0f).life((int) r(18, 28)).unlit();
			}
			// locked in: the sigil flares on every pulse
			if (age >= 22 && age % 3 == 0) ring(feet, r1, 36, 0.35f, 1f, 0.1f, 0.1f, 4, 0.08);

			if (age >= nextBeat) {
				sound(level, c, SoundEvents.WARDEN_HEARTBEAT, 0.35f + 0.4f * f, 0.85f + 0.5f * f);
				nextBeat = age + Math.max(4, 12 - (int) (8 * f));
			}
			if (isLocal(e)) {
				ScreenFx.holdVignette(0.15f + 0.4f * f);
				if (age >= 22) ScreenFx.addShake(0.2f);
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 35: the Vendetta field

	static final class Field implements Effects.Effect, Shade.Shaded {
		final Vec3 c;
		final double radius;
		final int grow, ticks;
		int age;

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			double t = age + pt;
			double rad = age < grow ? radius * (0.2 + 0.8 * Math.sin(Math.PI / 2 * Math.min(1, t / grow))) : radius;
			float fade = (float) Math.max(0, Math.min(1, (ticks - t) / 10));
			b.flat(Shade.Kind.SIGIL, c, rad * 1.05, t * 0.02, 1, Shade.argb(Shade.BLOOD, 0.9 * fade));
			b.flat(Shade.Kind.SIGIL, c, rad * 0.55, -t * 0.03, 0, Shade.argb(Shade.DARK_BLOOD, 0.7 * fade));
			b.cylinder(Shade.Kind.AURA, c, rad, 1.9, 36, 21, Shade.argb(Shade.BLOOD, 0.55 * fade));
		}

		Field(Vec3 c, double radius, int grow, int ticks) {
			this.c = c.add(0, 0.08, 0);
			this.radius = Math.max(0.5, radius);
			this.grow = Math.max(1, grow);
			this.ticks = Math.max(this.grow + 1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age >= ticks) return false;
			if (age == 0) open(level);
			double rad = age < grow ? radius * (0.2 + 0.8 * Math.sin(Math.PI / 2 * age / grow)) : radius;
			// fades out over its last 10 ticks, the rim drawing in as it goes
			float fade = Math.min(1f, (ticks - age) / 10f);
			if (fade < 1f) rad *= 0.75 + 0.25 * fade;

			if (age < grow) {
				// the release still rolling outwards
				ring(c, rad, 40 + (int) (rad * 8), 0.5f, 1f, 0.08f, 0.08f, 3, 0.04);
			}
			// the rim, turning
			int n = 56;
			for (int i = 0; i < n; i += (age % 2 == 0 ? 1 : 2)) {
				double a = Math.PI * 2 * i / n + age * 0.05;
				Vec3 at = c.add(Math.cos(a) * rad, 0, Math.sin(a) * rad);
				FxParticle q = crimson("glow", at, Vec3.ZERO, 0.75f);
				if (q != null) q.size(0.3f * fade, 0.2f * fade).fade(0.85f * fade, 0f).life(2);
				if (i % 4 == 0) {
					FxParticle h = p("spark", at);
					if (h != null) h.color(1f, 0.55f, 0.5f).size(0.09f * fade, 0f).life(2);
				}
			}
			// an inner ring of dark blood turning the other way, with chains between them
			double inner = rad * 0.62;
			for (int i = 0; i < 28; i++) {
				double a = Math.PI * 2 * i / 28 - age * 0.08;
				FxParticle q = p("glow", c.add(Math.cos(a) * inner, 0, Math.sin(a) * inner));
				if (q != null) q.color(0.18f, 0f, 0.03f).size(0.28f * fade, 0.2f * fade).fade(0.8f * fade, 0f).life(2).unlit();
			}
			for (int k = 0; k < 8; k++) {
				double a = Math.PI * 2 * k / 8 + age * 0.05;
				Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
				for (int j = 0; j < 5; j++) {
					double rr = inner + (rad - inner) * (j + 0.5) / 5.0;
					boolean link = j % 2 == 0;
					FxParticle q = link ? crimson("glow", c.add(dir.scale(rr)), Vec3.ZERO, 0.5f) : p("glow", c.add(dir.scale(rr)));
					if (q != null) {
						if (!link) q.color(0.12f, 0f, 0.02f).unlit();
						q.size(0.16f * fade, 0.1f * fade).fade(0.8f * fade, 0f).life(2);
					}
				}
			}
			// blood falling upwards along the rim, and motes rising inside
			if (age % 2 == 0) {
				for (int i = 0; i < 5; i++) {
					double a = r(0, Math.PI * 2);
					FxParticle q = crimson("glow", c.add(Math.cos(a) * rad, 0, Math.sin(a) * rad), new Vec3(0, r(0.06, 0.12), 0), 0.5f);
					if (q != null) q.size(0.22f * fade, 0f).fade(0.7f * fade, 0f).life((int) r(10, 18)).drag(0.95f);
				}
				for (int i = 0; i < 3; i++) {
					double a = r(0, Math.PI * 2), rr = Math.sqrt(rnd().nextDouble()) * rad;
					FxParticle q = p("drop", c.add(Math.cos(a) * rr, 0.05, Math.sin(a) * rr), new Vec3(0, r(0.03, 0.07), 0));
					if (q != null) q.color((float) r(0.5, 0.85), 0f, 0.03f).size(0.1f * fade, 0.03f).fade(0.9f, 0f).life((int) r(20, 32)).gravity(-0.02f);
				}
			}
			if (age % 10 == 0 && age >= grow) ring(c, rad, 44, 0.3f, 1f, 0.12f, 0.12f, 6, -0.12);

			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && mc.player.position().distanceTo(c) < rad + 0.5) ScreenFx.holdVignette(0.3f * fade);
			age++;
			return true;
		}

		void open(ClientLevel level) {
			Vec3 at = c.add(0, 1, 0);
			FxParticle f = p("core", at);
			if (f != null) f.color(1f, 0.9f, 0.88f).size(2.2f, 0.2f).life(5);
			FxParticle g = crimson("glow", at, Vec3.ZERO, 0.8f);
			if (g != null) g.size(6f, 1.5f).fade(0.85f, 0f).life(10);
			FxParticle rp = p("ring", c.add(0, 0.1, 0));
			if (rp != null) rp.color(1f, 0.15f, 0.15f).size(0.6f, 7f).fade(0.9f, 0f).life(10);
			// a column of blood thrown straight up from the centre
			for (int i = 0; i < 40; i++) {
				FxParticle q = crimson("glow", c.add(r(-0.3, 0.3), 0, r(-0.3, 0.3)), new Vec3(r(-0.05, 0.05), r(0.25, 0.6), r(-0.05, 0.05)), (float) r(0.3, 1));
				if (q != null) q.size(0.35f, 0f).fade(0.8f, 0f).life((int) r(8, 16)).drag(0.88f);
			}
			bloodSplash(level, at, 35, 0.55);
			debris(level, c.add(0, 0.2, 0), 14);
			for (int i = 0; i < 14; i++) {
				FxParticle sm = crimson("smoke", c.add(r(-1.5, 1.5), r(0, 0.6), r(-1.5, 1.5)), new Vec3(r(-0.03, 0.03), r(0.01, 0.05), r(-0.03, 0.03)), 0f);
				if (sm != null) sm.size(0.7f, 1.9f).fade(0.5f, 0f).life((int) r(30, 50)).unlit();
			}
			shakeNear(c, 1.4f, 14);
			Shade.flash(at, 6, Shade.BLOOD, 10);
			Shade.shock(c, radius * 2.2, 14, Shade.BLOOD, 60);
			Shade.pool(c, 1.4, 160);
			WStyle.slam(c, radius * 1.4);
			WStyle.bloom(at, 1);
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && mc.player.position().distanceTo(c) < radius + 3) ScreenFx.flash(0.55f);
		}
	}

	// ------------------------------------------------------------------ 36: a weapon sealed by Vendetta

	static final class Sealed implements Effects.Effect, Shade.Shaded {
		final int id, ticks;
		int age;

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || isLocal(e)) return;
			double t = age + pt;
			float fade = (float) Math.min(1, (ticks - t) / 15);
			b.billboard(Shade.Kind.SIGIL, Shade.pos(e, pt).add(0, e.getBbHeight() + 0.45, 0), 1.0, 0, 2, Shade.argb(Shade.BLOOD, 0.95 * fade));
			b.billboard(Shade.Kind.GLOW, Shade.pos(e, pt).add(0, e.getBbHeight() + 0.45, 0), 1.6, 0, 0, Shade.argb(Shade.BLOOD, 0.4 * fade));
		}

		Sealed(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			float fade = Math.min(1f, (ticks - age) / 15f);
			Vec3 head = e.position().add(0, e.getBbHeight() + 0.45, 0);
			if (age == 0) {
				bloodSplash(level, chest(e), 14, 0.3);
				FxParticle f = crimson("glow", chest(e), Vec3.ZERO, 1f);
				if (f != null) f.size(1.8f, 0.1f).fade(0.8f, 0f).life(5);
				if (isLocal(e)) {
					ScreenFx.flash(0.55f);
					ScreenFx.addShake(1.1f);
				}
			}
			// a turning seal over their head with a cross through it
			for (int i = 0; i < 18; i++) {
				double a = Math.PI * 2 * i / 18 + age * 0.15;
				FxParticle q = crimson("glow", head.add(Math.cos(a) * 0.38, 0, Math.sin(a) * 0.38), Vec3.ZERO, 0.7f);
				if (q != null) q.size(0.12f * fade, 0.08f * fade).fade(0.85f * fade, 0f).life(2);
			}
			double a0 = age * 0.15;
			for (int k = 0; k < 2; k++) {
				double a = a0 + Math.PI / 4 + k * Math.PI / 2;
				for (int j = -3; j <= 3; j++) {
					FxParticle q = p("spark", head.add(Math.cos(a) * 0.1 * j, 0, Math.sin(a) * 0.1 * j));
					if (q != null) q.color(1f, 0.35f, 0.3f).size(0.07f * fade, 0f).life(2);
				}
			}
			// chains of blood coiling round their weapon arm (not drawn in your own face)
			if (!isLocal(e)) {
				Vec3 f = flat(e.getLookAngle());
				Vec3 hand = e.position().add(0, e.getBbHeight() * 0.45, 0).add(side(f).scale(-0.38)).add(f.scale(0.15));
				for (int i = 0; i < 10; i++) {
					double a = Math.PI * 2 * i / 10 + age * 0.3;
					Vec3 at = hand.add(f.scale(Math.cos(a) * 0.22)).add(0, Math.sin(a) * 0.22 + (i - 5) * 0.025, 0);
					FxParticle q = i % 2 == 0 ? crimson("glow", at, Vec3.ZERO, 0.6f) : p("glow", at);
					if (q != null) {
						if (i % 2 != 0) q.color(0.12f, 0f, 0.02f).unlit();
						q.size(0.1f * fade, 0.06f * fade).fade(0.85f * fade, 0f).life(2);
					}
				}
			} else {
				ScreenFx.holdVignette(0.25f * fade);
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 37: Lifeblood

	static Effects.Effect lifeblood(int id, boolean on) {
		Lifeblood l = LIFEBLOOD.get(id);
		if (!on) {
			if (l != null) l.ending = true;
			return null;
		}
		if (l != null && !l.done) {
			l.idle = 0;
			return null;
		}
		l = new Lifeblood(id);
		LIFEBLOOD.put(id, l);
		return l;
	}

	static final class Lifeblood implements Effects.Effect, Shade.Shaded {
		final int id;
		int age, idle;

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || done) return;
			double t = age + pt;
			int beat = (int) t % 20;
			double pulse = beat < 3 ? 1 : beat < 6 ? 0.55 : Math.max(0, 0.35 - (beat - 6) * 0.03);
			// the heart, and a red haze round the body that swells with each beat
			if (!isLocal(e)) b.billboard(Shade.Kind.GLOW, Shade.chest(e, pt), 0.6 + 1.3 * pulse, 0, 0, Shade.argb(Shade.BLOOD, 0.5 + 0.4 * pulse));
			if (!Shade.selfView(e)) b.cylinder(Shade.Kind.AURA, Shade.pos(e, pt), 0.55 + 0.08 * pulse, e.getBbHeight() * 1.05, 14, id % 400, Shade.argb(Shade.BLOOD, 0.16 + 0.2 * pulse));
		}
		boolean ending, done;

		Lifeblood(int id) { this.id = id; }

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			// the plugin refreshes this every second; if that stops (or it's turned off) the heart gives out
			if (e == null || ending || !e.isAlive() || ++idle > 50) {
				if (e != null) end(level, e);
				done = true;
				LIFEBLOOD.remove(id, this);
				return false;
			}
			Vec3 c = chest(e), feet = e.position().add(0, 0.1, 0);
			if (age == 0) start(level, e, c);
			// a blood helix climbing round them as it takes hold
			if (age < 14) {
				for (int k = 0; k < 2; k++) {
					double a = age * 0.75 + k * Math.PI;
					Vec3 at = feet.add(Math.cos(a) * 0.65, e.getBbHeight() * age / 14.0, Math.sin(a) * 0.65);
					FxParticle q = crimson("glow", at, Vec3.ZERO, 0.85f);
					if (q != null) q.size(0.35f, 0.05f).fade(0.85f, 0f).life(10);
					FxParticle h = p("spark", at);
					if (h != null) h.color(1f, 0.5f, 0.45f).size(0.1f, 0f).life(6);
				}
			}

			// the heartbeat: the chest lights up and a pulse runs out over the ground
			int beat = age % 20;
			float pulse = beat < 3 ? 1f : beat < 6 ? 0.55f : Math.max(0f, 0.35f - (beat - 6) * 0.03f);
			FxParticle hc = p("core", c);
			if (hc != null) hc.color(1f, 0.55f, 0.5f).size(0.1f + 0.12f * pulse, 0.08f).fade(0.8f, 0f).life(2);
			FxParticle hg = crimson("glow", c, Vec3.ZERO, 0.6f);
			if (hg != null) hg.size(0.45f + 0.9f * pulse, 0.3f).fade(0.35f + 0.4f * pulse, 0f).life(2);
			if (beat == 0 || beat == 5) {
				ring(feet, 0.35, 26, beat == 0 ? 0.3f : 0.22f, 1f, 0.05f, 0.08f, 9, 0.16);
				if (isLocal(e)) ScreenFx.flash(beat == 0 ? 0.16f : 0.1f);
			}
			// veins of blood orbiting the body
			for (int k = 0; k < 3; k++) {
				double a = age * 0.16 + k * Math.PI * 2 / 3;
				double y = e.getBbHeight() * (0.45 + 0.3 * Math.sin(age * 0.07 + k * 2));
				Vec3 at = e.position().add(Math.cos(a) * 0.55, y, Math.sin(a) * 0.55);
				FxParticle q = crimson("glow", at, Vec3.ZERO, 0.45f);
				if (q != null) q.size(0.16f, 0f).fade(0.7f, 0f).life(8);
			}
			// and dripping off the hands
			if (rnd().nextFloat() < 0.18f) {
				Vec3 f = flat(e.getLookAngle());
				Vec3 hand = e.position().add(0, e.getBbHeight() * 0.42, 0).add(side(f).scale(rnd().nextBoolean() ? 0.38 : -0.38));
				FxParticle d = p("drop", hand, new Vec3(0, -0.02, 0));
				if (d != null) d.color((float) r(0.45, 0.75), 0f, 0.02f).size(0.09f, 0.05f).life(30).gravity(0.8f).physics(true).unlit();
			}
			if (isLocal(e)) ScreenFx.holdVignette(0.1f + 0.12f * pulse);
			age++;
			return true;
		}

		void start(ClientLevel level, Entity e, Vec3 c) {
			FxParticle f = p("core", c);
			if (f != null) f.color(1f, 0.9f, 0.88f).size(1.4f, 0.1f).life(5);
			FxParticle g = crimson("glow", c, Vec3.ZERO, 0.8f);
			if (g != null) g.size(3.6f, 0.6f).fade(0.85f, 0f).life(10);
			FxParticle rp = p("ring", c);
			if (rp != null) rp.color(1f, 0.15f, 0.15f).size(0.4f, 3.5f).fade(0.85f, 0f).life(8);
			for (int i = 0; i < 40; i++) {
				FxParticle q = crimson("glow", c, rndDir().scale(r(0.15, 0.4)), (float) r(0.3, 1));
				if (q != null) q.size(0.3f, 0f).fade(0.8f, 0f).life((int) r(8, 14)).drag(0.84f);
			}
			bloodSplash(level, c, 24, 0.4);
			ring(e.position().add(0, 0.1, 0), 0.4, 36, 0.4f, 1f, 0.05f, 0.08f, 9, 0.4);
			Shade.flash(c, 3.5, Shade.BLOOD, 8);
			Shade.shock(ground(level, e.position()), 2.6, 12, Shade.BLOOD, 70);
			WStyle.bloom(c, 0.7);
			shakeNear(c, 0.6f, 8);
			if (isLocal(e)) ScreenFx.flash(0.45f);
		}

		/** the heart gives out: the glow is sucked in and goes dark */
		void end(ClientLevel level, Entity e) {
			Vec3 c = chest(e);
			for (int i = 0; i < 26; i++) {
				Vec3 o = rndDir().scale(r(0.8, 1.4));
				FxParticle q = crimson("glow", c.add(o), o.scale(-0.12), 0.5f);
				if (q != null) q.size(0.28f, 0f).fade(0.8f, 0f).life(8);
			}
			for (int i = 0; i < 10; i++) {
				FxParticle sm = p("smoke", c.add(r(-0.4, 0.4), r(-0.5, 0.4), r(-0.4, 0.4)), new Vec3(0, r(0.01, 0.04), 0));
				if (sm != null) sm.color(0.15f, 0.02f, 0.03f).size(0.4f, 1.2f).fade(0.55f, 0f).life((int) r(25, 40)).unlit();
			}
			bloodSplash(level, c, 12, 0.2);
			if (isLocal(e)) ScreenFx.flash(0.3f, 0x300008);
		}
	}
}
