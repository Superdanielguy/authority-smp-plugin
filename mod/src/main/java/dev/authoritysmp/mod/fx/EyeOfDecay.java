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
			return false;
		}
		double open = Math.min(1, age / 16.0) * Math.min(1, (life - age) / 12.0);
		open = open * open * (3 - 2 * open);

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
					(int) Math.round(open * 255)).size(1.5f);
		}

		// motes drawn into it
		for (int i = 0; i < 2; i++) {
			Vec3 d = new Vec3(r(-1, 1), r(-1, 1), r(-1, 1)).normalize();
			Vec3 at = c.add(d.scale(r(1.8, 3.5)));
			FxParticle q = p(i == 0 ? "spark" : "glow", at, d.scale(-r(0.08, 0.13)));
			if (q != null) q.color(0.75f, 0.32f, 1f).size(i == 0 ? 0.05f : 0.08f, 0f).fade(0.9f, 0f).life((int) r(16, 24));
		}
		// little eye glyphs drifting up off it and fading
		if (open > 0.5 && age % 5 == 0) {
			Vec3 at = c.add(r(-1.1, 1.1), r(-0.6, 0.6), r(-1.1, 1.1));
			FxParticle q = p("glyph", at, new Vec3(r(-0.01, 0.01), r(0.02, 0.04), r(-0.01, 0.01)));
			if (q != null) q.color(0.8f, 0.45f, 1f).size(0.16f, 0.1f).fade(0.95f, 0f).life((int) r(26, 40)).drag(0.96f);
		}
		// tears: dark violet drops falling from under it
		if (open > 0.6 && age % 7 == 0) {
			Vec3 at = c.add(r(-0.4, 0.4), -1.1, r(-0.2, 0.2));
			FxParticle q = p("glow", at, new Vec3(0, -0.02, 0));
			if (q != null) q.color(0.55f, 0.1f, 0.7f).size(0.07f, 0.04f).fade(1f, 0.4f).life((int) r(30, 45)).gravity(0.25f);
		}
		// dark smoke curling off it
		if (age % 3 == 0) {
			Vec3 at = c.add(r(-1.2, 1.2), r(-1.2, 1.2), r(-1.2, 1.2));
			FxParticle q = p("smoke", at, new Vec3(r(-0.02, 0.02), r(0.0, 0.03), r(-0.02, 0.02)));
			if (q != null) q.color(0.12f, 0.04f, 0.16f).size(0.6f, 1.3f).fade(0.45f, 0f).life((int) r(25, 40)).drag(0.92f).unlit();
		}
		age++;
		return true;
	}
}
