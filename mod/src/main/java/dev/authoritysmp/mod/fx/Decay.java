package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import static dev.authoritysmp.mod.fx.Effects.p;
import static dev.authoritysmp.mod.fx.Effects.r;

/**
 * 45: a cursed flower of the Path of Decay. A column of heavy smoke in the flower's colour boils up out of it and
 * rolls outward into a low, churning cloud that darkens to plum at its edges; violet sparks drift up through it, a sickly
 * light throbs at its heart, rot creeps outward along the ground, and standing in it tints your screen.
 */
final class Decay implements Effects.Effect {
	final Vec3 c;
	final float cr, cg, cb;
	final int life;
	final double spin = r(0, Math.PI * 2);
	int age;

	Decay(Vec3 c, int rgb, int life) {
		this.c = c;
		this.cr = ((rgb >> 16) & 255) / 255f;
		this.cg = ((rgb >> 8) & 255) / 255f;
		this.cb = (rgb & 255) / 255f;
		this.life = Math.max(10, life);
	}

	static float mix(float a, float b, float t) { return a + (b - a) * t; }

	@Override
	public boolean tick(ClientLevel level) {
		if (age > life) return false;
		double grow = Math.min(1, age / 30.0), fade = Math.min(1, (life - age) / 25.0), k = Math.max(0, Math.min(grow, fade));
		double R = 0.6 + 2.6 * grow;
		// the column: thick puffs boiling straight up out of the flower, turning as they rise
		for (int i = 0; i < 2; i++) {
			double a = spin + age * 0.22 + i * Math.PI, rr = r(0, 0.25);
			Vec3 at = c.add(Math.cos(a) * rr, r(0, 0.3), Math.sin(a) * rr);
			FxParticle q = p("smoke", at, new Vec3(Math.cos(a + 1.6) * 0.02, r(0.05, 0.09), Math.sin(a + 1.6) * 0.02));
			float t = (float) r(0.1, 0.4);
			if (q != null) q.color(mix(cr, 0.2f, t), mix(cg, 0.1f, t), mix(cb, 0.26f, t)).size((float) r(0.4, 0.6), (float) r(1.4, 2.0))
					.fade((float) (0.6 * k), 0f).life((int) r(28, 40)).drag(0.9f).unlit();
		}
		// the cloud: low rolling smoke spreading out, ash-dark at the rim
		for (int i = 0; i < 3; i++) {
			double a = spin + age * 0.05 + r(0, Math.PI * 2), d = Math.sqrt(r(0, 1)) * R;
			Vec3 at = c.add(Math.cos(a) * d, r(0, 0.5) * (1 - d / (R + 0.5)) + 0.05, Math.sin(a) * d);
			Vec3 v = new Vec3(Math.cos(a) * 0.012 - Math.sin(a) * 0.02, r(0.0, 0.012), Math.sin(a) * 0.012 + Math.cos(a) * 0.02);
			float edge = (float) Math.min(1, d / R) * 0.85f;
			FxParticle q = p("smoke", at, v);
			if (q != null) q.color(mix(cr, 0.17f, edge), mix(cg, 0.08f, edge), mix(cb, 0.22f, edge)).size((float) r(0.6, 1.0), (float) r(1.8, 2.8))
					.fade((float) (0.42 * k), 0f).life((int) r(40, 60)).drag(0.94f).unlit();
		}
		// embers drifting up through it
		if (r(0, 1) < 0.55) {
			double a = r(0, Math.PI * 2), d = r(0, R * 0.8);
			FxParticle q = p("spark", c.add(Math.cos(a) * d, r(0, 0.6), Math.sin(a) * d), new Vec3(r(-0.01, 0.01), r(0.02, 0.05), r(-0.01, 0.01)));
			if (q != null) q.color((float) r(0.7, 0.9), 0.35f, 1f).size(0.07f, 0f).fade(1f, 0f).life((int) r(25, 45));
		}
		// motes of the flower's light
		if (age % 2 == 0) {
			double a = r(0, Math.PI * 2), d = r(0, R);
			FxParticle q = p("glow", c.add(Math.cos(a) * d, r(0.1, 1.2), Math.sin(a) * d), new Vec3(0, r(0.004, 0.015), 0));
			if (q != null) q.color(mix(cr, 1f, 0.3f), mix(cg, 1f, 0.3f), mix(cb, 1f, 0.3f)).size(0f, (float) r(0.06, 0.12)).fade(0.9f, 0f).life((int) r(30, 50));
		}
		// its heart throbs
		if (age % 4 == 0) {
			double pulse = 0.7 + 0.3 * Math.sin(age * 0.3);
			FxParticle q = p("glow", c.add(0, 0.35, 0));
			if (q != null) q.color(cr, cg, cb).size((float) (1.1 * pulse * k), (float) (0.7 * k)).fade((float) (0.4 * k), 0f).life(6);
		}
		// rot creeping out along the ground
		if (age % 3 == 0) {
			double a = r(0, Math.PI * 2);
			FxParticle q = p("smoke", c.add(Math.cos(a) * R * 0.95, 0.02, Math.sin(a) * R * 0.95), new Vec3(Math.cos(a) * 0.01, 0, Math.sin(a) * 0.01));
			if (q != null) q.color(0.16f, 0.07f, 0.2f).size(0.5f, 1.0f).fade((float) (0.5 * k), 0f).life(30).drag(0.9f).unlit();
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.position().distanceToSqr(c) < R * R) ScreenFx.holdVignette((float) (0.25 * k), ((int) (cr * 120) << 16) | ((int) (cg * 120) << 8) | (int) (cb * 120));
		age++;
		return true;
	}
}
