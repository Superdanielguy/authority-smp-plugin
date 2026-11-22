package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import static dev.authoritysmp.mod.fx.Effects.*;

/** Heat: Infernal Body (a body made of fire), its left-click blast, and Blazing Jets (fire thrusters). */
final class Fire {
	private Fire() {}

	static final Map<Integer, Infernal> BODIES = new HashMap<>();
	static final Map<Integer, Jets> JETS = new HashMap<>();

	static void clear() {
		BODIES.clear();
		JETS.clear();
	}

	static boolean isLocal(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && e == mc.player;
	}

	/** flame colour: 0 = deep orange, 1 = white-hot yellow */
	static FxParticle flame(String sprite, Vec3 at, Vec3 v, double hot) {
		FxParticle q = p(sprite, at, v);
		if (q == null) return null;
		float h = (float) Math.max(0, Math.min(1, hot));
		return q.color(1f, 0.35f + 0.55f * h, 0.05f + 0.6f * h * h);
	}

	static FxParticle soul(Vec3 at, Vec3 v) {
		FxParticle q = p("glow", at, v);
		return q == null ? null : q.color(0.25f, 0.85f, 1f);
	}

	/** packet 9: a heat update (or the end, heat below 0); returns a new effect to start, or null */
	static Effects.Effect infernal(int id, float heat) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player != null && mc.player.getId() == id) dev.authoritysmp.mod.tree.ThermoHud.receive(heat);
		Infernal b = BODIES.get(id);
		if (heat < 0) {
			if (b != null) b.ending = true;
			return null;
		}
		if (b != null && !b.done) {
			b.heat = heat;
			b.idle = 0;
			return null;
		}
		b = new Infernal(id);
		b.heat = heat;
		BODIES.put(id, b);
		return b;
	}

	/** packet 11: jets on (ticks > 0) or off */
	static Effects.Effect jets(int id, int ticks) {
		Jets j = JETS.get(id);
		if (ticks <= 0) {
			if (j != null) j.left = 0;
			return null;
		}
		if (j != null && !j.done) {
			j.left = ticks;
			return null;
		}
		j = new Jets(id, ticks);
		JETS.put(id, j);
		return j;
	}

	// ------------------------------------------------------------------ 9: Infernal Body

	static final class Infernal implements Effects.Effect {
		final int id;
		float heat;
		int age, idle;
		boolean ending, done;

		Infernal(int id) { this.id = id; }

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			// the plugin sends a heat update every 10 ticks; if they stop (out of range) the fire dies down
			if (e == null || ending || ++idle > 40) {
				if (e != null) burnOut(level, e);
				done = true;
				BODIES.remove(id, this);
				return false;
			}
			Vec3 feet = e.position();
			double h = e.getBbHeight(), w = e.getBbWidth() * 0.5 + 0.08;
			double hot = 0.3 + heat * 0.7;
			boolean water = e.isInWater();
			if (age == 0) {
				// ignition: a ring of fire bursts out from the feet and a pillar of flame goes up
				ring(feet.add(0, 0.1, 0), 0.3, 40, 0.4f, 1f, 0.55f, 0.1f, 12, 0.45);
				for (int i = 0; i < 40; i++) {
					Vec3 at = feet.add(r(-w, w), r(0, h), r(-w, w));
					FxParticle q = flame("glow", at, new Vec3(r(-0.05, 0.05), r(0.1, 0.35), r(-0.05, 0.05)), r(0.2, 1));
					if (q != null) q.size((float) r(0.25, 0.45), 0f).fade(1f, 0f).life((int) r(10, 20)).drag(0.9f);
				}
				FxParticle core = p("core", feet.add(0, h * 0.5, 0));
				if (core != null) core.color(1f, 0.6f, 0.15f).size(3f, 0.5f).fade(0.8f, 0f).life(8);
				shakeNear(feet, 0.7f, 10);
				if (isLocal(e)) ScreenFx.flash(0.5f, 0xFF7A10);
			}
			int n = water ? 1 : 8 + (int) (heat * 8);
			// the body burns: flames licking up its whole surface
			for (int i = 0; i < n; i++) {
				double a = r(0, Math.PI * 2), y = r(0, h);
				Vec3 at = feet.add(Math.cos(a) * w, y, Math.sin(a) * w);
				FxParticle q = flame("glow", at, new Vec3(Math.cos(a) * 0.01, r(0.04, 0.1), Math.sin(a) * 0.01), r(0, hot));
				if (q != null) q.size((float) r(0.2, 0.38), 0f).fade(0.9f, 0f).life((int) r(8, 14));
			}
			if (!water) {
				// tongues of fire reaching up above the head
				for (int i = 0; i < 3 + (int) (heat * 3); i++) {
					Vec3 at = feet.add(r(-w, w) * 0.8, r(h * 0.6, h), r(-w, w) * 0.8);
					FxParticle q = flame("glow", at, new Vec3(r(-0.02, 0.02), r(0.12, 0.24), r(-0.02, 0.02)), r(0.2, hot));
					if (q != null) q.size((float) r(0.3, 0.45), 0f).fade(0.95f, 0f).life((int) r(9, 15)).drag(0.92f);
				}
				// a crown of fire turning round the head
				for (int i = 0; i < 8; i++) {
					double a = Math.PI * 2 * i / 8 + age * 0.2;
					FxParticle q = flame("glow", feet.add(Math.cos(a) * 0.4, h + 0.15, Math.sin(a) * 0.4), new Vec3(0, 0.05, 0), 0.5 + heat * 0.5);
					if (q != null) q.size(0.2f, 0f).fade(0.9f, 0f).life(5);
				}
				// burning footprints and a trail of fire where they walk
				Vec3 mv = e.getDeltaMovement();
				if (mv.x * mv.x + mv.z * mv.z > 0.002 && e.onGround()) {
					for (int i = 0; i < 2; i++) {
						Vec3 at = feet.add(r(-0.3, 0.3), 0.05, r(-0.3, 0.3));
						FxParticle q = flame("glow", at, new Vec3(0, r(0.01, 0.03), 0), r(0, 0.6));
						if (q != null) q.size(0.3f, 0f).fade(0.9f, 0f).life((int) r(20, 30));
					}
					FxParticle mark = p("glow", feet.add(0, 0.03, 0));
					if (mark != null) mark.color(1f, 0.3f, 0.02f).size(0.7f, 0.2f).fade(0.35f, 0f).life(40);
				}
				// molten drops falling off the body
				if (age % 3 == 0) {
					FxParticle q = flame("drop", feet.add(r(-w, w), r(0.4, h * 0.8), r(-w, w)), new Vec3(r(-0.03, 0.03), 0, r(-0.03, 0.03)), r(0.2, 0.8));
					if (q != null) q.size(0.12f, 0.06f).fade(1f, 0.6f).life(30).gravity(0.8f).physics(true);
				}
				// a pulse of fire bursts out every so often
				if (age > 0 && age % 30 == 0) {
					ring(feet.add(0, 0.15, 0), 0.4, 36, 0.4f, 1f, 0.5f, 0.08f, 10, 0.35);
					FxParticle c = p("core", feet.add(0, h * 0.5, 0));
					if (c != null) c.color(1f, 0.6f, 0.15f).size(2.4f, 0.4f).fade(0.5f, 0f).life(6);
					shakeNear(feet, 0.3f, 8);
				}
			}
			// blue soul flames mixed in
			if (age % 2 == 0) {
				double a = r(0, Math.PI * 2);
				FxParticle q = soul(feet.add(Math.cos(a) * w, r(0.2, h), Math.sin(a) * w), new Vec3(0, r(0.03, 0.07), 0));
				if (q != null) q.size(0.18f, 0f).fade(0.8f, 0f).life(12);
			}
			// two flame wisps circling the waist, leaving a trail
			for (int s = 0; s < 2; s++) {
				double a = age * 0.32 + s * Math.PI;
				Vec3 at = feet.add(Math.cos(a) * (w + 0.35), h * 0.45 + Math.sin(age * 0.15 + s) * 0.25, Math.sin(a) * (w + 0.35));
				FxParticle q = flame("glow", at, Vec3.ZERO, 0.6 + heat * 0.4);
				if (q != null) q.size(0.22f, 0.02f).fade(1f, 0f).life(9);
			}
			// embers thrown up into the air
			if (!water && age % 2 == 0) {
				FxParticle q = flame("spark", feet.add(r(-w, w), r(h * 0.3, h), r(-w, w)), new Vec3(r(-0.06, 0.06), r(0.08, 0.2), r(-0.06, 0.06)), r(0.5, 1));
				if (q != null) q.size(0.09f, 0.02f).fade(1f, 0.2f).life((int) r(20, 35)).gravity(-0.02f).drag(0.96f);
			}
			// warm glow round the body (a big soft light)
			FxParticle halo = p("glow", feet.add(0, h * 0.5, 0));
			if (halo != null) halo.color(1f, 0.45f + heat * 0.3f, 0.1f).size((float) (h * 1.1), (float) (h * 1.1)).fade(0.12f + heat * 0.1f, 0f).life(2);
			// heat smoke off the top of the head
			if (age % 3 == 0) {
				FxParticle q = p("smoke", feet.add(r(-0.2, 0.2), h + 0.1, r(-0.2, 0.2)), new Vec3(0, r(0.03, 0.06), 0));
				if (q != null) q.color(0.2f, 0.16f, 0.14f).size(0.3f, 0.8f).fade(water ? 0.6f : 0.3f, 0f).life(25).unlit();
			}
			// scorch ring on the ground
			if (age % 8 == 0 && e.onGround()) ring(feet.add(0, 0.05, 0), w + 0.2, 16, 0.2f, 1f, 0.4f, 0.05f, 8, 0.06);
			// nearly burnt out: it flickers white-hot and crackles
			if (heat > 0.8 && age % 3 == 0) {
				FxParticle q = p("spark", feet.add(r(-w, w), r(0, h), r(-w, w)), new Vec3(r(-0.15, 0.15), r(0, 0.2), r(-0.15, 0.15)));
				if (q != null) q.color(1f, 1f, 0.85f).size(0.12f, 0f).fade(1f, 0f).life(8);
			}
			if (isLocal(e)) ScreenFx.holdVignette(0.18f + heat * 0.32f, 0xFF6A00);
			age++;
			return true;
		}

		void burnOut(ClientLevel level, Entity e) {
			Vec3 mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
			for (int i = 0; i < 24; i++) {
				FxParticle q = p("smoke", mid.add(r(-0.3, 0.3), r(-0.8, 0.8), r(-0.3, 0.3)), new Vec3(r(-0.03, 0.03), r(0.03, 0.09), r(-0.03, 0.03)));
				if (q != null) q.color(0.18f, 0.15f, 0.13f).size(0.4f, 1.2f).fade(0.6f, 0f).life((int) r(25, 45)).unlit();
			}
			for (int i = 0; i < 16; i++) {
				FxParticle q = flame("spark", mid, new Vec3(r(-1, 1), r(0, 1), r(-1, 1)).normalize().scale(r(0.1, 0.3)), r(0.4, 1));
				if (q != null) q.size(0.1f, 0f).fade(1f, 0f).life((int) r(12, 22)).gravity(0.5f).physics(true);
			}
		}
	}

	// ------------------------------------------------------------------ 10: Infernal Body blast

	static final class Shot implements Effects.Effect {
		final Vec3 a, b;
		int age;

		Shot(Vec3 a, Vec3 b) {
			this.a = a;
			this.b = b;
		}

		@Override
		public boolean tick(ClientLevel level) {
			Vec3 d = b.subtract(a);
			double len = d.length();
			Vec3 dir = len < 1e-4 ? new Vec3(0, 0, 1) : d.scale(1 / len);
			if (age == 0) {
				// a jet of fire rips out to the end
				for (int i = 0; i < 60; i++) {
					double t = r(0, 1);
					Vec3 at = a.add(d.scale(t)).add(r(-0.15, 0.15), r(-0.15, 0.15), r(-0.15, 0.15));
					FxParticle q = flame("glow", at, dir.scale(r(0.1, 0.4)), r(0.3, 1));
					if (q != null) q.size((float) (0.15 + 0.25 * t), 0f).fade(1f, 0f).life((int) r(6, 12)).drag(0.85f);
				}
				for (int i = 0; i < 12; i++) {
					FxParticle q = p("core", a.add(d.scale(i / 12.0)));
					if (q != null) q.color(1f, 0.9f, 0.6f).size(0.25f, 0f).fade(1f, 0f).life(4);
				}
				FxParticle m = p("core", a.add(dir.scale(0.4)));
				if (m != null) m.color(1f, 0.7f, 0.2f).size(0.9f, 0f).fade(1f, 0f).life(4);
			}
			if (age == 2) {
				// fireball bloom where it lands
				FxParticle c = p("core", b);
				if (c != null) c.color(1f, 0.75f, 0.3f).size(3.2f, 0.4f).fade(0.9f, 0f).life(7);
				for (int i = 0; i < 50; i++) {
					Vec3 v = new Vec3(r(-1, 1), r(-0.6, 1), r(-1, 1)).normalize().scale(r(0.1, 0.35));
					FxParticle q = flame("glow", b, v, r(0, 1));
					if (q != null) q.size((float) r(0.25, 0.5), 0f).fade(1f, 0f).life((int) r(8, 16)).drag(0.88f);
				}
				for (int i = 0; i < 14; i++) {
					FxParticle q = flame("spark", b, new Vec3(r(-1, 1), r(0, 1), r(-1, 1)).normalize().scale(r(0.2, 0.5)), r(0.6, 1));
					if (q != null) q.size(0.1f, 0f).fade(1f, 0.2f).life((int) r(15, 25)).gravity(0.6f).physics(true);
				}
				for (int i = 0; i < 8; i++) {
					FxParticle q = p("smoke", b.add(r(-0.5, 0.5), r(-0.3, 0.5), r(-0.5, 0.5)), new Vec3(0, r(0.02, 0.06), 0));
					if (q != null) q.color(0.2f, 0.17f, 0.15f).size(0.5f, 1.4f).fade(0.5f, 0f).life((int) r(25, 40)).unlit();
				}
				ring(b, 0.4, 28, 0.35f, 1f, 0.55f, 0.1f, 9, 0.35);
				level.addParticle(ParticleTypes.LAVA, b.x, b.y, b.z, 0, 0, 0);
				shakeNear(b, 0.5f, 8);
				return false;
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 11: Blazing Jets

	static final class Jets implements Effects.Effect {
		final int id;
		int left, age;
		boolean done, wasAir;

		Jets(int id, int ticks) {
			this.id = id;
			this.left = ticks;
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || left-- <= 0 || e.isInWater()) {
				if (e != null) fizzle(e);
				done = true;
				JETS.remove(id, this);
				return false;
			}
			Vec3 feet = e.position();
			double yaw = Math.toRadians(e.getYRot());
			Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
			Vec3 look = e.getLookAngle();
			boolean air = !e.onGround();
			if (age == 0) {
				// lift-off: a blast ring and debris kicked up off the ground
				ring(feet.add(0, 0.1, 0), 0.3, 44, 0.45f, 1f, 0.5f, 0.08f, 12, 0.55);
				ring(feet.add(0, 0.15, 0), 0.2, 24, 0.3f, 0.3f, 0.8f, 1f, 10, 0.4);
				debris(level, feet, 16);
				FxParticle c = p("core", feet.add(0, 0.3, 0));
				if (c != null) c.color(1f, 0.65f, 0.2f).size(2.6f, 0.3f).fade(0.9f, 0f).life(6);
				for (int i = 0; i < 12; i++) {
					FxParticle q = p("smoke", feet.add(r(-0.6, 0.6), 0.2, r(-0.6, 0.6)), new Vec3(r(-0.15, 0.15), r(0.02, 0.08), r(-0.15, 0.15)));
					if (q != null) q.color(0.25f, 0.21f, 0.18f).size(0.5f, 1.5f).fade(0.5f, 0f).life((int) r(25, 40)).unlit();
				}
				shakeNear(feet, 1f, 10);
				if (isLocal(e)) ScreenFx.flash(0.35f, 0xFF8A20);
			}
			if (air) {
				if (!wasAir) {
					// the thrusters ignite in mid-air
					for (int s = -1; s <= 1; s += 2) {
						Vec3 n = nozzle(feet, fwd, side, s);
						FxParticle q = p("core", n);
						if (q != null) q.color(1f, 0.85f, 0.5f).size(1.2f, 0f).fade(1f, 0f).life(5);
					}
				}
				// exhaust: pushed out behind and below, against the way they fly
				Vec3 mv = e.getDeltaMovement();
				Vec3 back = mv.lengthSqr() > 0.004 ? mv.normalize().scale(-1) : look.scale(-1);
				Vec3 ex = back.scale(0.8).add(0, -0.6, 0).normalize();
				for (int s = -1; s <= 1; s += 2) {
					Vec3 n = nozzle(feet, fwd, side, s);
					// two long glowing streaks left hanging in the air behind them
					FxParticle streak = p("core", n);
					if (streak != null) streak.color(1f, 0.92f, 0.65f).size(0.5f, 0.05f).fade(1f, 0f).life(16);
					FxParticle outer = flame("glow", n, Vec3.ZERO, 0.35);
					if (outer != null) outer.size(0.75f, 0.05f).fade(0.7f, 0f).life(22);
					FxParticle blue = soul(n, ex.scale(0.12));
					if (blue != null) blue.size(0.35f, 0f).fade(0.9f, 0f).life(7);
					// the fire plume
					for (int i = 0; i < 8; i++) {
						Vec3 v = ex.scale(r(0.25, 0.6)).add(r(-0.05, 0.05), r(-0.05, 0.05), r(-0.05, 0.05));
						FxParticle q = flame("glow", n, v, 1 - i / 8.0);
						if (q != null) q.size((float) r(0.3, 0.5), 0.05f).fade(1f, 0f).life((int) r(6, 12)).drag(0.86f);
					}
					// smoke trail
					FxParticle sm = p("smoke", n.add(ex.scale(0.9)), ex.scale(0.04).add(0, 0.015, 0));
					if (sm != null) sm.color(0.2f, 0.17f, 0.15f).size(0.35f, 1.3f).fade(0.45f, 0f).life((int) r(30, 45)).unlit();
					// embers raining down
					FxParticle sp = flame("spark", n, ex.scale(r(0.3, 0.7)).add(r(-0.1, 0.1), 0, r(-0.1, 0.1)), r(0.6, 1));
					if (sp != null) sp.size(0.1f, 0f).fade(1f, 0.3f).life((int) r(20, 35)).gravity(0.5f).physics(true);
				}
				// shockwave rings blown off their back
				if (age % 7 == 0) {
					Vec3 c = feet.add(0, 1.1, 0).add(back.scale(0.6));
					Vec3 u = side(back), w = back.cross(u).normalize();
					for (int i = 0; i < 28; i++) {
						double a = Math.PI * 2 * i / 28;
						Vec3 dir = u.scale(Math.cos(a)).add(w.scale(Math.sin(a)));
						FxParticle q = flame("glow", c.add(dir.scale(0.3)), dir.scale(0.22).add(back.scale(0.1)), 0.7);
						if (q != null) q.size(0.22f, 0f).fade(0.9f, 0f).life(8).drag(0.85f);
					}
				}
				if (isLocal(e)) {
					ScreenFx.holdVignette(0.3f, 0xFF6A00);
					ScreenFx.addShake(0.2f);
				}
			} else {
				// on the ground: flames lick round the feet, ready to go
				for (int i = 0; i < 3; i++) {
					double a = r(0, Math.PI * 2);
					FxParticle q = flame("glow", feet.add(Math.cos(a) * 0.45, 0.05, Math.sin(a) * 0.45), new Vec3(0, r(0.04, 0.09), 0), r(0, 0.8));
					if (q != null) q.size(0.2f, 0f).fade(0.9f, 0f).life((int) r(8, 12));
				}
			}
			// the fire trail they leave behind (hangs in the air where they were)
			for (int i = 0; i < 4; i++) {
				Vec3 at = feet.add(r(-0.25, 0.25), r(0, 0.3), r(-0.25, 0.25));
				FxParticle q = flame("glow", at, new Vec3(0, r(0.005, 0.02), 0), r(0, 0.7));
				if (q != null) q.size((float) r(0.3, 0.45), 0f).fade(0.85f, 0f).life((int) r(14, 22));
			}
			if (age % 2 == 0) {
				FxParticle q = soul(feet.add(r(-0.2, 0.2), 0.1, r(-0.2, 0.2)), new Vec3(0, 0.02, 0));
				if (q != null) q.size(0.22f, 0f).fade(0.8f, 0f).life(14);
			}
			if (age % 3 == 0) {
				FxParticle q = p("spark", feet.add(r(-0.3, 0.3), r(0, 0.4), r(-0.3, 0.3)), new Vec3(r(-0.08, 0.08), r(0, 0.1), r(-0.08, 0.08)));
				if (q != null) q.color(1f, 1f, 0.8f).size(0.08f, 0f).fade(1f, 0f).life(8);
			}
			// flames burning in their hands while flying
			if (air) {
				for (int s = -1; s <= 1; s += 2) {
					Vec3 hand = feet.add(0, 0.95, 0).add(side.scale(0.4 * s)).add(fwd.scale(0.1));
					FxParticle q = flame("glow", hand, new Vec3(0, r(0.02, 0.05), 0), r(0.3, 1));
					if (q != null) q.size(0.26f, 0f).fade(1f, 0f).life(6);
					FxParticle b = soul(hand, new Vec3(0, 0.03, 0));
					if (b != null) b.size(0.16f, 0f).fade(0.9f, 0f).life(5);
				}
			}
			// heat glow round them
			FxParticle halo = p("glow", feet.add(0, e.getBbHeight() * 0.5, 0));
			if (halo != null) halo.color(1f, 0.5f, 0.12f).size(air ? 3f : 2f, air ? 3f : 2f).fade(air ? 0.18f : 0.1f, 0f).life(2);
			wasAir = air;
			age++;
			return true;
		}

		static Vec3 nozzle(Vec3 feet, Vec3 fwd, Vec3 side, int s) {
			return feet.add(0, 1.15, 0).add(fwd.scale(-0.28)).add(side.scale(0.3 * s));
		}

		void fizzle(Entity e) {
			Vec3 at = e.position().add(0, 1, 0);
			for (int i = 0; i < 14; i++) {
				FxParticle q = p("smoke", at.add(r(-0.4, 0.4), r(-0.6, 0.4), r(-0.4, 0.4)), new Vec3(0, r(0.03, 0.08), 0));
				if (q != null) q.color(0.3f, 0.27f, 0.25f).size(0.35f, 1.1f).fade(0.5f, 0f).life((int) r(20, 35)).unlit();
			}
		}
	}
}
