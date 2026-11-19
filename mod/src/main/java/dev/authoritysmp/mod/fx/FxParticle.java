package dev.authoritysmp.mod.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.function.Supplier;

/**
 * A glowing, fading, resizing particle built straight from code (colour, size and life chosen per spawn). It can also
 * spin, ride along a path it's given every tick (so things that move stay smooth and in step), or lie flat on the
 * ground like a decal (rune circles).
 */
public class FxParticle extends SingleQuadParticle {
	float size0, size1, alpha0, alpha1;
	boolean glow = true;
	/** roll speed in radians a tick */
	float spin;
	/** where it should be each tick (null: it just moves by its velocity) */
	Supplier<Vec3> follow;
	/** lying flat facing up, turned by yaw (instead of facing the camera) */
	boolean flat;
	float yaw, yawSpin;
	/** fade in over the first ticks instead of starting at full */
	int fadeIn;

	public FxParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, TextureAtlasSprite sprite) {
		super(level, x, y, z, dx, dy, dz, sprite);
		this.xd = dx;
		this.yd = dy;
		this.zd = dz;
		this.friction = 1f;
		this.gravity = 0f;
		this.hasPhysics = false;
		this.size0 = this.size1 = 0.2f;
		this.alpha0 = this.alpha1 = 1f;
		this.lifetime = 10;
	}

	/** spawns a particle with the given texture; returns null when the texture isn't loaded yet */
	public static FxParticle spawn(String sprite, double x, double y, double z, double dx, double dy, double dz) {
		Minecraft mc = Minecraft.getInstance();
		var set = Sprites.SETS.get(sprite);
		if (mc.level == null || set == null) return null;
		TextureAtlasSprite s = set.get(mc.level.getRandom());
		if (s == null) return null;
		FxParticle p = new FxParticle(mc.level, x, y, z, dx, dy, dz, s);
		mc.particleEngine.add(p);
		return p;
	}

	public FxParticle color(float r, float g, float b) { setColor(r, g, b); return this; }

	public FxParticle rgb(int rgb) { return color(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f); }

	public FxParticle size(float from, float to) { size0 = from; size1 = to; quadSize = from; return this; }

	public FxParticle fade(float from, float to) { alpha0 = from; alpha1 = to; setAlpha(fadeIn > 0 ? 0 : from); return this; }

	public FxParticle fadeIn(int ticks) { fadeIn = ticks; setAlpha(0); return this; }

	public FxParticle life(int ticks) { setLifetime(Math.max(1, ticks)); return this; }

	public FxParticle gravity(float g) { this.gravity = g; return this; }

	public FxParticle drag(float f) { this.friction = f; return this; }

	public FxParticle physics(boolean on) { this.hasPhysics = on; return this; }

	public FxParticle unlit() { this.glow = false; return this; }

	/** starts at a random roll and turns by `speed` radians a tick */
	public FxParticle spin(float speed) {
		this.spin = speed;
		this.roll = this.oRoll = (float) (Math.random() * Math.PI * 2);
		return this;
	}

	/** rides along `to` every tick (it's moved there at once, then smoothly between ticks) */
	public FxParticle follow(Supplier<Vec3> to) {
		this.follow = to;
		Vec3 v = to.get();
		if (v != null) {
			setPos(v.x, v.y, v.z);
			xo = v.x;
			yo = v.y;
			zo = v.z;
		}
		return this;
	}

	/** lies flat facing up, turned by `yaw` and turning by `yawSpin` a tick */
	public FxParticle flat(float yaw, float yawSpin) {
		this.flat = true;
		this.yaw = yaw;
		this.yawSpin = yawSpin;
		return this;
	}

	@Override
	public void tick() {
		if (follow != null) {
			xo = x;
			yo = y;
			zo = z;
			if (age++ >= lifetime) { remove(); return; }
			Vec3 v = follow.get();
			if (v == null) { remove(); return; }
			setPos(v.x, v.y, v.z);
		} else {
			super.tick();
		}
		oRoll = roll;
		roll += spin;
		yaw += yawSpin;
		float f = lifetime <= 0 ? 1 : Math.min(1f, (float) age / lifetime);
		quadSize = size0 + (size1 - size0) * f;
		float a = alpha0 + (alpha1 - alpha0) * f;
		if (fadeIn > 0 && age < fadeIn) a *= (float) age / fadeIn;
		setAlpha(a);
	}

	@Override
	public void extract(QuadParticleRenderState state, Camera camera, float pt) {
		if (!flat) {
			super.extract(state, camera, pt);
			return;
		}
		// facing up: the quad's front (+Z) turned to point at the sky, then spun round
		float y = yaw - yawSpin * (1 - pt);
		extractRotatedQuad(state, camera, new Quaternionf().rotateY(y).rotateX((float) (-Math.PI / 2)), pt);
	}

	@Override
	protected Layer getLayer() { return Layer.TRANSLUCENT; }

	@Override
	protected int getLightCoords(float partialTick) { return glow ? 0xF000F0 : super.getLightCoords(partialTick); }
}
