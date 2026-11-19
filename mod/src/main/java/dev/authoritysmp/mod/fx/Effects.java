package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The effects the AuthoritySMP plugin asks for. Every packet starts with one id byte:
 * 1 = Crimson Ray wind-up, 2 = Crimson Ray beam, 3 = blood impact, 4 = blood clot,
 * 5 = Crimson Ray charging (sent on every right click while the % goes up),
 * 6 = Briar Prison, 7 = caught by briars, 8 = Frost Ring (see {@link Nature}),
 * 9 = Infernal Body, 10 = its fire blast, 11 = Blazing Jets (see {@link Fire}).
 */
public final class Effects {
	private static final List<Effect> ACTIVE = new ArrayList<>();
	/** effects started while the list is being ticked (an impact started by a beam) */
	private static final List<Effect> ACTIVE_NEXT = new ArrayList<>();
	/** the charge-up running for each caster while they keep clicking */
	private static final java.util.Map<Integer, Charge> HOLDS = new java.util.HashMap<>();

	private Effects() {}

	interface Effect {
		/** one client tick; false = finished */
		boolean tick(ClientLevel level);
	}

	public static void handle(byte[] data) {
		// 30 = the skill tree (its own reader)
		if (data.length > 0 && data[0] == 30) {
			dev.authoritysmp.mod.tree.SkillScreen.receive(data);
			return;
		}
		try {
			ByteBuffer b = ByteBuffer.wrap(data);
			int id = b.get();
			switch (id) {
				case 1 -> {
					int caster = b.getInt();
					Charge old = HOLDS.remove(caster);
					if (old != null) old.done = true;
					ACTIVE.add(new Charge(caster, b.getInt(), b.getFloat()));
				}
				case 5 -> {
					int caster = b.getInt();
					float pct = Math.max(0f, Math.min(1f, b.getFloat()));
					Charge c = HOLDS.get(caster);
					if (c == null || c.done) {
						c = new Charge(caster, 1, 1f);
						c.hold = true;
						HOLDS.put(caster, c);
						ACTIVE.add(c);
					}
					c.pct = pct;
					c.idle = 0;
				}
				case 2 -> ACTIVE.add(new Beam(vec(b), vec(b), b.getInt(), b.getFloat()));
				case 3 -> ACTIVE.add(new Impact(vec(b), b.getFloat()));
				case 4 -> ACTIVE.add(new Clot(vec(b), vec(b), vec(b), b.getInt()));
				case 6 -> ACTIVE.add(new Nature.Briar(vec(b), b.getFloat(), b.getInt(), b.getInt()));
				case 7 -> ACTIVE.add(new Nature.Caught(b.getInt(), b.getInt()));
				case 8 -> ACTIVE.add(new Nature.Frost(vec(b), b.getFloat(), b.getInt(), b.getInt(), b.get() != 0));
				case 9 -> { Effect e = Fire.infernal(b.getInt(), b.getFloat()); if (e != null) ACTIVE.add(e); }
				case 10 -> ACTIVE.add(new Fire.Shot(vec(b), vec(b)));
				case 12 -> ACTIVE.add(new Nature.Chill(b.getInt(), b.getInt()));
				case 13 -> ACTIVE.add(new SkyFx.Bolt(vec(b), vec(b), b.get()));
				case 14 -> ACTIVE.add(new SkyFx.Arc(vec(b), vec(b)));
				case 15 -> { Effect e = SkyFx.zeus(b.getInt(), b.getInt()); if (e != null) ACTIVE.add(e); }
				case 16 -> ACTIVE.add(new SkyFx.Shock(vec(b), b.get() != 0));
				case 17 -> ACTIVE.add(new SkyFx.Dash(vec(b), vec(b)));
				case 18 -> { Effect e = SkyFx.storm(b.getInt(), vec(b), b.getFloat(), b.getFloat(), b.getInt(), b.getInt()); if (e != null) ACTIVE.add(e); }
				case 19 -> { Effect e = SkyFx.seraph(b.getInt(), b.get()); if (e != null) ACTIVE.add(e); }
				case 20 -> ACTIVE.add(new SkyFx.Feathers(vec(b), b.get()));
				case 21 -> ACTIVE.add(new Blood.Sanguine(b.getInt(), b.getInt()));
				case 22 -> ACTIVE.add(new Blood.Drain(b.getInt(), b.getInt(), b.getInt()));
				case 23 -> ACTIVE.add(new Blood.Bite(b.getInt()));
				case 24 -> { Effect e = Blood.scarlet(b.getInt(), b.get() != 0); if (e != null) ACTIVE.add(e); }
				case 25 -> ACTIVE.add(new Blood.Blink(vec(b), vec(b)));
				case 26 -> ACTIVE.add(new Blood.Burst(vec(b), b.getFloat()));
				case 27 -> ACTIVE.add(new Blood.Bloodflow(vec(b), b.getFloat(), b.getInt(), b.getInt()));
				case 28 -> ACTIVE.add(new Blood.Curse(b.getInt(), b.getInt()));
				case 31 -> ACTIVE.add(new Cuts.Lacerate(b.getInt(), b.getInt(), b.get() != 0));
				case 32 -> ACTIVE.add(new Cuts.Cut(b.getInt(), b.getInt(), b.get() != 0));
				case 33 -> ACTIVE.add(new Cuts.Bleed(b.getInt()));
				case 34 -> ACTIVE.add(new Cuts.Vendetta(b.getInt(), b.getInt()));
				case 35 -> ACTIVE.add(new Cuts.Field(vec(b), b.getFloat(), b.getInt(), b.getInt()));
				case 36 -> ACTIVE.add(new Cuts.Sealed(b.getInt(), b.getInt()));
				case 37 -> { Effect e = Cuts.lifeblood(b.getInt(), b.get() != 0); if (e != null) ACTIVE.add(e); }
				case 38 -> ACTIVE.add(new WrathFx.Spin(b.getInt(), b.getInt()));
				case 39 -> ACTIVE.add(new WrathFx.Strike(vec(b), b.getFloat(), b.getFloat(), b.getFloat(), b.get()));
				case 40 -> ACTIVE.add(new WrathFx.Mirror(b.getInt(), b.getInt(), b.getInt(), b.getInt()));
				case 41 -> { if (Minecraft.getInstance().level != null) WrathFx.reflect(Minecraft.getInstance().level, b.getInt(), b.getInt()); }
				case 42 -> { WrathFx.Scale sc = new WrathFx.Scale(b.getInt(), vec(b), b.getFloat(), b.getFloat()); WrathFx.SCALES.add(sc); ACTIVE.add(sc); }
				case 43 -> { if (Minecraft.getInstance().level != null) WrathFx.scaleFire(Minecraft.getInstance().level, b.getInt(), vec(b)); }
				case 44 -> WrathFx.scaleClear(b.getInt());
				case 45 -> ACTIVE.add(new WrathFx.Spite(b.getInt(), b.getInt(), false));
				case 46 -> ACTIVE.add(new WrathFx.Spite(b.getInt(), b.getInt(), true));
				case 47 -> ACTIVE.add(new WrathFx.Ichor(b.getInt(), vec(b), vec(b), vec(b)));
				case 48 -> ACTIVE.add(new WrathFx.IchorMark(b.getInt(), b.getInt()));
				case 49 -> ACTIVE.add(new WrathFx.River(vec(b), b.get(), b.getInt()));
				case 50 -> ACTIVE.add(new WrathFx.RiverMark(b.getInt(), b.get(), b.getInt()));
				case 51 -> { if (Minecraft.getInstance().level != null) WrathFx.onslaught(Minecraft.getInstance().level, b.getInt()); }
				case 52 -> { Effect e = CorruptFx.shot(b.getInt(), vec(b)); if (e != null) ACTIVE.add(e); }
				case 53 -> { if (Minecraft.getInstance().level != null) ACTIVE.add(new CorruptFx.Pool(Minecraft.getInstance().level, vec(b), b.getFloat(), b.getInt())); }
				case 54 -> ACTIVE.add(new CorruptFx.Corrode(b.getInt(), b.getInt()));
				case 11 -> { Effect e = Fire.jets(b.getInt(), b.getInt()); if (e != null) ACTIVE.add(e); }
				default -> {}
			}
		} catch (RuntimeException ignored) {
			// a malformed or newer packet: just skip it
		}
	}

	/** draws every running effect that has a shader part (called each frame by {@link Shade}) */
	static void drawShaded(Shade.Batch b, float pt, ClientLevel level) {
		for (Effect e : ACTIVE) {
			if (!(e instanceof Shade.Shaded s)) continue;
			try {
				s.draw(b, pt, level);
			} catch (RuntimeException ignored) {}
		}
	}

	/** the top of the ground under a point (looks a few blocks down), or the point itself */
	static Vec3 ground(ClientLevel level, Vec3 at) {
		BlockPos p = BlockPos.containing(at.x, at.y + 0.5, at.z);
		// starting inside a block (a shot that hit the ground): climb out of it first, so this finds its top
		for (int i = 0; i < 3 && !level.getBlockState(p).getCollisionShape(level, p).isEmpty()
				&& !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty(); i++) p = p.above();
		for (int i = 0; i < 8; i++) {
			BlockState st = level.getBlockState(p);
			if (!st.getCollisionShape(level, p).isEmpty()) return new Vec3(at.x, p.getY() + st.getCollisionShape(level, p).max(net.minecraft.core.Direction.Axis.Y), at.z);
			p = p.below();
		}
		return at;
	}

	/** start an effect from inside another effect's tick (it runs from the next tick) */
	static void later(Effect e) { ACTIVE_NEXT.add(e); }

	static Vec3 vec(ByteBuffer b) { return new Vec3(b.getDouble(), b.getDouble(), b.getDouble()); }

	public static void tick(Minecraft mc) {
		if (mc.level == null) {
			ACTIVE.clear();
			ACTIVE_NEXT.clear();
			HOLDS.clear();
			Fire.clear();
			SkyFx.clear();
			Blood.clear();
			Cuts.clear();
			WrathFx.clear();
			CorruptFx.clear();
			return;
		}
		if (mc.isPaused()) return;
		Shade.tick();
		ACTIVE.addAll(ACTIVE_NEXT);
		ACTIVE_NEXT.clear();
		ACTIVE.removeIf(e -> {
			try {
				return !e.tick(mc.level);
			} catch (RuntimeException ex) {
				return true;
			}
		});
	}

	// ------------------------------------------------------------------ helpers

	static ThreadLocalRandom rnd() { return ThreadLocalRandom.current(); }

	static double r(double a, double b) { return a + rnd().nextDouble() * (b - a); }

	static FxParticle p(String sprite, Vec3 at, Vec3 v) { return FxParticle.spawn(sprite, at.x, at.y, at.z, v.x, v.y, v.z); }

	static FxParticle p(String sprite, Vec3 at) { return p(sprite, at, Vec3.ZERO); }

	/** shakes the screen of the local player by how close they are */
	static void shakeNear(Vec3 at, float strength, double range) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		double d = mc.player.position().distanceTo(at);
		if (d > range) return;
		ScreenFx.addShake(strength * (float) (1 - d / range));
	}

	static void sound(ClientLevel level, Vec3 at, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
		level.playLocalSound(at.x, at.y, at.z, s, SoundSource.PLAYERS, vol, pitch, false);
	}

	/** a unit vector at right angles to d */
	static Vec3 side(Vec3 d) {
		Vec3 s = d.cross(new Vec3(0, 1, 0));
		if (s.lengthSqr() < 1e-4) s = d.cross(new Vec3(1, 0, 0));
		return s.normalize();
	}

	static void bloodSplash(ClientLevel level, Vec3 at, int n, double speed) {
		for (int i = 0; i < n; i++) {
			Vec3 v = new Vec3(r(-1, 1), r(0.2, 1.3), r(-1, 1)).normalize().scale(r(0.15, speed));
			FxParticle d = p("drop", at, v);
			if (d == null) return;
			float dark = (float) r(0.45, 0.8);
			d.color(dark, 0f, 0.02f).size((float) r(0.08, 0.17), 0.05f).fade(1f, 0.7f).life((int) r(30, 60)).gravity(0.9f).drag(0.96f).physics(true).unlit();
		}
	}

	static void ring(Vec3 c, double radius, int n, float size, float red, float green, float blue, int life, double outSpeed) {
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2 * i / n;
			Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
			FxParticle q = p("glow", c.add(dir.scale(radius)), dir.scale(outSpeed));
			if (q != null) q.color(red, green, blue).size(size, size * 0.4f).fade(0.9f, 0f).life(life).drag(0.86f);
		}
	}

	static void debris(ClientLevel level, Vec3 at, int n) {
		BlockPos pos = BlockPos.containing(at.x, at.y - 0.3, at.z);
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) return;
		for (int i = 0; i < n; i++)
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x + r(-1, 1), at.y + 0.1, at.z + r(-1, 1), r(-0.3, 0.3), r(0.2, 0.7), r(-0.3, 0.3));
	}

	// ------------------------------------------------------------------ 1: Crimson Ray charge

	/** blood is torn out of the ground and the air and spirals into a glowing orb in front of the caster */
	static final class Charge implements Effect, Shade.Shaded {
		final int caster, ticks;
		float power;
		/** how charged and how big the orb is this tick (for the shader orb) */
		float curF, curS;
		int age, nextBeat;
		/** hold = the clicking phase: follows pct and ends when the clicks stop */
		boolean hold, done, ready;
		float pct;
		int idle;

		Charge(int caster, int ticks, float power) {
			this.caster = caster;
			this.ticks = Math.max(1, ticks);
			this.power = Math.max(0.05f, Math.min(1.5f, power));
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(caster);
			if (done || e == null) return false;
			float f;
			Vec3 look = e.getLookAngle();
			Vec3 orb = e.getEyePosition().add(look.scale(1.1)).add(0, -0.25, 0);
			if (hold) {
				// no click for a while: the ray was cancelled, the blood falls apart
				if (++idle > 12) {
					HOLDS.remove(caster);
					for (int i = 0; i < 12; i++) {
						FxParticle sm = p("smoke", orb, new Vec3(r(-0.05, 0.05), r(0, 0.05), r(-0.05, 0.05)));
						if (sm != null) sm.color(0.3f, 0f, 0.02f).size(0.3f, 0.9f).fade(0.6f, 0f).life((int) r(15, 25)).unlit();
					}
					bloodSplash(level, orb, 12, 0.2);
					return false;
				}
				f = pct;
				power = 0.35f + 0.85f * pct;
				// fully charged: a pulse of light rolls out every half second
				if (pct >= 1f) {
					if (!ready) {
						ready = true;
						FxParticle fl = p("core", orb);
						if (fl != null) fl.color(1f, 0.95f, 0.95f).size(1.6f, 0.2f).life(5);
						ring(e.position().add(0, 0.15, 0), 0.6, 40, 0.55f, 1f, 0.1f, 0.1f, 8, 0.4);
						Minecraft mcr = Minecraft.getInstance();
						if (mcr.player != null && mcr.player.getId() == caster) ScreenFx.flash(0.4f);
					}
					if (age % 10 == 0) {
						ring(e.position().add(0, 0.15, 0), 0.6, 32, 0.45f, 1f, 0.05f, 0.05f, 6, 0.32);
						FxParticle pr = p("ring", orb);
						if (pr != null) pr.color(1f, 0.15f, 0.15f).size(0.4f, 2.4f).fade(0.8f, 0f).life(8);
					}
				}
			} else {
				if (age > ticks) return false;
				// the release: the orb is already charged, it only gets more violent before it fires
				f = 0.6f + 0.4f * age / ticks;
			}

			// the orb itself is a shader (see draw); sparks crackle round it
			float s = 0.25f + 0.55f * f * (0.6f + power);
			curF = f;
			curS = s;
			for (int i = 0; i < 2; i++) {
				Vec3 off = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(s * 1.8);
				FxParticle sp = p("spark", orb.add(off), off.scale(-0.18));
				if (sp != null) sp.color(1f, 0.3f, 0.3f).size(0.12f, 0.02f).life(5);
			}

			// blood pulled in: droplets rise out of the ground and spiral into the orb
			int streams = 2 + (int) (5 * power * (0.4 + f));
			for (int i = 0; i < streams; i++) {
				double a = r(0, Math.PI * 2), rad = r(3, 6.5);
				Vec3 from = new Vec3(e.getX() + Math.cos(a) * rad, e.getY() + r(-0.2, 1.6), e.getZ() + Math.sin(a) * rad);
				int life = (int) r(10, 16);
				Vec3 to = orb.subtract(from);
				Vec3 swirl = side(to).scale(r(0.06, 0.14));
				FxParticle d = p("drop", from, to.scale(1.0 / life).add(swirl));
				if (d != null) d.color((float) r(0.55, 0.9), 0f, 0.03f).size(0.16f, 0.05f).fade(0.95f, 0.6f).life(life);
				FxParticle t = p("glow", from, to.scale(1.0 / life));
				if (t != null) t.color(0.5f, 0f, 0.02f).size(0.35f, 0.08f).fade(0.4f, 0f).life(life);
			}

			// a ring of red light tightening around the caster's feet
			if (age % 2 == 0) ring(e.position().add(0, 0.12, 0), 0.6 + 3.2 * (1 - f), 28, 0.35f, 0.85f, 0f, 0.05f, 3, 0);

			// a heartbeat that speeds up as the ray charges
			if (age >= nextBeat) {
				sound(level, orb, SoundEvents.WARDEN_HEARTBEAT, 0.5f + 0.7f * f, 0.8f + 0.6f * f);
				nextBeat = age + Math.max(3, 14 - (int) (11 * f));
			}

			// the caster's screen bleeds red at the edges
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && mc.player.getId() == caster) {
				ScreenFx.holdVignette(0.2f + 0.55f * f);
				if (f > 0.7f) ScreenFx.addShake(0.15f * f);
			}
			age++;
			return true;
		}

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			Entity e = level.getEntity(caster);
			if (e == null || done || curS <= 0) return;
			Vec3 look = e.getViewVector(pt);
			Vec3 orb = e.getEyePosition(pt).add(look.scale(1.1)).add(0, -0.25, 0);
			double t = age + pt;
			// a swirling sphere of blood in a halo of red light, a starburst once it's full
			b.billboard(Shade.Kind.GLOW, orb, curS * 7, 0, 0, Shade.argb(Shade.BLOOD, 0.55 + 0.35 * curF));
			b.billboard(Shade.Kind.ORB, orb, curS * 2.6, t * 0.03, caster % 700, Shade.argb(Shade.BLOOD, 0.55 + 0.45 * curF));
			if (curF > 0.95f || ready) b.billboard(Shade.Kind.GLOW, orb, curS * 10, t * 0.02, 1, Shade.argb(0xFF4040, 0.7 + 0.3 * Math.sin(t * 0.4)));
			// a circle of runes under them, drawing in as it charges
			Vec3 feet = e.getPosition(pt).add(0, 0.05, 0);
			b.flat(Shade.Kind.SIGIL, feet, 1.2 + 2.6 * (1 - curF), t * 0.01, 0, Shade.argb(Shade.BLOOD, 0.35 + 0.6 * curF));
		}
	}

	// ------------------------------------------------------------------ 2: Crimson Ray beam

	/** a solid beam: a white-hot core inside red light, blood spiralling round it, embers and smoke left behind */
	static final class Beam implements Effect, Shade.Shaded {
		final Vec3 start, end, dir;
		final double len;
		final int ticks;
		final float power;
		int age;
		boolean hit;

		Beam(Vec3 start, Vec3 end, int ticks, float power) {
			this.start = start;
			this.end = end;
			Vec3 d = end.subtract(start);
			this.len = d.length();
			this.dir = len < 1e-4 ? new Vec3(0, 0, 1) : d.scale(1 / len);
			this.ticks = Math.max(4, ticks);
			this.power = Math.max(0.05f, Math.min(1.5f, power));
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age > ticks) return false;
			if (age == 0) open(level);
			double reach = Math.min(len, (age + 1) * 10.0);
			if (!hit && reach >= len) {
				hit = true;
				ACTIVE_NEXT.add(new Impact(end, power));
			}
			// the beam thins out over its last 8 ticks
			float fade = Math.min(1f, (ticks - age) / 8f);
			float w = (0.6f + 0.9f * power) * fade;
			Vec3 side = side(dir), up = dir.cross(side).normalize();
			curW = w;
			curReach = reach;
			for (double t = 0; t <= reach; t += 0.32) {
				Vec3 at = start.add(dir.scale(t));
				// three strands of blood twisting round the core
				for (int k = 0; k < 3; k++) {
					double a = Math.toRadians(age * 38 + t * 32 + k * 120);
					double rad = (0.35 + 0.35 * power) * fade;
					Vec3 o = side.scale(Math.cos(a) * rad).add(up.scale(Math.sin(a) * rad));
					FxParticle sp = p("spark", at.add(o), o.scale(0.05));
					if (sp != null) sp.color(1f, 0.15f, 0.12f).size(0.16f * w + 0.05f, 0.02f).life(4);
				}
				// embers and blood mist drifting off it
				if (rnd().nextFloat() < 0.08f * (0.5f + power)) {
					FxParticle em = p("spark", at, new Vec3(r(-0.05, 0.05), r(0.01, 0.08), r(-0.05, 0.05)));
					if (em != null) em.color(1f, (float) r(0.1, 0.35), 0.05f).size(0.1f, 0f).life((int) r(15, 30)).gravity(-0.05f).drag(0.94f);
				}
				if (rnd().nextFloat() < 0.03f) {
					FxParticle sm = p("smoke", at, new Vec3(0, 0.02, 0));
					if (sm != null) sm.color(0.25f, 0.01f, 0.02f).size(0.5f, 1.4f).fade(0.5f, 0f).life((int) r(30, 50)).unlit();
				}
			}
			if (age % 4 == 0) ring(start.add(dir.scale(0.6)), 0.4, 14, 0.4f * w, 1f, 0.15f, 0.15f, 4, 0.25);
			age++;
			return true;
		}

		float curW;
		double curReach;

		@Override
		public void draw(Shade.Batch b, float pt, ClientLevel level) {
			if (curReach <= 0) return;
			double reach = Math.min(len, curReach + pt * 10);
			Vec3 end = start.add(dir.scale(reach));
			int lp = (int) Math.min(4000, reach * 10);
			// a wide bloom, the beam itself and a thin white-hot core, all flowing
			b.beam(Shade.Kind.BEAM, start, end, curW * 4.2, lp, Shade.argb(0xB00010, 0.35));
			b.beam(Shade.Kind.BEAM, start, end, curW * 1.7, lp, Shade.argb(Shade.BLOOD, 1));
			b.beam(Shade.Kind.BEAM, start, end, curW * 0.6, lp, Shade.argb(0xFF8070, 0.9));
			b.billboard(Shade.Kind.GLOW, start, curW * 5, 0, 1, Shade.argb(Shade.BLOOD, 0.9));
			if (hit) b.billboard(Shade.Kind.GLOW, this.end, curW * 6, (age + pt) * 0.05, 1, Shade.argb(Shade.BLOOD, 0.8));
		}

		/** the moment it fires: a blinding flash at the hand, recoil, red edges for everyone near */
		void open(ClientLevel level) {
			FxParticle f = p("core", start);
			if (f != null) f.color(1f, 0.95f, 0.95f).size(2.2f + 2f * power, 0.2f).life(6);
			FxParticle g = p("glow", start);
			if (g != null) g.color(1f, 0.05f, 0.05f).size(4f + 3f * power, 1f).fade(0.8f, 0f).life(8);
			FxParticle ringP = p("ring", start);
			if (ringP != null) ringP.color(1f, 0.2f, 0.2f).size(0.5f, 5f + 3f * power).fade(0.9f, 0f).life(8);
			shakeNear(start, 0.8f + 1.4f * power, 40);
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && mc.player.position().distanceTo(start) < 40) ScreenFx.flash(0.35f + 0.4f * power);
		}
	}

	// ------------------------------------------------------------------ 3: impact

	/** where the beam lands: flash, a shockwave rippling over the ground, blood, debris and smoke */
	static final class Impact implements Effect {
		final Vec3 at;
		final float power;
		int age;

		Impact(Vec3 at, float power) {
			this.at = at;
			this.power = Math.max(0.05f, Math.min(1.5f, power));
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				FxParticle f = p("core", at);
				if (f != null) f.color(1f, 0.95f, 0.9f).size(2.5f + 3f * power, 0.3f).life(5);
				FxParticle g = p("glow", at);
				if (g != null) g.color(1f, 0.04f, 0.04f).size(5f + 4f * power, 2f).fade(0.85f, 0f).life(10);
				bloodSplash(level, at, 30 + (int) (60 * power), 0.5 + 0.5 * power);
				debris(level, at, 10 + (int) (20 * power));
				for (int i = 0; i < 14 + 16 * power; i++) {
					FxParticle sm = p("smoke", at.add(r(-1, 1), r(0, 1), r(-1, 1)), new Vec3(r(-0.04, 0.04), r(0.02, 0.08), r(-0.04, 0.04)));
					if (sm != null) sm.color(0.22f, 0.01f, 0.02f).size(0.8f, 2.2f).fade(0.6f, 0f).life((int) r(35, 60)).unlit();
				}
				shakeNear(at, 1.2f + 1.6f * power, 30);
				sound(level, at, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.6f + 0.4f * power, 0.6f);
				// shader: a blinding flash, a shockwave over the ground and a pool of blood left behind
				Vec3 gr = ground(level, at);
				Shade.flash(at, 5 + 5 * power, Shade.BLOOD, 10);
				Shade.shock(gr, 4 + 6 * power, 14, Shade.BLOOD, 70);
				Shade.shock(gr, 2.5 + 4 * power, 20, 0xFF6050, 30);
				Shade.pool(gr, 1.6 + 1.6 * power, 160);
			}
			// the shockwave ripples out over 10 ticks
			if (age < 10) {
				double rad = 0.6 + age * (0.9 + 0.9 * power);
				ring(at.add(0, 0.15, 0), rad, 36 + (int) (rad * 6), 0.55f, 1f, 0.08f, 0.08f, 3, 0.05);
				if (age % 2 == 0) ring(at.add(0, 0.15, 0), rad * 0.85, 24, 0.9f, 0.35f, 0f, 0.02f, 4, 0.02);
			}
			age++;
			return age < 12;
		}
	}

	// ------------------------------------------------------------------ 4: blood clot

	/** a clot of blood flies along a curve, dripping, then bursts in a spray of blood and spikes */
	static final class Clot implements Effect, Shade.Shaded {
		final Vec3 a, b, c;
		final int ticks;
		int age;

		Clot(Vec3 a, Vec3 b, Vec3 c, int ticks) {
			this.a = a;
			this.b = b;
			this.c = c;
			this.ticks = Math.max(1, ticks);
		}

		/** the same quadratic curve the plugin uses: start a, end b, control c */
		Vec3 at(double t) {
			double u = 1 - t;
			return a.scale(u * u).add(c.scale(2 * u * t)).add(b.scale(t * t));
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age < ticks) {
				Vec3 pos = at((double) (age + 1) / ticks), prev = at((double) age / ticks);
				Vec3 vel = pos.subtract(prev);
				// fill the gap since last tick so the trail is solid
				for (int i = 0; i < 4; i++) {
					Vec3 q = prev.add(vel.scale(i / 4.0));
					FxParticle t = p("glow", q);
					if (t != null) t.color(0.55f, 0f, 0.03f).size(0.55f, 0.1f).fade(0.6f, 0f).life(8);
				}
				for (int k = 0; k < 3; k++) {
					double ang = Math.toRadians(age * 50 + k * 120);
					Vec3 o = side(vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize()).scale(Math.cos(ang) * 0.35).add(0, Math.sin(ang) * 0.35, 0);
					FxParticle sp = p("spark", pos.add(o));
					if (sp != null) sp.color(1f, 0.25f, 0.2f).size(0.12f, 0.02f).life(3);
				}
				if (rnd().nextFloat() < 0.6f) {
					FxParticle drip = p("drop", pos, new Vec3(r(-0.02, 0.02), 0, r(-0.02, 0.02)));
					if (drip != null) drip.color(0.6f, 0f, 0.02f).size(0.11f, 0.06f).life(30).gravity(0.8f).physics(true).unlit();
				}
				age++;
				return true;
			}
			burst(level, b);
			return false;
		}

		@Override
		public void draw(Shade.Batch bt, float pt, ClientLevel level) {
			if (age >= ticks) return;
			Vec3 pos = at(Math.min(1, (age + pt) / ticks));
			double t = age + pt;
			bt.billboard(Shade.Kind.GLOW, pos, 2.6, 0, 0, Shade.argb(Shade.BLOOD, 0.75));
			bt.billboard(Shade.Kind.ORB, pos, 0.95, t * 0.08, (int) (a.x * 7 + a.z * 3) & 511, Shade.argb(Shade.BLOOD, 0.9));
			// a short smear of light behind it
			Vec3 back = at(Math.max(0, (age + pt - 2.5) / ticks));
			bt.beam(Shade.Kind.BEAM, back, pos, 0.5, (int) (back.distanceTo(pos) * 10), Shade.argb(Shade.BLOOD, 0.8));
		}

		void burst(ClientLevel level, Vec3 at) {
			FxParticle f = p("core", at);
			if (f != null) f.color(1f, 0.85f, 0.85f).size(1.8f, 0.2f).life(5);
			FxParticle g = p("glow", at);
			if (g != null) g.color(0.95f, 0f, 0.05f).size(4.5f, 1.5f).fade(0.85f, 0f).life(9);
			FxParticle ringP = p("ring", at);
			if (ringP != null) ringP.color(1f, 0.1f, 0.12f).size(0.6f, 6f).fade(0.9f, 0f).life(9);
			// a shell of blood blown outwards
			for (int i = 0; i < 70; i++) {
				Vec3 v = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(0.25, 0.7));
				FxParticle s = p("glow", at, v);
				if (s != null) s.color((float) r(0.5, 1), 0f, 0.04f).size(0.45f, 0.05f).fade(0.8f, 0f).life((int) r(8, 14)).drag(0.82f);
			}
			// spikes of blood shooting out in every direction
			for (int k = 0; k < 10; k++) {
				Vec3 d = new Vec3(r(-1, 1), r(-0.4, 1), r(-1, 1)).normalize();
				for (int j = 1; j <= 7; j++) {
					FxParticle sp = p("spark", at.add(d.scale(j * 0.28)), d.scale(0.35));
					if (sp != null) sp.color(1f, 0.08f, 0.08f).size(0.25f - j * 0.025f, 0.02f).life(5 + j).drag(0.8f);
				}
			}
			bloodSplash(level, at, 45, 0.7);
			for (int i = 0; i < 12; i++) {
				FxParticle sm = p("smoke", at.add(r(-0.6, 0.6), r(-0.3, 0.6), r(-0.6, 0.6)), new Vec3(r(-0.03, 0.03), r(0.01, 0.05), r(-0.03, 0.03)));
				if (sm != null) sm.color(0.3f, 0f, 0.02f).size(0.7f, 1.8f).fade(0.65f, 0f).life((int) r(30, 50)).unlit();
			}
			ring(at, 0.5, 30, 0.5f, 1f, 0.05f, 0.05f, 6, 0.45);
			shakeNear(at, 0.9f, 16);
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && mc.player.position().distanceTo(at) < 6) ScreenFx.flash(0.35f);
			sound(level, at, SoundEvents.WARDEN_ATTACK_IMPACT, 0.9f, 0.7f);
			// shader: a shell of light bursting outwards, a flash, and blood on the ground
			Shade.bill(Shade.Kind.RING, at, 10, Shade.BLOOD).size(0.6, 6.5).alpha(1, 0).param(90).start();
			Shade.flash(at, 4.5, Shade.BLOOD, 8);
			Vec3 gr = ground(level, at);
			if (gr.distanceTo(at) < 4) {
				Shade.shock(gr, 4.5, 12, Shade.BLOOD, 60);
				Shade.pool(gr, 1.8, 140);
			}
		}
	}
}
