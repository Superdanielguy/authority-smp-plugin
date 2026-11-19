package dev.authoritysmp.mod.fx;

import net.minecraft.world.phys.Vec3;

import static dev.authoritysmp.mod.fx.Effects.*;

/**
 * Wrath's look, VowMOD style: every Wrath effect is built from the same textured pieces in the same colours, so they
 * read as one power. White-hot cores, blood-red light, deep crimson haze; wispy blood mist, curling embers, sharp blood
 * shards, star glints and tiny pixel motes; and a few burst shapes (slam, fan, bloom) for impacts.
 */
final class WStyle {
	private WStyle() {}

	/** white-hot, bright blood, deep crimson, near-black blood */
	static final int HOT = 0xFFE4DC, RED = 0xFF1A14, DEEP = 0x9A0410, SHADOW = 0x3A0006;

	static int mix(int a, int b, double f) {
		int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
		int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
		int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
		return (r << 16) | (g << 8) | bl;
	}

	static FxParticle piece(String sprite, Vec3 at, Vec3 v, int rgb, double size, double sizeTo, float alpha, int life) {
		FxParticle q = p(sprite, at, v);
		return q == null ? null : q.rgb(rgb).size((float) size, (float) sizeTo).fade(alpha, 0f).life(life);
	}

	static Vec3 rndDir() { return new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize(); }

	// ---------------------------------------------------------------- single pieces

	/** a slow, turning wisp of blood mist */
	static FxParticle mist(Vec3 at, Vec3 v, int rgb, double size, float alpha, int life) {
		FxParticle q = piece("mist", at, v, rgb, size, size * 1.35, alpha, life);
		if (q != null) q.spin((float) r(-0.06, 0.06)).fadeIn(Math.min(4, life / 3)).drag(0.92f);
		return q;
	}

	/** a curling ember drifting up and burning out */
	static FxParticle ember(Vec3 at, Vec3 v, double size, int life) {
		FxParticle q = piece("ember", at, v, mix(RED, HOT, r(0, 0.45)), size, size * 0.3, 0.95f, life);
		if (q != null) q.spin((float) r(-0.25, 0.25)).drag(0.93f);
		return q;
	}

	/** a sharp blood splinter flung outward, spinning */
	static FxParticle shard(Vec3 at, Vec3 v, double size, int life) {
		FxParticle q = piece("shard", at, v, mix(RED, DEEP, r(0, 0.6)), size, size * 0.5, 1f, life);
		if (q != null) q.spin((float) r(-0.35, 0.35)).drag(0.88f).gravity(0.35f);
		return q;
	}

	/** a star glint */
	static FxParticle star(Vec3 at, double size, int life) {
		FxParticle q = piece("star", at, Vec3.ZERO, mix(HOT, RED, r(0, 0.35)), size, size * 0.2, 1f, life);
		if (q != null) q.spin((float) r(-0.08, 0.08));
		return q;
	}

	/** a tiny pixel mote */
	static FxParticle mote(Vec3 at, Vec3 v, int rgb, double size, int life) {
		FxParticle q = piece("mote", at, v, rgb, size, size * 0.5, 1f, life);
		if (q != null) q.drag(0.95f);
		return q;
	}

	/** a flecked splat of blood that falls (unlit, so it reads as liquid not light) */
	static FxParticle fleck(Vec3 at, Vec3 v, double size, int life) {
		FxParticle q = piece("fleck", at, v, mix(DEEP, SHADOW, r(0, 0.5)), size, size * 0.7, 1f, life);
		if (q != null) q.spin((float) r(-0.2, 0.2)).gravity(0.8f).drag(0.97f).physics(true).unlit();
		return q;
	}

	/** a rune circle lying on the ground, turning */
	static FxParticle rune(Vec3 at, double radius, int rgb, float alpha, int life, float turn) {
		FxParticle q = piece("rune", at, Vec3.ZERO, rgb, radius * 2, radius * 2, alpha, life);
		if (q != null) q.flat((float) r(0, Math.PI * 2), turn).fadeIn(Math.min(6, life / 3));
		return q;
	}

	// ---------------------------------------------------------------- bursts

	/** impact: a hot glint, a puff of blood mist, shards and motes thrown out all round, flecks falling */
	static void bloom(Vec3 at, double scale) {
		star(at, 1.4 * scale, 6);
		piece("glow", at, Vec3.ZERO, RED, 2.2 * scale, 3 * scale, 0.7f, 7);
		for (int i = 0; i < 5; i++) mist(at.add(rndDir().scale(0.3 * scale)), rndDir().scale(0.04 * scale), mix(DEEP, RED, r(0, 0.5)), r(0.9, 1.5) * scale, 0.6f, (int) r(14, 24));
		int n = (int) (10 * scale);
		for (int i = 0; i < n; i++) shard(at, rndDir().scale(r(0.2, 0.5) * scale), r(0.18, 0.32) * scale, (int) r(10, 18));
		for (int i = 0; i < n; i++) mote(at, rndDir().scale(r(0.15, 0.45) * scale), mix(RED, HOT, r(0, 0.6)), r(0.08, 0.14), (int) r(12, 24));
		for (int i = 0; i < n / 2; i++) fleck(at, rndDir().scale(r(0.1, 0.3)).add(0, 0.15, 0), r(0.12, 0.22), (int) r(25, 45));
	}

	/** a slam into the ground: a ring of shards and mist racing outward along it, embers kicked up */
	static void slam(Vec3 ground, double radius) {
		rune(ground.add(0, 0.05, 0), radius * 0.9, RED, 0.85f, 18, 0.05f);
		int n = (int) Math.max(14, radius * 10);
		for (int i = 0; i < n; i++) {
			double an = Math.PI * 2 * i / n + r(-0.1, 0.1);
			Vec3 d = new Vec3(Math.cos(an), 0, Math.sin(an));
			shard(ground.add(d.scale(0.3)).add(0, 0.15, 0), d.scale(r(0.3, 0.55) * Math.max(1, radius / 3)).add(0, r(0.05, 0.2), 0), r(0.2, 0.34), (int) r(10, 16));
			if (i % 2 == 0) mist(ground.add(d.scale(radius * 0.4)).add(0, 0.25, 0), d.scale(0.12), mix(DEEP, RED, r(0, 0.4)), r(1, 1.6), 0.55f, (int) r(16, 26));
			if (i % 3 == 0) ember(ground.add(d.scale(r(0.3, radius))).add(0, 0.1, 0), new Vec3(0, r(0.05, 0.14), 0), r(0.25, 0.4), (int) r(16, 28));
		}
		star(ground.add(0, 0.4, 0), 1.6, 6);
	}

	/** a cone of shards, embers and mist thrown along `dir` */
	static void fan(Vec3 at, Vec3 dir, double spread, double scale) {
		Vec3 f = dir.normalize();
		int n = (int) (12 * scale);
		for (int i = 0; i < n; i++) {
			Vec3 d = f.add(rndDir().scale(spread)).normalize();
			shard(at, d.scale(r(0.35, 0.7) * scale), r(0.18, 0.3) * scale, (int) r(8, 14));
			if (i % 2 == 0) ember(at, d.scale(r(0.15, 0.3)), r(0.22, 0.36) * scale, (int) r(10, 18));
			if (i % 3 == 0) mist(at.add(d.scale(0.4)), d.scale(0.08), mix(DEEP, RED, r(0, 0.4)), r(0.8, 1.3) * scale, 0.5f, (int) r(12, 20));
		}
		star(at, 1.1 * scale, 5);
	}
}
