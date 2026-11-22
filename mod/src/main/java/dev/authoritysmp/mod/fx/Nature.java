package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static dev.authoritysmp.mod.fx.Effects.*;

/**
 * Briar Prison and Frost Ring. The plugin grows the vines and the ice itself (real 3D block shapes everyone sees);
 * the mod adds the light: glow, motes, petals, snowfall, mist, shockwaves and the screen tint.
 */
final class Nature {
	private Nature() {}

	/** height of the top of the ground under (x, z), searching down from y + 3 */
	static double groundY(ClientLevel level, double x, double y, double z) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int top = (int) Math.floor(y) + 3;
		for (int by = top; by > top - 12; by--) {
			pos.set((int) Math.floor(x), by, (int) Math.floor(z));
			BlockState s = level.getBlockState(pos);
			if (!s.isAir() && !s.getCollisionShape(level, pos).isEmpty()) return by + s.getCollisionShape(level, pos).max(net.minecraft.core.Direction.Axis.Y);
		}
		return y;
	}

	static boolean isLocal(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && e == mc.player;
	}

	// ------------------------------------------------------------------ 6: Briar Prison

	static final class Briar implements Effects.Effect {
		final Vec3 c;
		final float radius;
		final int life, grow;
		final double[] gy = new double[32];
		int age;

		Briar(Vec3 c, float radius, int life, int grow) {
			this.c = c;
			this.radius = radius;
			this.life = Math.max(1, life);
			this.grow = grow;
		}

		Vec3 wall(int i, double up) {
			double a = Math.PI * 2 * i / gy.length;
			return new Vec3(c.x + Math.cos(a) * radius, gy[i] + up, c.z + Math.sin(a) * radius);
		}

		Vec3 wallAt(double a, double up) {
			int i = Math.floorMod((int) Math.round(a / (Math.PI * 2) * gy.length), gy.length);
			double x = c.x + Math.cos(a) * radius, z = c.z + Math.sin(a) * radius;
			return new Vec3(x, gy[i] + up, z);
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (age == 0) {
				for (int i = 0; i < gy.length; i++) {
					double a = Math.PI * 2 * i / gy.length;
					gy[i] = groundY(level, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius);
				}
				shakeNear(c, 0.9f, 14);
				debris(level, c, 18);
			}
			boolean dying = age >= life - 20;
			// cracks of green light shoot out along the ground to the wall
			if (age <= 8) {
				for (int sp = 0; sp < 8; sp++) {
					double a = sp * Math.PI / 4 + 0.2, d = radius * age / 8.0;
					Vec3 at = new Vec3(c.x + Math.cos(a) * d, c.y + 0.1, c.z + Math.sin(a) * d);
					FxParticle q = p("spark", at, new Vec3(0, r(0.02, 0.08), 0));
					if (q != null) q.color(0.5f, 1f, 0.35f).size(0.3f, 0f).fade(1f, 0f).life(14);
					if (age % 2 == 0) debris(level, at, 2);
				}
			}
			// each part of the wall bursts out of the ground (same timing as the plugin's vines)
			for (int m = 0; m < 16; m++) {
				int t0 = 4 + Math.floorMod(m * 5, 16);
				if (age != t0) continue;
				double a = Math.toRadians(6 + m * 22.5);
				Vec3 b = wallAt(a, 0.1);
				debris(level, b, 8);
				for (int j = 0; j < 14; j++) {
					Vec3 v = new Vec3(r(-0.12, 0.12), r(0.15, 0.4), r(-0.12, 0.12));
					FxParticle q = p(j % 3 == 0 ? "spark" : "glow", b, v);
					if (q == null) continue;
					if (j % 3 == 0) q.color(1f, 0.15f, 0.2f).size(0.18f, 0f).fade(1f, 0f).life(16).gravity(0.5f);
					else q.color(0.3f, (float) r(0.7, 1f), 0.25f).size(0.24f, 0f).fade(0.9f, 0f).life((int) r(14, 24)).gravity(0.4f).drag(0.93f);
				}
				FxParticle flash = p("core", b.add(0, 0.6, 0));
				if (flash != null) flash.color(0.55f, 1f, 0.45f).size(1.4f, 0.2f).fade(0.7f, 0f).life(6);
				shakeNear(b, 0.25f, 8);
			}
			// once sealed, pulses of light run up the wall
			if (age > grow && !dying && (age - grow) % 24 < 10) {
				double up = ((age - grow) % 24) * 0.19;
				for (int i = 0; i < 40; i++) {
					Vec3 at = wallAt(Math.PI * 2 * i / 40 + age * 0.03, up);
					FxParticle q = p("glow", at);
					if (q != null) q.color(0.4f, 1f, 0.45f).size(0.18f, 0f).fade(0.6f, 0f).life(8);
				}
			}
			// pollen drifting inside
			if (!dying && age % 2 == 0) {
				double a = r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * radius;
				FxParticle q = p("glow", new Vec3(c.x + Math.cos(a) * d, c.y + r(0.3, 2.5), c.z + Math.sin(a) * d), new Vec3(r(-0.01, 0.01), 0.01, r(-0.01, 0.01)));
				if (q != null) q.color(1f, 0.95f, 0.55f).size(0.07f, 0f).fade(0.9f, 0f).life(40);
			}
			// green ripple running out to the wall
			if (age <= 12) {
				double rr = radius * age / 12.0;
				Vec3 rc = new Vec3(c.x, c.y + 0.15, c.z);
				ring(rc, rr, 28 + age * 3, 0.32f, 0.25f, 0.85f, 0.3f, 10, 0.02);
				if (age % 3 == 0) ring(rc, rr, 14, 0.2f, 0.55f, 0.35f, 0.15f, 14, 0.01);
			}
			// soft green light hanging on the wall
			if (!dying) {
				for (int j = 0; j < 5; j++) {
					Vec3 at = wallAt(r(0, Math.PI * 2), r(0.1, 2.3));
					FxParticle q = p("glow", at, new Vec3(r(-0.01, 0.01), r(0.01, 0.03), r(-0.01, 0.01)));
					if (q != null) q.color(0.3f, (float) r(0.75, 1f), 0.3f).size((float) r(0.1, 0.22), 0f).fade(0.7f, 0f).life((int) r(20, 40));
				}
				if (age % 3 == 0) {
					Vec3 at = wallAt(r(0, Math.PI * 2), r(0.8, 2.0));
					FxParticle q = p("spark", at);
					if (q != null) q.color(1f, 0.12f, 0.22f).size(0.16f, 0f).fade(1f, 0f).life(12);
				}
				if (age % 2 == 0) {
					Vec3 at = wallAt(r(0, Math.PI * 2), r(1.6, 2.4));
					level.addParticle(ParticleTypes.CHERRY_LEAVES, at.x, at.y, at.z, 0, 0, 0);
				}
			}
			// sealed: a low green flare along the foot of the wall (the canes' tops vary, so no band up there)
			if (age == grow) {
				for (int i = 0; i < gy.length * 2; i++) {
					double a = Math.PI * 2 * i / (gy.length * 2);
					Vec3 at = wallAt(a, 0.15);
					FxParticle q = p("glow", at, new Vec3(0, 0.03, 0));
					if (q != null) q.color(0.4f, 1f, 0.4f).size(0.3f, 0f).fade(0.8f, 0f).life(16);
				}
				shakeNear(c, 0.5f, 10);
			}
			// withering: brown dust and leaves falling off
			if (dying) {
				for (int j = 0; j < 4; j++) {
					Vec3 at = wallAt(r(0, Math.PI * 2), r(0.2, 2.2));
					FxParticle q = p("smoke", at, new Vec3(0, r(0.01, 0.03), 0));
					if (q != null) q.color(0.42f, 0.3f, 0.16f).size(0.25f, 0.6f).fade(0.5f, 0f).life((int) r(18, 30)).unlit();
					if (j % 2 == 0) level.addParticle(ParticleTypes.CHERRY_LEAVES, at.x, at.y, at.z, 0, 0, 0);
				}
			}
			if (age >= life) {
				for (int i = 0; i < gy.length; i++) {
					Vec3 at = wall(i, r(0.4, 1.8));
					Vec3 out = new Vec3(at.x - c.x, 0, at.z - c.z).normalize();
					for (int j = 0; j < 3; j++) {
						FxParticle q = p("glow", at, out.scale(r(0.05, 0.2)).add(0, r(0.02, 0.15), 0));
						if (q != null) q.color(0.45f, 0.65f, 0.2f).size(0.2f, 0f).fade(0.9f, 0f).life((int) r(12, 24)).gravity(0.3f);
					}
					level.addParticle(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 0.5, at.z, 0, 0, 0);
				}
				return false;
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 7: caught by briars

	static final class Caught implements Effects.Effect {
		final int id, ticks;
		int age;

		Caught(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			Vec3 feet = e.position();
			double h = e.getBbHeight() + 0.2;
			if (age == 0) {
				ring(feet.add(0, 0.1, 0), 0.4, 24, 0.3f, 0.3f, 0.9f, 0.3f, 10, 0.12);
				debris(level, feet, 10);
				for (int j = 0; j < 16; j++) {
					Vec3 v = new Vec3(r(-1, 1), r(0.3, 1), r(-1, 1)).normalize().scale(r(0.1, 0.3));
					FxParticle q = p("spark", feet.add(0, h * 0.5, 0), v);
					if (q != null) q.color(1f, 0.12f, 0.2f).size(0.16f, 0f).fade(1f, 0f).life(14).gravity(0.4f);
				}
				if (isLocal(e)) {
					ScreenFx.flash(0.6f, 0x2C9A3C);
					ScreenFx.addShake(1.4f);
				}
			}
			for (int s = 0; s < 2; s++) {
				double a = age * 0.45 + s * Math.PI, y = (age * 0.12 + s * h * 0.5) % h;
				Vec3 at = feet.add(Math.cos(a) * 0.6, y, Math.sin(a) * 0.6);
				FxParticle q = p("glow", at, new Vec3(0, 0.01, 0));
				if (q != null) q.color(s == 0 ? 0.3f : 0.95f, s == 0 ? 0.95f : 0.15f, s == 0 ? 0.35f : 0.25f).size(0.16f, 0f).fade(0.9f, 0f).life(14);
			}
			if (age % 6 == 0) level.addParticle(ParticleTypes.CHERRY_LEAVES, feet.x + r(-0.4, 0.4), feet.y + h, feet.z + r(-0.4, 0.4), 0, 0, 0);
			if (isLocal(e)) ScreenFx.holdVignette(0.38f * Math.min(1f, (ticks - age) / 10f), 0x1F6E2A);
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 8: Frost Ring

	static final class Frost implements Effects.Effect {
		final Vec3 c;
		final float radius;
		final int total, thaw;
		final boolean enemy;
		int age, inside;

		Frost(Vec3 c, float radius, int total, int thaw, boolean enemy) {
			this.c = c;
			this.radius = radius;
			this.total = Math.max(1, total);
			this.thaw = thaw;
			this.enemy = enemy;
		}

		Vec3 inside(double minR, double up) {
			double a = r(0, Math.PI * 2), rr = Math.sqrt(r(minR / radius, 1)) * radius;
			return new Vec3(c.x + Math.cos(a) * rr, c.y + up, c.z + Math.sin(a) * rr);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Minecraft mc = Minecraft.getInstance();
			if (age == 0) {
				// the cast: a shockwave of frost and shards flung out
				ring(c.add(0, 0.2, 0), 0.6, 64, 0.45f, 0.75f, 0.92f, 1f, 14, 0.75);
				ring(c.add(0, 0.6, 0), 0.4, 40, 0.3f, 1f, 1f, 1f, 10, 0.6);
				for (int i = 0; i < 50; i++) {
					Vec3 v = new Vec3(r(-1, 1), r(0.2, 0.9), r(-1, 1)).normalize().scale(r(0.2, 0.7));
					FxParticle q = p("spark", c.add(0, 0.5, 0), v);
					if (q != null) q.color(0.75f, 0.92f, 1f).size((float) r(0.1, 0.2), 0f).fade(1f, 0.3f).life((int) r(15, 30)).gravity(0.6f).drag(0.94f).physics(true);
				}
				shakeNear(c, 1.2f, 14);
				if (mc.player != null && enemy && mc.player.position().distanceTo(c) < radius + 1) ScreenFx.flash(0.55f, 0x86D8FF);
			}
			boolean thawing = age >= thaw;
			// a frost wave spreads over the ground, with cracks of ice light shooting out to the rim
			if (age <= 9) {
				double rr = radius * age / 9.0;
				ring(c.add(0, 0.12, 0), rr, 30 + age * 5, 0.35f, 0.85f, 0.95f, 1f, 10, 0.03);
				for (int sp = 0; sp < 12; sp++) {
					double a = sp * Math.PI / 6 + 0.13;
					Vec3 at = new Vec3(c.x + Math.cos(a) * rr, c.y + 0.1, c.z + Math.sin(a) * rr);
					FxParticle q = p("spark", at, new Vec3(0, r(0.02, 0.06), 0));
					if (q != null) q.color(0.7f, 0.95f, 1f).size(0.3f, 0f).fade(1f, 0f).life(16);
				}
			}
			if (!thawing) {
				// a blizzard swirling round inside the ring
				for (int i = 0; i < 10; i++) {
					double a = r(0, Math.PI * 2), rr = r(1, radius);
					Vec3 at = new Vec3(c.x + Math.cos(a) * rr, c.y + r(0.2, 4), c.z + Math.sin(a) * rr);
					Vec3 tan = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(r(0.25, 0.45)).add(Math.cos(a) * -0.03, r(-0.03, 0.01), Math.sin(a) * -0.03);
					FxParticle q = p(i % 3 == 0 ? "spark" : "glow", at, tan);
					if (q != null) q.color(0.92f, 0.97f, 1f).size((float) r(0.05, 0.12), 0.03f).fade(0.85f, 0f).life((int) r(12, 22));
				}
				// aurora: curtains of cold light rising off the rim, drifting from cyan to violet
				if (age % 2 == 0) {
					for (int i = 0; i < 7; i++) {
						double a = r(0, Math.PI * 2);
						double hue = 0.5 + 0.5 * Math.sin(a * 2 + age * 0.04);
						Vec3 at = new Vec3(c.x + Math.cos(a) * radius, c.y + r(0, 1.2), c.z + Math.sin(a) * radius);
						FxParticle q = p("glow", at, new Vec3(0, r(0.06, 0.12), 0));
						if (q != null) q.color((float) (0.25 + 0.45 * hue), (float) (0.95 - 0.4 * hue), 1f).size(0.45f, 0.05f).fade(0.4f, 0f).life((int) r(22, 34));
					}
				}
			}
			int snow = thawing ? (int) Math.round(6.0 * (total - age) / Math.max(1, total - thaw)) : 6;
			for (int i = 0; i < snow; i++) {
				Vec3 at = inside(0, r(3, 7));
				FxParticle q = p("glow", at, new Vec3(r(-0.02, 0.02), -r(0.04, 0.08), r(-0.02, 0.02)));
				if (q != null) q.color(0.9f, 0.96f, 1f).size((float) r(0.05, 0.1), 0.05f).fade(0.9f, 0.3f).life(70).physics(true);
			}
			if (!thawing) {
				// frost mist close to the ground
				if (age % 2 == 0) for (int i = 0; i < 2; i++) {
					Vec3 at = inside(0, r(0.1, 0.5));
					FxParticle q = p("smoke", at, new Vec3(r(-0.01, 0.01), 0.005, r(-0.01, 0.01)));
					if (q != null) q.color(0.75f, 0.88f, 1f).size(0.6f, 1.6f).fade(0.22f, 0f).life((int) r(40, 60)).unlit();
				}
				// glints in the ice
				for (int i = 0; i < 2; i++) {
					Vec3 at = inside(0.5, r(0.1, 2.2));
					FxParticle q = p("spark", at);
					if (q != null) q.color(0.85f, 0.97f, 1f).size(0.14f, 0f).fade(1f, 0f).life((int) r(6, 12));
				}
				// the rim: a crisp line of ice light all the way round, shimmering, with bright points running round it
				for (int i = 0; i < 72; i++) {
					double a = Math.PI * 2 * i / 72;
					double shimmer = 0.55 + 0.45 * Math.sin(a * 6 + age * 0.25);
					Vec3 at = new Vec3(c.x + Math.cos(a) * radius, c.y + 0.12, c.z + Math.sin(a) * radius);
					FxParticle q = p("glow", at);
					if (q != null) q.color(0.55f + 0.35f * (float) shimmer, 0.88f, 1f).size(0.16f, 0.12f).fade((float) (0.5 * shimmer + 0.25), 0f).life(2);
				}
				for (int s = 0; s < 4; s++) {
					double a = age * 0.06 + s * Math.PI / 2;
					Vec3 at = new Vec3(c.x + Math.cos(a) * radius, c.y + 0.15, c.z + Math.sin(a) * radius);
					FxParticle q = p("core", at);
					if (q != null) q.color(0.85f, 0.97f, 1f).size(0.45f, 0.1f).fade(1f, 0f).life(10);
				}
				// a soft frosty glow band just above the line
				if (age % 4 == 0) {
					for (int i = 0; i < 36; i++) {
						double a = Math.PI * 2 * i / 36 + age * 0.05;
						Vec3 at = new Vec3(c.x + Math.cos(a) * (radius - 0.1), c.y + 0.35, c.z + Math.sin(a) * (radius - 0.1));
						FxParticle q = p("glow", at, new Vec3(0, 0.03, 0));
						if (q != null) q.color(0.55f, 0.85f, 1f).size(0.4f, 0f).fade(0.35f, 0f).life(12);
					}
				}
				// enemies inside feel the cold
				if (mc.player != null && enemy) {
					double dx = mc.player.getX() - c.x, dz = mc.player.getZ() - c.z;
					if (dx * dx + dz * dz < radius * radius) {
						// the longer they stay inside, the more the cold closes in
						inside++;
						ScreenFx.holdVignette(Math.min(0.85f, 0.4f + inside / 120f), 0x8FD3FF);
						if (inside % 25 == 0) ScreenFx.addShake(0.4f);
					} else inside = Math.max(0, inside - 2);
				}
			}
			if (age == thaw) {
				// thaw: the ice shatters
				BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
				for (int i = 0; i < 70; i++) {
					Vec3 at = inside(0, r(0.2, 1.8));
					level.addParticle(ice, at.x, at.y, at.z, r(-0.3, 0.3), r(0.1, 0.5), r(-0.3, 0.3));
				}
				for (int i = 0; i < 60; i++) {
					double a = Math.PI * 2 * i / 60;
					Vec3 at = new Vec3(c.x + Math.cos(a) * radius, c.y + r(0.3, 2.0), c.z + Math.sin(a) * radius);
					Vec3 out = new Vec3(Math.cos(a), r(0.1, 0.6), Math.sin(a)).scale(r(0.15, 0.4));
					FxParticle q = p("spark", at, out);
					if (q != null) q.color(0.8f, 0.95f, 1f).size(0.18f, 0f).fade(1f, 0.2f).life((int) r(14, 26)).gravity(0.7f).drag(0.95f).physics(true);
				}
				ring(c.add(0, 0.3, 0), radius - 0.5, 50, 0.4f, 0.85f, 0.95f, 1f, 12, 0.35);
				shakeNear(c, 0.8f, 12);
				if (mc.player != null && mc.player.position().distanceTo(c) < radius + 1) ScreenFx.flash(0.35f, 0xBFE8FF);
			}
			if (age >= total) return false;
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 29: one Frost Ring ice spike

	/**
	 * One of the ice spikes the plugin grows round Frost Ring (block displays everyone sees). The mod adds the rest:
	 * it bursts out of the ground in a spray of ice and frost with a flash of cold light running up it to the tip,
	 * glints and breathes cold mist while it stands, and blows apart into shards at the thaw.
	 */
	static final class Spike implements Effects.Effect {
		final Vec3 base, dir, tip;
		final float len, thick;
		final int life;
		final int seed = rnd().nextInt(1000);
		int age;

		Spike(Vec3 base, Vec3 dir, float len, float thick, int life) {
			this.base = base;
			this.dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : dir.normalize();
			this.len = len;
			this.thick = thick;
			this.life = Math.max(1, life);
			this.tip = base.add(this.dir.scale(len));
		}

		Vec3 along(double f) { return base.add(dir.scale(len * f)); }

		@Override
		public boolean tick(ClientLevel level) {
			Vec3 out = new Vec3(dir.x, 0, dir.z);
			out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
			boolean big = len > 2.2f;
			if (age == 0) {
				// the burst out of the ground: chunks of ice and snow, frost blown out, a flash at its foot
				BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
				BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
				int chunks = big ? 18 : 8;
				for (int i = 0; i < chunks; i++) {
					Vec3 v = out.scale(r(0.05, 0.35)).add(r(-0.15, 0.15), r(0.15, 0.5), r(-0.15, 0.15));
					level.addParticle(i % 3 == 0 ? snow : ice, base.x + r(-0.4, 0.4), base.y + 0.1, base.z + r(-0.4, 0.4), v.x, v.y, v.z);
				}
				for (int i = 0; i < (big ? 18 : 8); i++) {
					Vec3 at = along(r(0, 0.8));
					Vec3 v = out.scale(r(0.1, 0.45)).add(dir.scale(r(0.05, 0.3))).add(r(-0.1, 0.1), r(0, 0.15), r(-0.1, 0.1));
					FxParticle q = p("spark", at, v);
					if (q != null) q.color(0.8f, 0.95f, 1f).size((float) r(0.1, 0.22), 0f).fade(1f, 0.3f).life((int) r(12, 24)).gravity(0.55f).drag(0.93f).physics(true);
				}
				for (int i = 0; i < (big ? 6 : 3); i++) {
					FxParticle q = p("smoke", base.add(r(-0.4, 0.4), r(0, 0.3), r(-0.4, 0.4)), out.scale(r(0.02, 0.07)).add(0, r(0.01, 0.04), 0));
					if (q != null) q.color(0.82f, 0.92f, 1f).size((float) r(0.6, 1.0), (float) r(1.8, 2.6)).fade(0.35f, 0f).life((int) r(25, 40)).unlit();
				}
				FxParticle f = p("glow", base.add(0, 0.3, 0));
				if (f != null) f.color(0.5f, 0.85f, 1f).size(big ? 2.6f : 1.4f, 0.4f).fade(0.75f, 0f).life(7);
				FxParticle rg = p("ring", base.add(0, 0.1, 0));
				if (rg != null) rg.color(0.7f, 0.93f, 1f).size(0.3f, big ? 2.4f : 1.4f).fade(0.7f, 0f).life(8);
			}
			if (age < life) {
				// cold light running up it as it forms
				if (age < 5) {
					Vec3 at = along((age + 1) / 5.0);
					FxParticle q = p("core", at);
					if (q != null) q.color(0.85f, 0.98f, 1f).size(big ? 0.7f : 0.45f, 0.1f).fade(1f, 0f).life(4);
					FxParticle g = p("glow", at);
					if (g != null) g.color(0.45f, 0.82f, 1f).size(big ? 1.4f : 0.9f, 0.2f).fade(0.6f, 0f).life(5);
				}
				// a cold spark living at the tip, twinkling
				double tw = 0.5 + 0.5 * Math.sin((age + seed) * 0.35);
				if (age % 2 == 0) {
					FxParticle q = p("core", tip);
					if (q != null) q.color(0.8f, 0.96f, 1f).size((float) (0.12 + 0.16 * tw) * (big ? 1.2f : 0.8f), 0.05f).fade((float) (0.5 + 0.5 * tw), 0f).life(3);
				}
				if ((age + seed) % 6 == 0) {
					FxParticle g = p("glow", tip);
					if (g != null) g.color(0.5f, 0.85f, 1f).size(big ? 0.9f : 0.55f, 0.3f).fade(0.35f, 0f).life(8);
				}
				// a glint catching somewhere on the ice now and then
				if ((age + seed) % 13 == 0) {
					FxParticle q = p("spark", along(r(0.25, 0.95)).add(r(-0.1, 0.1), r(-0.05, 0.05), r(-0.1, 0.1)));
					if (q != null) q.color(1f, 1f, 1f).size(big ? 0.4f : 0.28f, 0f).fade(1f, 0f).life(7);
				}
				// cold mist breathing off it and sliding down to the ground
				if ((age + seed) % 9 == 0) {
					FxParticle m = p("smoke", along(r(0.4, 1.0)), new Vec3(r(-0.01, 0.01), -r(0.01, 0.025), r(-0.01, 0.01)));
					if (m != null) m.color(0.85f, 0.93f, 1f).size(0.35f, 1.2f).fade(0.16f, 0f).life((int) r(30, 45)).unlit();
				}
				// tiny frost motes drifting off the tip
				if ((age + seed) % 4 == 0) {
					FxParticle q = p("glow", tip.add(r(-0.2, 0.2), r(-0.1, 0.2), r(-0.2, 0.2)), new Vec3(r(-0.01, 0.01), r(0.005, 0.02), r(-0.01, 0.01)));
					if (q != null) q.color(0.92f, 0.98f, 1f).size(0.07f, 0f).fade(0.9f, 0f).life((int) r(18, 30));
				}
			}
			if (age == life) {
				// the thaw: it blows apart into shards along its whole length
				BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState());
				int n = big ? 22 : 10;
				for (int i = 0; i < n; i++) {
					Vec3 at = along(r(0, 1));
					Vec3 v = out.scale(r(0.05, 0.3)).add(r(-0.15, 0.15), r(0.05, 0.35), r(-0.15, 0.15));
					level.addParticle(ice, at.x, at.y, at.z, v.x, v.y, v.z);
				}
				for (int i = 0; i < (big ? 12 : 5); i++) {
					Vec3 at = along(r(0.1, 1));
					FxParticle q = p("spark", at, out.scale(r(0.1, 0.35)).add(r(-0.1, 0.1), r(0.05, 0.25), r(-0.1, 0.1)));
					if (q != null) q.color(0.8f, 0.95f, 1f).size((float) r(0.12, 0.22), 0f).fade(1f, 0.2f).life((int) r(12, 22)).gravity(0.7f).drag(0.94f).physics(true);
				}
				FxParticle g = p("glow", along(0.5));
				if (g != null) g.color(0.6f, 0.9f, 1f).size(big ? 2.2f : 1.2f, 0.3f).fade(0.5f, 0f).life(6);
				return false;
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 12: chilled by Frost Ring

	/** frost creeping over an entity: ice crystals clinging to it and its breath fogging */
	static final class Chill implements Effects.Effect {
		final int id, ticks;
		int age;

		Chill(int id, int ticks) {
			this.id = id;
			this.ticks = Math.max(1, ticks);
		}

		@Override
		public boolean tick(ClientLevel level) {
			Entity e = level.getEntity(id);
			if (e == null || age >= ticks) return false;
			Vec3 feet = e.position();
			double h = e.getBbHeight(), w = e.getBbWidth() * 0.5 + 0.05;
			for (int i = 0; i < 3; i++) {
				double a = r(0, Math.PI * 2);
				Vec3 at = feet.add(Math.cos(a) * w, r(0, h), Math.sin(a) * w);
				FxParticle q = p(i == 0 ? "spark" : "glow", at, new Vec3(0, -0.005, 0));
				if (q != null) q.color(0.75f, 0.93f, 1f).size((float) r(0.08, 0.16), 0.02f).fade(0.9f, 0f).life((int) r(8, 16));
			}
			if (age % 8 == 0) {
				Vec3 mouth = e.getEyePosition().add(e.getLookAngle().scale(0.3)).add(0, -0.1, 0);
				FxParticle q = p("smoke", mouth, e.getLookAngle().scale(0.04).add(0, 0.01, 0));
				if (q != null) q.color(0.9f, 0.95f, 1f).size(0.15f, 0.5f).fade(0.5f, 0f).life(18).unlit();
			}
			age++;
			return true;
		}
	}

	// ------------------------------------------------------------------ 31/32: Spore Cloud

	static final java.util.Map<Integer, Spore> SPORES = new java.util.HashMap<>();

	static Effects.Effect spore(int id, Vec3 at, int life) {
		Spore s = new Spore(id, at, life);
		Spore old = SPORES.put(id, s);
		if (old != null) old.done = true;
		return s;
	}

	/** a spore popped on someone (or ran out) */
	static void sporePop(int id, Vec3 at, boolean hit) {
		Spore s = SPORES.remove(id);
		if (s != null) s.done = true;
		Vec3 c = s != null ? s.c : at;
		int n = hit ? 22 : 8;
		for (int j = 0; j < n; j++) {
			Vec3 v = new Vec3(r(-1, 1), r(-0.6, 1), r(-1, 1)).normalize().scale(r(0.05, hit ? 0.22 : 0.08));
			FxParticle q = p("smoke", c, v);
			float g = (float) r(0.45, 0.7);
			if (q != null) q.color(g * 0.45f, g, g * 0.2f).size((float) r(0.5, 0.9), (float) r(1.4, 2.2)).fade(0.55f, 0f).life((int) r(18, 30)).drag(0.9f);
		}
		if (hit) {
			FxParticle f = p("core", c);
			if (f != null) f.color(0.6f, 1f, 0.25f).size(1.6f, 0.3f).fade(0.8f, 0f).life(6);
			for (int j = 0; j < 12; j++) {
				FxParticle q = p("glow", c, new Vec3(r(-0.15, 0.15), r(0.02, 0.2), r(-0.15, 0.15)));
				if (q != null) q.color(0.75f, 1f, 0.3f).size(0.12f, 0f).fade(1f, 0f).life((int) r(14, 26)).gravity(0.15f);
			}
			ring(c, 0.2, 16, 0.25f, 0.5f, 0.95f, 0.25f, 10, 0.12);
		}
	}

	/**
	 * one spore of the Spore Cloud: a small toxic thunderhead, like the storm cloud in miniature. Heavy green smoke
	 * churns and turns round itself, a sickly glow throbs in its heart, spores drift off it and sink, and standing
	 * right next to one tints your screen green.
	 */
	static final class Spore implements Effects.Effect {
		final int id, life;
		final Vec3 c;
		final double spin = r(0, Math.PI * 2);
		int age;
		boolean done;

		Spore(int id, Vec3 c, int life) {
			this.id = id;
			this.c = c;
			this.life = Math.max(1, life);
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (done || age > life + 5) {
				SPORES.remove(id, this);
				return false;
			}
			double grow = Math.min(1, age / 8.0), fade = Math.min(1, (life - age) / 20.0);
			double k = Math.max(0, Math.min(grow, fade));
			double rad = 0.55 * k + 0.1;
			if (age == 0) {
				FxParticle q = p("core", c);
				if (q != null) q.color(0.5f, 0.95f, 0.25f).size(0.3f, 1.2f).fade(0.6f, 0f).life(8);
			}
			// the cloud itself: dark green puffs swirling round the middle
			int n = age < 8 ? 3 : 2;
			for (int i = 0; i < n; i++) {
				double a = spin + age * 0.12 + r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * rad;
				Vec3 at = c.add(Math.cos(a) * d, r(-0.6, 0.6) * rad, Math.sin(a) * d);
				Vec3 tan = new Vec3(-Math.sin(a), r(-0.1, 0.25), Math.cos(a)).scale(0.025);
				FxParticle q = p("smoke", at, tan);
				float g = (float) r(0.32, 0.55);
				if (q != null) q.color(g * 0.42f, g, g * 0.18f).size((float) (r(0.5, 0.8) * (0.4 + 0.6 * k)), (float) (r(0.9, 1.4) * (0.4 + 0.6 * k))).fade((float) (0.5 * k), 0f).life((int) r(22, 34)).drag(0.92f);
			}
			// a lighter, glowing wisp on top of the puffs now and then
			if (age % 3 == 0) {
				double a = r(0, Math.PI * 2), d = r(0, rad * 0.7);
				FxParticle q = p("smoke", c.add(Math.cos(a) * d, r(-0.2, 0.3), Math.sin(a) * d), new Vec3(0, 0.01, 0));
				if (q != null) q.color(0.55f, 0.95f, 0.3f).size(0.4f, 0.9f).fade((float) (0.28 * k), 0f).life(18);
			}
			// its heart: a sickly green glow that throbs
			if (age % 4 == 0) {
				double pulse = 0.7 + 0.3 * Math.sin(age * 0.35);
				FxParticle q = p("glow", c);
				if (q != null) q.color(0.55f, 1f, 0.25f).size((float) (0.9 * pulse * k), (float) (0.6 * k)).fade((float) (0.35 * k), 0f).life(6);
			}
			// spores drifting off it and sinking
			if (r(0, 1) < 0.35) {
				double a = r(0, Math.PI * 2);
				Vec3 at = c.add(Math.cos(a) * rad, r(-0.3, 0.3), Math.sin(a) * rad);
				FxParticle q = p("glow", at, new Vec3(Math.cos(a) * 0.01, -0.008, Math.sin(a) * 0.01));
				if (q != null) q.color(0.8f, 1f, 0.35f).size(0.06f, 0f).fade(0.9f, 0f).life((int) r(25, 45));
			}
			// standing in it: the screen goes sickly
			net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			if (mc.player != null && mc.player.getEyePosition().distanceToSqr(c) < 2.4 * 2.4) ScreenFx.holdVignette((float) (0.22 * k), 0x3B7A14);
			age++;
			return true;
		}
	}
}
