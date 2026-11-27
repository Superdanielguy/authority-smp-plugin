package dev.authoritysmp.mod.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import static dev.authoritysmp.mod.fx.Effects.p;
import static dev.authoritysmp.mod.fx.Effects.r;

/**
 * 46: the Unblinking (Path of Decay technique 6). A huge eye (the eye shader) opens in the air behind and above its
 * caster and follows them, stares at whoever is near (you, if it isn't yours), never blinks, and closes; shadow and violet motes are drawn into it, and dark smoke curls off it.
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

	/** where it's looking (smoothed), across the camera's right and up; and a little twitch now and then */
	double lx, ly, jx, jy;
	int nextJerk;

	/** who it stares at: you, if you're not its caster and you're near; otherwise whoever's nearest; otherwise ahead */
	Vec3 lookTarget(ClientLevel level, net.minecraft.world.entity.Entity o) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player != null && mc.player.getId() != owner && mc.player.position().distanceTo(c) < 32) return mc.player.getEyePosition();
		net.minecraft.world.entity.player.Player best = null;
		double bd = 32 * 32;
		for (net.minecraft.world.entity.player.Player pl : level.players()) {
			if (pl.getId() == owner || pl.isSpectator()) continue;
			double d = pl.position().distanceToSqr(c);
			if (d < bd) { bd = d; best = pl; }
		}
		if (best != null) return best.getEyePosition();
		if (o != null) return o.getEyePosition().add(o.getLookAngle().scale(20));
		return null;
	}

	@Override
	public boolean tick(ClientLevel level) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		net.minecraft.world.entity.Entity o = owner >= 0 ? level.getEntity(owner) : null;
		if (o != null) {
			Vec3 want = behind(o);
			// it drifts after them, a little behind
			c = age == 0 ? want : c.add(want.subtract(c).scale(0.35));
		}
		if (age > life) {
			if (quad != null) quad.remove();
			// it snaps shut: a burst of shadow and a ring of sparks
			for (int i = 0; i < 30; i++) {
				FxParticle q = p("smoke", c, new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize().scale(r(0.05, 0.22)));
				if (q != null) q.color(0.2f, 0.06f, 0.26f).size(0.6f, 1.8f).fade(0.7f, 0f).life((int) r(16, 30)).drag(0.88f).unlit();
			}
			ring(0.35, 40);
			return false;
		}
		double open = Math.min(1, age / 16.0) * Math.min(1, (life - age) / 12.0);
		open = open * open * (3 - 2 * open);
		if (age == 0) ring(0.3, 48);

		// its gaze, turned into the quad's own right/up (the quad always faces the camera)
		net.minecraft.world.entity.Entity cam = mc.getCameraEntity();
		Vec3 tgt = lookTarget(level, o);
		double wx = 0, wy = 0;
		if (cam != null && tgt != null) {
			double yaw = Math.toRadians(cam.getYRot()), pitch = Math.toRadians(cam.getXRot());
			Vec3 fwd = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
			Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
			Vec3 up = right.cross(fwd);
			Vec3 d = tgt.subtract(c);
			if (d.lengthSqr() > 1e-4) {
				d = d.normalize();
				wx = d.dot(right);
				wy = d.dot(up);
			}
		}
		if (age >= nextJerk) {
			nextJerk = age + (int) r(14, 40);
			jx = r(-0.12, 0.12);
			jy = r(-0.08, 0.08);
		}
		wx += jx; wy += jy;
		double len = Math.hypot(wx, wy);
		if (len > 1) { wx /= len; wy /= len; }
		// quick like an eye: it darts, then settles
		lx += (wx - lx) * 0.4;
		ly += (wy - ly) * 0.4;
		double fury = Math.max(0.08 + 0.06 * Math.sin(age * 0.15), Corrupt.level);

		if (quad == null || !quad.isAlive()) quad = ShaderQuad.spawn(ShaderQuad.EYE, c.x, c.y, c.z);
		else quad.moveTo(c.x, c.y, c.z);
		if (quad != null) {
			int rr = (int) Math.round((lx * 0.5 + 0.5) * 255), gg = (int) Math.round((ly * 0.5 + 0.5) * 255), bb = (int) Math.round(fury * 255);
			quad.data((Math.max(0, Math.min(255, rr)) << 16) | (Math.max(0, Math.min(255, gg)) << 8) | Math.max(0, Math.min(255, bb)),
					(int) Math.round(open * 255)).size(3.2f);
		}

		// motes pulled into it from all around, spiralling
		for (int i = 0; i < 3; i++) {
			Vec3 d = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize();
			Vec3 at = c.add(d.scale(r(3.5, 7)));
			Vec3 swirl = d.cross(new Vec3(0, 1, 0)).scale(0.06);
			FxParticle q = p(i == 0 ? "spark" : "glow", at, d.scale(-r(0.14, 0.22)).add(swirl));
			if (q != null) q.color(0.75f, 0.32f, 1f).size(i == 0 ? 0.06f : 0.1f, 0f).fade(0.9f, 0f).life((int) r(18, 28));
		}
		// shards of shadow orbiting it
		if (age % 2 == 0) {
			double a = age * 0.12 + r(0, 0.3);
			for (int k = 0; k < 2; k++) {
				double aa = a + k * Math.PI;
				Vec3 at = c.add(Math.cos(aa) * 3.4, Math.sin(aa * 0.5) * 0.6, Math.sin(aa) * 3.4);
				FxParticle q = p("glow", at, new Vec3(-Math.sin(aa) * 0.08, 0, Math.cos(aa) * 0.08));
				if (q != null) q.color(0.35f, 0.08f, 0.5f).size(0.18f, 0.02f).fade(0.9f, 0f).life(14);
			}
		}
		// tears: dark violet drops falling from under it
		if (open > 0.6 && age % 6 == 0) {
			Vec3 at = c.add(r(-0.8, 0.8), -0.9, r(-0.3, 0.3));
			FxParticle q = p("glow", at, new Vec3(0, -0.02, 0));
			if (q != null) q.color(0.55f, 0.1f, 0.7f).size(0.09f, 0.05f).fade(1f, 0.4f).life((int) r(30, 45)).gravity(0.25f);
		}
		// dark smoke curling off its edge
		if (age % 2 == 0) {
			double a = r(0, Math.PI * 2);
			Vec3 at = c.add(Math.cos(a) * 2.6, Math.sin(a) * 1.4, 0);
			FxParticle q = p("smoke", at, new Vec3(Math.cos(a) * 0.03, r(0.0, 0.03), Math.sin(a) * 0.03));
			if (q != null) q.color(0.12f, 0.04f, 0.16f).size(0.9f, 2f).fade(0.5f, 0f).life((int) r(25, 40)).drag(0.92f).unlit();
		}
		age++;
		return true;
	}

	/** a flat ring of sparks bursting out from it */
	void ring(double speed, int n) {
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2 / n;
			Vec3 v = new Vec3(Math.cos(a), r(-0.05, 0.05), Math.sin(a)).scale(speed);
			FxParticle q = p(i % 2 == 0 ? "spark" : "glow", c, v);
			if (q != null) q.color(0.9f, 0.4f, 1f).size(0.12f, 0f).fade(1f, 0f).life((int) r(14, 22)).drag(0.9f);
		}
	}
}
