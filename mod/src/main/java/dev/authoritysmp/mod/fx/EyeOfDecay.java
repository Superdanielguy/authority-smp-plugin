package dev.authoritysmp.mod.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import static dev.authoritysmp.mod.fx.Effects.p;
import static dev.authoritysmp.mod.fx.Effects.r;

/**
 * 46: the Eye of Decay. A huge eye (the eye shader) opens in the air behind and above its caster and follows them,
 * stares, blinks now and then, and closes; shadow and violet motes are drawn into it, and dark smoke curls off it.
 */
final class EyeOfDecay implements Effects.Effect {
	static final int TINT = 0xB04FE0;
	Vec3 c;
	final int life, owner;
	int age;
	ShaderQuad quad;

	EyeOfDecay(Vec3 c, int life, int owner) {
		this.c = c;
		this.life = Math.max(20, life);
		this.owner = owner;
	}

	/** where it hangs: behind its caster's back and above their head */
	static Vec3 behind(net.minecraft.world.entity.Entity e) {
		double yaw = Math.toRadians(e.getYRot());
		return e.position().add(Math.sin(yaw) * 2.4, 3.3, -Math.cos(yaw) * 2.4);
	}

	@Override
	public boolean tick(ClientLevel level) {
		net.minecraft.world.entity.Entity o = owner >= 0 ? level.getEntity(owner) : null;
		if (o != null) {
			Vec3 want = behind(o);
			// it drifts after them, a little behind
			c = age == 0 ? want : c.add(want.subtract(c).scale(0.35));
		}
		if (age > life) {
			if (quad != null) quad.remove();
			// it snaps shut in a burst
			for (int i = 0; i < 24; i++) {
				FxParticle q = p("smoke", c, new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(0.05, 0.2)));
				if (q != null) q.color(0.2f, 0.06f, 0.26f).size(0.6f, 1.6f).fade(0.6f, 0f).life((int) r(16, 28)).drag(0.88f).unlit();
			}
			return false;
		}
		double open = Math.min(1, age / 14.0) * Math.min(1, (life - age) / 12.0);
		// a blink every few seconds
		int bl = age % 70;
		if (age > 20 && bl < 6) open *= Math.abs(bl - 3) / 3.0;
		if (quad == null || !quad.isAlive()) quad = ShaderQuad.spawn(ShaderQuad.EYE, c.x, c.y, c.z);
		else quad.moveTo(c.x, c.y, c.z);
		if (quad != null) quad.data(TINT, (int) Math.round(open * 255)).size(2.6f);
		// motes pulled into it from all around
		for (int i = 0; i < 3; i++) {
			Vec3 d = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize();
			Vec3 at = c.add(d.scale(r(3, 6)));
			FxParticle q = p(i == 0 ? "spark" : "glow", at, d.scale(-r(0.12, 0.2)));
			if (q != null) q.color(0.7f, 0.3f, 1f).size(i == 0 ? 0.06f : 0.1f, 0f).fade(0.9f, 0f).life((int) r(18, 26));
		}
		// dark smoke curling off its edge
		if (age % 2 == 0) {
			double a = r(0, Math.PI * 2);
			Vec3 at = c.add(Math.cos(a) * 2.2, Math.sin(a) * 1.2, 0);
			FxParticle q = p("smoke", at, new Vec3(Math.cos(a) * 0.03, r(0.0, 0.03), Math.sin(a) * 0.03));
			if (q != null) q.color(0.12f, 0.04f, 0.16f).size(0.8f, 1.8f).fade(0.5f, 0f).life((int) r(25, 40)).drag(0.92f).unlit();
		}
		age++;
		return true;
	}
}
