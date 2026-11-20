package dev.authoritysmp.mod.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** A glowing, fading, resizing particle built straight from code (colour, size and life chosen per spawn). */
public class FxParticle extends SingleQuadParticle {
	float size0, size1, alpha0, alpha1;
	boolean glow = true;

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
		TextureAtlasSprite s = Sprites.get(sprite);
		if (mc.level == null || s == null) return null;
		FxParticle p = new FxParticle(mc.level, x, y, z, dx, dy, dz, s);
		mc.particleEngine.add(p);
		return p;
	}

	public FxParticle color(float r, float g, float b) { setColor(r, g, b); return this; }

	public FxParticle size(float from, float to) { size0 = from; size1 = to; quadSize = from; return this; }

	public FxParticle fade(float from, float to) { alpha0 = from; alpha1 = to; setAlpha(from); return this; }

	public FxParticle life(int ticks) { setLifetime(Math.max(1, ticks)); return this; }

	public FxParticle gravity(float g) { this.gravity = g; return this; }

	public FxParticle drag(float f) { this.friction = f; return this; }

	public FxParticle physics(boolean on) { this.hasPhysics = on; return this; }

	public FxParticle unlit() { this.glow = false; return this; }

	@Override
	public void tick() {
		super.tick();
		float f = lifetime <= 0 ? 1 : Math.min(1f, (float) age / lifetime);
		quadSize = size0 + (size1 - size0) * f;
		setAlpha(alpha0 + (alpha1 - alpha0) * f);
	}

	/**
	 * Translucent like vanilla's, but the particles don't write depth: with vanilla's layer a faint particle in front
	 * (a clot's trail, when the clot flies away from you) hid the bright ones behind it, so whole clots looked
	 * see-through until they burst. Still hidden by blocks as before.
	 */
	static Layer LAYER = Layer.TRANSLUCENT;

	public static void init() {
		try {
			RenderPipeline pipe = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/fx_particle"))
					.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
					.withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
					.build());
			LAYER = new Layer(true, Layer.TRANSLUCENT.textureAtlasLocation(), pipe);
		} catch (Throwable t) {
			System.out.println("[AuthoritySMP] fx particle layer failed, using vanilla's: " + t);
			LAYER = Layer.TRANSLUCENT;
		}
	}

	@Override
	protected Layer getLayer() { return Layer.TRANSLUCENT; }

	@Override
	protected int getLightCoords(float partialTick) { return glow ? 0xF000F0 : super.getLightCoords(partialTick); }
}
