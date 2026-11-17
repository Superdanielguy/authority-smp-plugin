package dev.authoritysmp.mod.fx;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Screen shake and the red vignette / flash. */
public final class ScreenFx {
	static final Identifier VIGNETTE = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/vignette.png");

	/** current shake strength in degrees */
	public static float shake;
	/** red vignette held by a charge (0..1) */
	static float vignette, vignetteHold;
	/** quick red edge flash (0..1) */
	static float flash;
	static int color = 0xC00010;

	private ScreenFx() {}

	public static void addShake(float s) { shake = Math.min(4f, Math.max(shake, s)); }

	public static void holdVignette(float v) { holdVignette(v, 0xC00010); }

	public static void flash(float f) { flash(f, 0xC00010); }

	/** the vignette in a colour (0xRRGGBB); the strongest request this tick picks the colour */
	public static void holdVignette(float v, int rgb) {
		if (v >= vignetteHold) color = rgb;
		vignetteHold = Math.max(vignetteHold, v);
	}

	public static void flash(float f, int rgb) {
		if (f >= flash) color = rgb;
		flash = Math.min(1f, Math.max(flash, f));
	}

	public static void tick() {
		shake *= 0.82f;
		if (shake < 0.02f) shake = 0;
		vignette += (vignetteHold - vignette) * 0.25f;
		vignetteHold = 0;
		flash *= 0.84f;
		if (flash < 0.01f) flash = 0;
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		float a = Math.max(vignette, flash);
		if (a <= 0.01f) return;
		int alpha = Math.min(255, (int) (a * 255));
		int argb = (alpha << 24) | color;
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(), argb);
	}
}
