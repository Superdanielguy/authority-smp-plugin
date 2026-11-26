package dev.authoritysmp.mod.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Mirror of Misery: its two orbs of cracked, glowing blood (the misery shader) circling the caster, on exactly the
 * orbit the server's dust follows (radius 1.5 shrinking to 0.5 over 10s, 10 degrees a tick, a block above them).
 */
final class Misery implements Effects.Effect {
	static final int RED = 0xFF1A14;
	final int owner, life;
	int age;
	final ShaderQuad[] orbs = new ShaderQuad[2], glows = new ShaderQuad[2];

	Misery(int owner, int life) {
		this.owner = owner;
		this.life = Math.max(1, life);
	}

	@Override
	public boolean tick(ClientLevel level) {
		Entity p = level.getEntity(owner);
		if (p == null || !p.isAlive() || age >= life) {
			for (ShaderQuad q : orbs) if (q != null) q.remove();
			for (ShaderQuad q : glows) if (q != null) q.remove();
			return false;
		}
		int i = age + 1;
		double r = 1.5 - i / 200.0, yaw = 10.0 * (i - 1);
		Vec3 c = p.position().add(0, 1, 0);
		for (int k = 0; k < 2; k++) {
			double ry = Math.toRadians(yaw + 180 * k);
			Vec3 at = c.add(-Math.sin(ry) * r, 0, Math.cos(ry) * r);
			// fades in over the first few ticks and out over the last ten
			float fade = (float) Math.max(0, Math.min(1, Math.min((age + 1) / 6.0, (life - age) / 10.0)));
			ShaderQuad g = glows[k];
			if (g == null || !g.isAlive()) {
				g = ShaderQuad.spawn(ShaderQuad.MISERY_GLOW, at.x, at.y, at.z);
				glows[k] = g;
			} else g.moveTo(at.x, at.y, at.z);
			if (g != null) g.data(RED, (int) (0.7 * fade * 255)).size(0.7f);
			ShaderQuad q = orbs[k];
			if (q == null || !q.isAlive()) {
				q = ShaderQuad.spawn(ShaderQuad.MISERY, at.x, at.y, at.z);
				if (q == null) continue;
				q.data(RED, 40 + 90 * k).size(0.275f);
				orbs[k] = q;
			} else q.moveTo(at.x, at.y, at.z);
		}
		age++;
		return true;
	}
}
