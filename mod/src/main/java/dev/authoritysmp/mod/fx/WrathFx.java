package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static dev.authoritysmp.mod.fx.Blood.crimson;
import static dev.authoritysmp.mod.fx.Blood.isLocal;
import static dev.authoritysmp.mod.fx.Effects.*;

/**
 * Shader effects for the rest of Wrath's techniques: Slashing Rebound's spinning blade, the red strikes of Offensive
 * Engagement / Onslaught, Mirror of Misery, Crimson Scale, Lethal Spite, Ichor Conversion and Rivers of Resentment.
 */
final class WrathFx {
	private WrathFx() {}

	static final List<Scale> SCALES = new ArrayList<>();

	static void clear() { SCALES.clear(); }

	/** a direction from a yaw and pitch in degrees (Minecraft's convention) */
	static Vec3 dir(float yaw, float pitch) {
		double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
		return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
	}

	// ------------------------------------------------------------------ 38: Slashing Rebound's spinning sword

	static final class Spin implements Effects.Effect, Shade.Shaded {
		final int display, ticks;
		int age;
		Vec3 last;

		Spin(int display, int ticks) {
			this.display = display;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity d = level.getEntity(display);
			if (d == null || age >= ticks) return false;
			Vec3 at = d.position();
			if (age % 2 == 0) bloodSplash(level, at, 2, 0.15);
			last = at;
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity d = level.getEntity(display);
			if (d == null) return;
			Vec3 c = d.getPosition(pt);
			double t = age + pt, spin = Math.toRadians(t * 35);
			// a disc of blood-light cut by the whirling blade: two blades of light chasing each other round
			Vec3 ex = new Vec3(1, 0, 0), ey = new Vec3(0, 0, 1);
			for (int k = 0; k < 2; k++) {
				double a0 = spin + k * Math.PI;
				b.arc(Shade.Kind.SLASH, c, ex, ey, 0.45, 1.45, a0, a0 + Math.toRadians(150), 14, 120, Shade.argb(Shade.BLOOD, 1));
			}
			b.flat(Shade.Kind.RING, c, 1.5, -spin, 50, Shade.argb(Shade.BLOOD, 0.55));
			b.billboard(Shade.Kind.GLOW, c, 2.4, 0, 0, Shade.argb(Shade.BLOOD, 0.5));
		}
	}

	// ------------------------------------------------------------------ 39: a red strike (the punches and swings)

	static final class Strike implements Effects.Effect, Shade.Shaded {
		final Vec3 at, ex, ey;
		final double size, start;
		final boolean facing;
		final int seed;
		int age;

		Strike(Vec3 at, float size, float yaw, float pitch, int mode) {
			this.at = at;
			this.size = Math.max(0.3, size);
			this.facing = mode == 0;
			Vec3 f = dir(yaw, pitch);
			Vec3 right = Effects.side(f);
			this.ex = right;
			this.ey = f.cross(right).normalize();
			this.start = r(0, Math.PI * 2);
			this.seed = (int) r(0, 900);
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				bloodSplash(level, at, 6, 0.25);
				Shade.bill(Shade.Kind.GLOW, at, 5, Shade.BLOOD).size(size * 1.4, size * 0.6).alpha(0.8f, 0).start();
			}
			return ++age < 9;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			double t = age + pt;
			double sweep = Math.min(1, t / 2.0);
			int burn = (int) Math.min(999, Math.max(0, (t - 2) / 7) * 1000);
			Vec3 x = ex, y = ey;
			if (facing) {
				x = b.right;
				y = b.up;
			}
			double a0 = start, a1 = start + Math.toRadians(210) * sweep;
			b.arc(Shade.Kind.SLASH, at, x, y, size * 0.32, size * 0.55, a0, a1, 16, burn, Shade.argb(Shade.BLOOD, 1));
			b.arc(Shade.Kind.SLASH, at, x, y, size * 0.2, size * 0.36, a0 + 0.5, a1 + 0.3, 12, Math.min(999, burn + 200), Shade.argb(0xFF5A40, 0.8));
		}
	}

	// ------------------------------------------------------------------ 40: Mirror of Misery (follows its two orbs)

	/**
	 * Two glowing blood orbs circling you and a rune circle turning at your feet, all particles (no shaders). Each orb
	 * is a sphere with glowing cracked veins and a bright rim, a white-hot heart, and two layers of red light round it;
	 * every piece rides the same orbit the server uses (1 block above you, 10 degrees a tick, the radius shrinking from
	 * 1.5), so the orbs stay exactly opposite each other, smooth, and in step with their own light. A short glowing
	 * tail follows each one.
	 */
	static final class Mirror implements Effects.Effect {
		final int owner, ticks;
		int age;
		boolean done;
		Entity who;

		Mirror(int owner, int o1, int o2, int ticks) {
			this.owner = owner;
			this.ticks = Math.max(1, ticks);
		}

		/** where orb k (0 or 1) is now */
		Vec3 orb(int k) {
			if (done || who == null || who.isRemoved()) return null;
			double yaw = Math.toRadians(age * 10.0 + k * 180), rad = Math.max(0.3, 1.5 - age / 200.0);
			return who.position().add(-Math.sin(yaw) * rad, 1, Math.cos(yaw) * rad);
		}

		/** a piece of orb k that rides the orbit for the whole cast at steady brightness */
		void ride(int k, String sprite, int rgb, double size, float alpha, float spin) {
			Vec3 at = orb(k);
			if (at == null) return;
			FxParticle q = WStyle.piece(sprite, at, Vec3.ZERO, rgb, size, size, alpha, ticks + 2);
			if (q == null) return;
			q.fade(alpha, alpha).follow(() -> orb(k)).fadeIn(5);
			if (spin != 0) q.spin(spin);
		}

		@Override
		public boolean tick(ClientLevel level) {
			who = level.getEntity(owner);
			if (age >= ticks || who == null) {
				if (!done && who != null) for (int k = 0; k < 2; k++) {
					// they burst as it ends
					Vec3 o = orb(k);
					if (o == null) continue;
					FxParticle f = WStyle.piece("glow", o, Vec3.ZERO, WStyle.RED, 1.2, 2.6, 0.9f, 7);
					FxParticle c = WStyle.piece("core", o, Vec3.ZERO, WStyle.HOT, 0.5, 0.1, 1f, 5);
					for (int i = 0; i < 10; i++) WStyle.mote(o, WStyle.rndDir().scale(r(0.08, 0.2)), WStyle.mix(WStyle.RED, WStyle.HOT, r(0, 0.5)), r(0.08, 0.13), (int) r(10, 18));
				}
				done = true;
				return false;
			}
			if (age == 0) {
				for (int k = 0; k < 2; k++) {
					ride(k, "glow", WStyle.DEEP, 1.7, 0.45f, 0);           // wide dark-red light
					ride(k, "glow", WStyle.RED, 1.0, 0.85f, 0);            // red light
					ride(k, "orb", 0xFF2418, 0.5, 1f, 0.07f);              // the veined sphere, turning
					ride(k, "ring", WStyle.mix(WStyle.RED, WStyle.HOT, 0.35), 0.56, 0.9f, 0); // its bright rim
					ride(k, "core", WStyle.HOT, 0.2, 0.95f, 0);            // white-hot heart
				}
				// the rune circle at their feet, turning the other way
				FxParticle rn = WStyle.piece("rune", who.position().add(0, 0.05, 0), Vec3.ZERO, WStyle.RED, 3.2, 3.2, 0.6f, ticks + 2);
				if (rn != null) rn.fade(0.6f, 0.6f).follow(() -> done || who == null || who.isRemoved() ? null : who.position().add(0, 0.05, 0)).flat(0, -0.02f).fadeIn(8);
			}
			// a short glowing tail behind each orb (the same on both)
			for (int k = 0; k < 2; k++) {
				Vec3 o = orb(k);
				if (o == null) continue;
				WStyle.piece("glow", o, Vec3.ZERO, WStyle.RED, 0.55, 0.1, 0.6f, 7);
				if (age % 3 == k) WStyle.mote(o, WStyle.rndDir().scale(0.015), WStyle.mix(WStyle.RED, WStyle.HOT, r(0, 0.5)), r(0.07, 0.11), (int) r(8, 12));
			}
			age++;
			return true;
		}
	}

	/** 41: pain thrown back at the attacker */
	static void reflect(ClientLevel level, int victim, int attacker) {
		Entity v = level.getEntity(victim), a = level.getEntity(attacker);
		if (v == null || a == null) return;
		Vec3 from = Blood.chest(v), to = Blood.chest(a);
		Shade.beam(Shade.Kind.BEAM, from, to, 8, Shade.BLOOD).size(0.45, 0.1).alpha(1, 0).param((int) Math.min(4000, from.distanceTo(to) * 10)).start();
		Shade.flash(to, 2.8, Shade.BLOOD, 7);
		Shade.bill(Shade.Kind.RING, to, 8, Shade.BLOOD).size(0.3, 2.2).alpha(1, 0).param(120).start();
		WStyle.fan(to, to.subtract(from), 0.5, 0.7);
		bloodSplash(level, to, 14, 0.3);
		if (isLocal(a)) {
			ScreenFx.flash(0.4f);
			ScreenFx.addShake(0.8f);
		}
	}

	// ------------------------------------------------------------------ 42-44: Crimson Scale

	static final class Scale implements Effects.Effect, Shade.Shaded {
		final int owner;
		final Vec3 at, f;
		int age;
		boolean done;

		Scale(int owner, Vec3 at, float yaw, float pitch) {
			this.owner = owner;
			this.at = at;
			this.f = dir(yaw, pitch);
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				Shade.flash(at, 1.8, Shade.BLOOD, 6);
				bloodSplash(level, at, 8, 0.2);
			}
			if (done || ++age > 420) {
				SCALES.remove(this);
				return false;
			}
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			double t = age + pt;
			// a hovering shard of blood pointing the way it will fire, in a slowly turning halo
			Vec3 tip = at.add(f.scale(0.55)), tail = at.add(f.scale(-0.2));
			b.beam(Shade.Kind.SLASH, tail, tip, 0.32 + 0.04 * Math.sin(t * 0.3), 80, Shade.argb(Shade.BLOOD, 1));
			b.billboard(Shade.Kind.GLOW, at, 0.9, 0, 0, Shade.argb(Shade.BLOOD, 0.6));
			b.billboard(Shade.Kind.SIGIL, at, 0.7, t * 0.04, 2, Shade.argb(Shade.BLOOD, 0.45));
		}

		/** fires: a streak of blood-light along its line, stopping at the first solid block */
		void fire(ClientLevel level) {
			done = true;
			Vec3 end = at;
			for (int j = 1; j <= 14; j++) {
				Vec3 p = at.add(f.scale(j / 2.0));
				BlockPos bp = BlockPos.containing(p);
				if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) break;
				end = p;
			}
			Shade.beam(Shade.Kind.BEAM, at, end, 9, Shade.BLOOD).size(0.55, 0.1).alpha(1, 0).param((int) (at.distanceTo(end) * 10)).start();
			Shade.flash(at, 2.2, Shade.BLOOD, 6);
			Shade.bill(Shade.Kind.RING, end, 8, Shade.BLOOD).size(0.3, 1.8).alpha(1, 0).param(120).start();
			WStyle.fan(at, end.subtract(at), 0.25, 0.8);
			WStyle.bloom(end, 0.5);
		}

		void pop() {
			done = true;
			Shade.flash(at, 2.5, Shade.BLOOD, 8);
			Shade.bill(Shade.Kind.RING, at, 8, Shade.BLOOD).size(0.3, 2).alpha(1, 0).param(120).start();
			WStyle.bloom(at, 0.6);
		}
	}

	static void scaleFire(ClientLevel level, int owner, Vec3 at) {
		Scale best = null;
		double bd = 0.5;
		for (Scale s : SCALES) {
			if (s.owner != owner || s.done) continue;
			double d = s.at.distanceTo(at);
			if (d < bd) { bd = d; best = s; }
		}
		if (best != null) best.fire(level);
	}

	static void scaleClear(int owner) {
		for (Scale s : SCALES) if (s.owner == owner && !s.done) s.pop();
	}

	// ------------------------------------------------------------------ 45 / 46: Lethal Spite

	static final class Spite implements Effects.Effect, Shade.Shaded {
		final int id, ticks;
		final boolean mark;
		int age;

		Spite(int id, int ticks, boolean mark) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
			this.mark = mark;
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			if (age == 0 && mark) {
				Shade.flash(Blood.chest(e), 2.5, 0x8A0010, 8);
				WStyle.bloom(Blood.chest(e), 0.6);
				if (isLocal(e)) {
					ScreenFx.flash(0.6f, 0x300006);
					ScreenFx.addShake(1f);
				}
			}
			if (mark && isLocal(e)) ScreenFx.holdVignette(0.3f * (1 - (float) age / ticks), 0x300006);
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null) return;
			double t = age + pt;
			float fade = (float) Math.min(1, Math.min(t / 5, (ticks - t) / 10));
			Vec3 base = Shade.pos(e, pt);
			if (mark) {
				// marked: a dark haze clings to them under a seal
				if (!Shade.selfView(e)) b.cylinder(Shade.Kind.AURA, base, 0.55, e.getBbHeight() * 1.1, 14, id % 300, Shade.argb(0x8A0010, 0.45 * fade));
				if (!isLocal(e)) b.billboard(Shade.Kind.SIGIL, base.add(0, e.getBbHeight() + 0.5, 0), 0.9, 0, 2, Shade.argb(0x8A0010, 0.9 * fade));
				return;
			}
			// armed: three drops of blood circling, waiting for someone to hit them
			Vec3 c = base.add(0, 1.2, 0);
			for (int k = 0; k < 3; k++) {
				double a = Math.toRadians(t * 10 + k * 120);
				Vec3 at = c.add(Math.cos(a), Math.sin(t * 0.1 + k) * 0.15, Math.sin(a));
				b.billboard(Shade.Kind.GLOW, at, 0.9, 0, 0, Shade.argb(Shade.BLOOD, 0.6 * fade));
				b.billboard(Shade.Kind.ORB, at, 0.32, t * 0.08, k * 97, Shade.argb(Shade.BLOOD, fade));
			}
		}
	}

	// ------------------------------------------------------------------ 47 / 48: Ichor Conversion

	static final int GOLD = 0xFFC21E;

	static final class Ichor implements Effects.Effect, Shade.Shaded {
		final int owner;
		final Vec3 a, b, c;
		final int ticks = 7;
		int age;
		boolean done;

		Ichor(int owner, Vec3 a, Vec3 b, Vec3 c) {
			this.owner = owner;
			this.a = a;
			this.b = b;
			this.c = c;
		}

		Vec3 at(double t) {
			double u = 1 - t;
			return a.scale(u * u).add(c.scale(2 * u * t)).add(b.scale(t * t));
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (done || age >= ticks) return false;
			Vec3 p = at((double) age / ticks);
			FxParticle d = p("drop", p, new Vec3(0, -0.02, 0));
			if (d != null) d.color(1f, 0.75f, 0.1f).size(0.1f, 0.05f).life(25).gravity(0.7f).physics(true).unlit();
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch bt, float pt, ClientLevel level) {
			if (done) return;
			double t = Math.min(1, (age + pt) / ticks);
			Vec3 p = at(t), back = at(Math.max(0, t - 0.25));
			bt.beam(Shade.Kind.BEAM, back, p, 0.3, (int) (back.distanceTo(p) * 10), Shade.argb(GOLD, 0.9));
			bt.billboard(Shade.Kind.GLOW, p, 1.4, 0, 0, Shade.argb(GOLD, 0.8));
			bt.billboard(Shade.Kind.ORB, p, 0.4, (age + pt) * 0.1, 33, Shade.argb(GOLD, 1));
		}
	}

	static final class IchorMark implements Effects.Effect, Shade.Shaded {
		final int id, ticks;
		int age;

		IchorMark(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			if (age == 0) {
				Shade.flash(Blood.chest(e), 2.4, GOLD, 8);
				Shade.bill(Shade.Kind.RING, Blood.chest(e), 8, GOLD).size(0.3, 2.2).alpha(1, 0).param(110).start();
			}
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null) return;
			double t = age + pt;
			float fade = (float) Math.min(1, (ticks - t) / 12);
			// golden ichor running down them: their armour softening
			if (!Shade.selfView(e)) b.cylinder(Shade.Kind.AURA, Shade.pos(e, pt), 0.55, e.getBbHeight(), 14, 11, Shade.argb(GOLD, 0.35 * fade));
		}
	}

	// ------------------------------------------------------------------ 49 / 50: Rivers of Resentment

	/** Styx, Phlegethon, Lethe, Cocytus */
	static int riverColour(int which) {
		return switch (which) {
			case 1 -> 0xC8961E;
			case 2 -> 0xFF5A10;
			case 3 -> 0xD8F0DA;
			case 4 -> 0x8A30D0;
			default -> Shade.BLOOD;
		};
	}

	static final class River implements Effects.Effect, Shade.Shaded {
		final Vec3 c;
		final int which, ticks, rgb;
		int age;

		River(Vec3 c, int which, int ticks) {
			this.c = c;
			this.which = which;
			this.ticks = Math.max(1, ticks);
			this.rgb = riverColour(which);
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age >= ticks) return false;
			if (age % 17 == 0) {
				// each surge: a wave rolls out over the ground
				Shade.shock(c, 7, 16, rgb, 60);
				if (rgb == Shade.BLOOD) WStyle.slam(c, 5);
				shakeNear(c, 0.8f, 12);
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null && mc.player.position().distanceTo(c) < 7) ScreenFx.flash(0.3f, rgb);
			}
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			double t = age + pt;
			float fade = (float) Math.min(1, Math.min(t / 6, (ticks - t) / 12));
			Vec3 g = c.add(0, 0.06, 0);
			// the river's circle: runes, a turning inner ring and a wall of its colour along the edge
			b.flat(Shade.Kind.SIGIL, g, 6.2, t * 0.01, 0, Shade.argb(rgb, 0.8 * fade));
			b.flat(Shade.Kind.SIGIL, g, 3.4, -t * 0.02, 1, Shade.argb(rgb, 0.55 * fade));
			b.cylinder(Shade.Kind.AURA, c, 6, 2.4, 48, which * 31, Shade.argb(rgb, 0.5 * fade));
		}
	}

	static final class RiverMark implements Effects.Effect, Shade.Shaded {
		final int id, ticks, rgb;
		int age;

		RiverMark(int id, int which, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
			this.rgb = riverColour(which);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			if (age == 0) Shade.flash(Blood.chest(e), 2.2, rgb, 8);
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || isLocal(e)) return;
			double t = age + pt;
			float fade = (float) Math.min(1, Math.min(t / 5, (ticks - t) / 15));
			b.billboard(Shade.Kind.SIGIL, Shade.pos(e, pt).add(0, e.getBbHeight() + 0.5, 0), 0.85, 0, 2, Shade.argb(rgb, 0.85 * fade));
		}
	}

	/** 51: Onslaught lands: a crack of red light on the target */
	static void onslaught(ClientLevel level, int target) {
		Entity e = level.getEntity(target);
		if (e == null) return;
		Vec3 c = Blood.chest(e);
		Shade.flash(c, 3.2, Shade.BLOOD, 8);
		Shade.bill(Shade.Kind.RING, c, 9, Shade.BLOOD).size(0.4, 3).alpha(1, 0).param(90).start();
		WStyle.bloom(c, 0.9);
		bloodSplash(level, c, 16, 0.35);
		shakeNear(c, 0.6f, 8);
	}
}
