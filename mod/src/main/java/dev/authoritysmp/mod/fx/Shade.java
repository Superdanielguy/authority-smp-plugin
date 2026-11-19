package dev.authoritysmp.mod.fx;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

import java.util.EnumMap;
import java.util.Map;

/**
 * Shader effects: quads drawn into the world with the mod's own GLSL (assets/authoritysmp/shaders/core/fx_*.fsh,
 * built from mod/shader-src). Each kind is one shader; the quad's uv, colour and one whole-number parameter
 * drive it, and the game's clock animates it.
 */
public final class Shade {
	private Shade() {}

	/** additive kinds are light; the others are solid stuff blended normally */
	enum Kind {
		ORB(false), GLOW(true), BEAM(true), RING(true), SIGIL(true), SLASH(true), AURA(true), BLOOD(false);

		final boolean add;
		RenderType type;

		Kind(boolean add) { this.add = add; }
	}

	/** set by tick(): when the last client tick happened, for smooth motion between ticks */
	static long lastTick = System.nanoTime();
	static boolean ready;

	/** effects that draw with shaders implement this as well as {@link Effects.Effect} */
	interface Shaded {
		void draw(Batch b, float pt, ClientLevel level);
	}

	public static void init() {
		try {
			for (Kind k : Kind.values()) {
				String n = k.name().toLowerCase();
				// (MATRICES_FOG already includes the Globals block.) Not registered on purpose: the game treats registered
				// pipelines as required and won't finish loading if one fails; these compile the first time they're used
				RenderPipeline pl = (RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
						.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/fx_" + n))
						.withVertexShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/fx"))
						.withFragmentShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/fx_" + n))
						.withColorTargetState(new ColorTargetState(k.add ? BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA : BlendFunction.TRANSLUCENT))
						.withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false, -1f, -4f))
						.withCull(false)
						.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
						.withPrimitiveTopology(PrimitiveTopology.QUADS)
						.build());
				k.type = RenderType.create("authoritysmp_fx_" + n, RenderSetup.builder(pl).sortOnUpload().createRenderSetup());
			}
			LevelRenderEvents.COLLECT_SUBMITS.register(Shade::render);
			ready = true;
			System.out.println("[AuthoritySMP] effect shaders set up (" + Kind.values().length + " kinds)");
		} catch (Throwable t) {
			System.out.println("[AuthoritySMP] effect shaders could not be set up: " + t);
			// no shaders then: the particle effects still play
			ready = false;
		}
	}

	static final java.util.Set<String> LOGGED = new java.util.HashSet<>();
	static int dumpFrames;

	/** writes what one frame of shader quads looked like to the log (for /fxtest) */
	static void dump(Batch b, Camera cam, LevelRenderContext ctx) {
		StringBuilder sb = new StringBuilder("[AuthoritySMP] fx dump: cam=" + cam.position() + " yRot=" + cam.yRot() + " xRot=" + cam.xRot()
				+ " detached=" + cam.isDetached() + " right=" + b.right + " up=" + b.up + "\n  pose=" + ctx.poseStack().last().pose());
		for (Map.Entry<Kind, Buf> e : b.bufs.entrySet()) {
			Buf f = e.getValue();
			sb.append("\n  ").append(e.getKey()).append(": ").append(f.n).append(" verts");
			for (int i = 0; i < Math.min(4, f.n); i++) {
				int o = i * 6;
				sb.append(String.format(" [%.2f %.2f %.2f uv %.2f %.2f c=%08x]", f.v[o], f.v[o + 1], f.v[o + 2], f.v[o + 3], f.v[o + 4], Float.floatToRawIntBits(f.v[o + 5])));
			}
		}
		System.out.println(sb);
	}

	static void tick() { lastTick = System.nanoTime(); }

	/** /fxtest: every shader kind in a row in front of you for 15 seconds, to see how they look in your game */
	public static void test() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		Vec3 f = mc.player.getLookAngle().multiply(1, 0, 1).normalize(), side = new Vec3(-f.z, 0, f.x);
		Vec3 base = mc.player.position().add(f.scale(6));
		Vec3 g = Effects.ground(mc.level, base);
		int life = 300;
		Kind[] row = {Kind.ORB, Kind.GLOW, Kind.BEAM, Kind.RING, Kind.SIGIL, Kind.SLASH, Kind.AURA, Kind.BLOOD};
		for (int i = 0; i < row.length; i++) {
			Vec3 at = Effects.ground(mc.level, base.add(side.scale((i - 3.5) * 2.4)).add(0, 1, 0));
			Vec3 up = at.add(0, 1.4, 0);
			switch (row[i]) {
				case ORB -> bill(Kind.ORB, up, life, BLOOD).size(1.2, 1.2).alpha(1, 1).param(7).start();
				case GLOW -> bill(Kind.GLOW, up, life, BLOOD).size(2.2, 2.2).alpha(1, 1).param(1).start();
				case BEAM -> beam(Kind.BEAM, at.add(0, 0.3, 0), at.add(0, 2.6, 0), life, BLOOD).size(0.6, 0.6).alpha(1, 1).param(23).start();
				case RING -> flat(Kind.RING, at.add(0, 0.06, 0), life, BLOOD).size(1.1, 1.1).alpha(1, 1).param(80).start();
				case SIGIL -> flat(Kind.SIGIL, at.add(0, 0.06, 0), life, BLOOD).size(1.1, 1.1).alpha(1, 1).start();
				case SLASH -> bill(Kind.SLASH, up, life, BLOOD).size(2, 2).alpha(1, 1).param(80).start();
				case AURA -> new TestAura(at, life).start();
				case BLOOD -> flat(Kind.BLOOD, at.add(0, 0.06, 0), life, 0x9A0410).size(1.1, 1.1).alpha(1, 1).param(5).start();
			}
		}
		System.out.println("[AuthoritySMP] /fxtest: ready=" + ready);
		dumpFrames = 3;
	}

	static final class TestAura implements Effects.Effect, Shaded {
		final Vec3 at;
		final int life;
		int age;

		TestAura(Vec3 at, int life) { this.at = at; this.life = life; }

		void start() { Effects.later(this); }

		@Override
		public boolean tick(ClientLevel level) { return ++age < life; }

		@Override
		public void draw(Batch b, float pt, ClientLevel level) { b.cylinder(Kind.AURA, at, 0.8, 1.8, 16, 3, argb(BLOOD, 0.8)); }
	}

	static float partial() { return (float) Math.max(0, Math.min(1, (System.nanoTime() - lastTick) / 50_000_000.0)); }

	static void render(LevelRenderContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (!ready || mc.level == null) return;
		try {
			Camera cam = mc.gameRenderer.mainCamera();
			Batch b = new Batch(cam.position(), cam.yRot(), cam.xRot());
			Effects.drawShaded(b, partial(), mc.level);
			if (dumpFrames > 0 && --dumpFrames == 0) dump(b, cam, ctx);
			for (Map.Entry<Kind, Buf> e : b.bufs.entrySet()) {
				Buf buf = e.getValue();
				if (buf.n == 0 || e.getKey().type == null) continue;
				float[] v = java.util.Arrays.copyOf(buf.v, buf.n * 6);
				int n = buf.n;
				ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), e.getKey().type, (pose, vc) -> {
					for (int i = 0; i < n; i++) {
						int o = i * 6, c = Float.floatToRawIntBits(v[o + 5]);
						vc.addVertex(pose, v[o], v[o + 1], v[o + 2]).setUv(v[o + 3], v[o + 4])
								.setColor((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255);
					}
				});
			}
		} catch (Throwable t) {
			// never break the frame over an effect, but say what went wrong (once per kind of error)
			if (LOGGED.add(t.getClass().getName() + t.getMessage())) {
				System.out.println("[AuthoritySMP] effect shader draw failed: " + t);
				t.printStackTrace(System.out);
			}
		}
	}

	static final class Buf {
		float[] v = new float[6 * 64];
		int n;

		void add(double x, double y, double z, double u, double vv, int argb) {
			if ((n + 1) * 6 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
			int o = n * 6;
			v[o] = (float) x;
			v[o + 1] = (float) y;
			v[o + 2] = (float) z;
			v[o + 3] = (float) u;
			v[o + 4] = (float) vv;
			v[o + 5] = Float.intBitsToFloat(argb);
			n++;
		}
	}

	/** one frame's shader quads, camera-relative */
	public static final class Batch {
		final Vec3 cam;
		final Vec3 up, right;
		final Map<Kind, Buf> bufs = new EnumMap<>(Kind.class);

		/** the camera's right and up worked out from where it looks (its own up/left vectors aren't usable here) */
		Batch(Vec3 cam, float yaw, float pitch) {
			this.cam = cam;
			double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
			Vec3 f = new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
			Vec3 r = f.cross(new Vec3(0, 1, 0));
			if (r.lengthSqr() < 1e-6) r = new Vec3(-Math.cos(y), 0, -Math.sin(y));
			this.right = r.normalize();
			this.up = this.right.cross(f).normalize();
		}

		Buf buf(Kind k) { return bufs.computeIfAbsent(k, x -> new Buf()); }

		void vert(Kind k, Vec3 p, double u, double v, int param, int argb) {
			buf(k).add(p.x - cam.x, p.y - cam.y, p.z - cam.z, u + 2.0 * Math.max(0, param), v, argb);
		}

		void quad(Kind k, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int param, int argb) {
			vert(k, a, 0, 0, param, argb);
			vert(k, b, 1, 0, param, argb);
			vert(k, c, 1, 1, param, argb);
			vert(k, d, 0, 1, param, argb);
		}

		/** a real sphere (uv = longitude, latitude), like VowMOD's orbs */
		void sphere(Kind k, Vec3 c, double radius, double spin, int param, int argb) {
			if (argb >>> 24 == 0 || radius <= 0) return;
			int lons = 18, lats = 12;
			for (int j = 0; j < lats; j++) {
				double v0 = (double) j / lats, v1 = (double) (j + 1) / lats;
				double la0 = (v0 - 0.5) * Math.PI, la1 = (v1 - 0.5) * Math.PI;
				for (int i = 0; i < lons; i++) {
					double u0 = (double) i / lons, u1 = (double) (i + 1) / lons;
					double lo0 = u0 * Math.PI * 2 + spin, lo1 = u1 * Math.PI * 2 + spin;
					vert(k, c.add(pt(la0, lo0, radius)), u0, v0, param, argb);
					vert(k, c.add(pt(la0, lo1, radius)), u1, v0, param, argb);
					vert(k, c.add(pt(la1, lo1, radius)), u1, v1, param, argb);
					vert(k, c.add(pt(la1, lo0, radius)), u0, v1, param, argb);
				}
			}
		}

		static Vec3 pt(double lat, double lon, double r) {
			return new Vec3(Math.cos(lat) * Math.cos(lon) * r, Math.sin(lat) * r, Math.cos(lat) * Math.sin(lon) * r);
		}

		/** a square facing the camera, turned by rot (orbs are drawn as real spheres instead) */
		void billboard(Kind k, Vec3 c, double size, double rot, int param, int argb) {
			if (argb >>> 24 == 0 || size <= 0) return;
			if (k == Kind.ORB) { sphere(k, c, size * 0.3, 0, param, argb); return; }
			double h = size / 2, cs = Math.cos(rot) * h, sn = Math.sin(rot) * h;
			Vec3 ax = right.scale(cs).add(up.scale(sn)), ay = right.scale(-sn).add(up.scale(cs));
			quad(k, c.subtract(ax).subtract(ay), c.add(ax).subtract(ay), c.add(ax).add(ay), c.subtract(ax).add(ay), param, argb);
		}

		/** a square lying flat (on the ground), turned by yaw */
		void flat(Kind k, Vec3 c, double radius, double yaw, int param, int argb) {
			if (argb >>> 24 == 0 || radius <= 0) return;
			double cs = Math.cos(yaw) * radius, sn = Math.sin(yaw) * radius;
			Vec3 ax = new Vec3(cs, 0, sn), ay = new Vec3(-sn, 0, cs);
			quad(k, c.subtract(ax).subtract(ay), c.add(ax).subtract(ay), c.add(ax).add(ay), c.subtract(ax).add(ay), param, argb);
		}

		/** a square in the plane of ex/ey (both unit, at right angles) */
		void plane(Kind k, Vec3 c, Vec3 ex, Vec3 ey, double radius, int param, int argb) {
			if (argb >>> 24 == 0 || radius <= 0) return;
			Vec3 ax = ex.scale(radius), ay = ey.scale(radius);
			quad(k, c.subtract(ax).subtract(ay), c.add(ax).subtract(ay), c.add(ax).add(ay), c.subtract(ax).add(ay), param, argb);
		}

		/** a strip from a to b turned to face the camera (uv.x along it) */
		void beam(Kind k, Vec3 a, Vec3 b, double width, int param, int argb) {
			if (argb >>> 24 == 0 || width <= 0) return;
			Vec3 d = b.subtract(a);
			if (d.lengthSqr() < 1e-8) return;
			Vec3 mid = a.lerp(b, 0.5), toCam = cam.subtract(mid);
			Vec3 s = d.cross(toCam);
			if (s.lengthSqr() < 1e-8) s = d.cross(up);
			s = s.normalize().scale(width / 2);
			quad(k, a.subtract(s), b.subtract(s), b.add(s), a.add(s), param, argb);
		}

		/** a curved band: the points c + (ex cos a + ey sin a) * r for r from r0 (uv.y 0) to r1 (uv.y 1) */
		void arc(Kind k, Vec3 c, Vec3 ex, Vec3 ey, double r0, double r1, double a0, double a1, int segs, int param, int argb) {
			if (argb >>> 24 == 0) return;
			segs = Math.max(1, segs);
			for (int i = 0; i < segs; i++) {
				double f0 = (double) i / segs, f1 = (double) (i + 1) / segs;
				double b0 = a0 + (a1 - a0) * f0, b1 = a0 + (a1 - a0) * f1;
				Vec3 d0 = ex.scale(Math.cos(b0)).add(ey.scale(Math.sin(b0))), d1 = ex.scale(Math.cos(b1)).add(ey.scale(Math.sin(b1)));
				vert(k, c.add(d0.scale(r0)), f0, 0, param, argb);
				vert(k, c.add(d1.scale(r0)), f1, 0, param, argb);
				vert(k, c.add(d1.scale(r1)), f1, 1, param, argb);
				vert(k, c.add(d0.scale(r1)), f0, 1, param, argb);
			}
		}

		/** the side of an upright cylinder (uv.x around, uv.y up) */
		void cylinder(Kind k, Vec3 base, double radius, double height, int segs, int param, int argb) {
			if (argb >>> 24 == 0) return;
			for (int i = 0; i < segs; i++) {
				double f0 = (double) i / segs, f1 = (double) (i + 1) / segs;
				double b0 = f0 * Math.PI * 2, b1 = f1 * Math.PI * 2;
				Vec3 p0 = base.add(Math.cos(b0) * radius, 0, Math.sin(b0) * radius), p1 = base.add(Math.cos(b1) * radius, 0, Math.sin(b1) * radius);
				vert(k, p0, f0, 0, param, argb);
				vert(k, p1, f1, 0, param, argb);
				vert(k, p1.add(0, height, 0), f1, 1, param, argb);
				vert(k, p0.add(0, height, 0), f0, 1, param, argb);
			}
		}
	}

	// ------------------------------------------------------------------ helpers

	static int argb(int rgb, double a) { return ((int) Math.max(0, Math.min(255, a * 255)) << 24) | (rgb & 0xFFFFFF); }

	/** true when this is you seen from your own eyes (things wrapped round your body would fill the screen) */
	static boolean selfView(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && e == mc.player && !mc.gameRenderer.mainCamera().isDetached();
	}

	/** where an entity is between ticks */
	static Vec3 pos(Entity e, float pt) { return e.getPosition(pt); }

	static Vec3 chest(Entity e, float pt) { return e.getPosition(pt).add(0, e.getBbHeight() * 0.6, 0); }

	/** the blood red the Wrath shaders are tinted with */
	static final int BLOOD = 0xFF1A14, DARK_BLOOD = 0xB5020A;

	// ------------------------------------------------------------------ a ready-made shader sprite

	/** how a sprite sits: facing the camera, flat on the ground, or a beam between two points */
	enum Mode { BILL, FLAT, BEAM }

	/**
	 * One shader quad with a life: grows from s0 to s1 (easing out), fades from a0 to a1, can spin and can follow an
	 * entity. Most one-off flashes, rings, decals and sigils are one of these.
	 */
	static final class Sprite implements Effects.Effect, Shaded {
		final Kind kind;
		final Mode mode;
		Vec3 at, to;
		int follow = -1;
		Vec3 offset = Vec3.ZERO;
		double s0, s1, rot, spin;
		float a0 = 1, a1 = 0;
		int life, age, param, rgb, fadeIn;
		boolean done;

		Sprite(Kind kind, Mode mode, Vec3 at, int life, int rgb) {
			this.kind = kind;
			this.mode = mode;
			this.at = at;
			this.life = Math.max(1, life);
			this.rgb = rgb;
		}

		Sprite size(double from, double to) { s0 = from; s1 = to; return this; }

		Sprite alpha(float from, float to) { a0 = from; a1 = to; return this; }

		Sprite spin(double rot, double perTick) { this.rot = rot; this.spin = perTick; return this; }

		Sprite param(int p) { param = p; return this; }

		Sprite follow(Entity e, Vec3 off) { follow = e.getId(); offset = off; return this; }

		Sprite fadeIn(int ticks) { fadeIn = ticks; return this; }

		Sprite to(Vec3 b) { to = b; return this; }

		Sprite start() { Effects.later(this); return this; }

		@Override
		public boolean tick(ClientLevel level) { return !done && ++age < life; }

		@Override
		public void draw(Batch b, float pt, ClientLevel level) {
			double t = Math.min(1, (age + pt) / life);
			double e = 1 - (1 - t) * (1 - t);
			double s = s0 + (s1 - s0) * e;
			double a = a0 + (a1 - a0) * t;
			if (fadeIn > 0) a *= Math.min(1, (age + pt) / fadeIn);
			Vec3 c = at;
			if (follow >= 0) {
				Entity en = level.getEntity(follow);
				if (en == null) { done = true; return; }
				c = pos(en, pt).add(offset);
			}
			int col = argb(rgb, a);
			double r = rot + spin * (age + pt);
			switch (mode) {
				case BILL -> b.billboard(kind, c, s, r, param, col);
				case FLAT -> b.flat(kind, c, s, r, param, col);
				case BEAM -> b.beam(kind, c, to == null ? c : to, s, param, col);
			}
		}
	}

	static Sprite bill(Kind k, Vec3 at, int life, int rgb) { return new Sprite(k, Mode.BILL, at, life, rgb); }

	static Sprite flat(Kind k, Vec3 at, int life, int rgb) { return new Sprite(k, Mode.FLAT, at, life, rgb); }

	static Sprite beam(Kind k, Vec3 a, Vec3 b, int life, int rgb) { return new Sprite(k, Mode.BEAM, a, life, rgb).to(b); }

	/** a quick flash of light at a point: a glow, a starburst and an expanding halo */
	static void flash(Vec3 at, double size, int rgb, int life) {
		bill(Kind.GLOW, at, life, rgb).size(size, size * 0.6).alpha(1, 0).start();
		bill(Kind.GLOW, at, life + 2, rgb).param(1).size(size * 1.6, size * 2.2).alpha(0.9f, 0).spin(Math.random() * 6, 0.02).start();
	}

	/** a shockwave rolling over the ground */
	static void shock(Vec3 ground, double radius, int life, int rgb, int thick) {
		flat(Kind.RING, ground.add(0, 0.06, 0), life, rgb).size(radius * 0.15, radius).alpha(1, 0).param(thick).spin(Math.random() * 6, 0).start();
	}

	/** a pool of blood left on the ground that soaks away */
	static void pool(Vec3 ground, double radius, int life) {
		flat(Kind.BLOOD, ground.add(0, 0.03, 0), life, 0x9A0410).size(radius * 0.4, radius).alpha(0.95f, 0).param((int) (Math.random() * 900)).spin(Math.random() * 6, 0).start();
	}
}
