package dev.authoritysmp.mod.fx;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

import static dev.authoritysmp.mod.fx.Effects.p;
import static dev.authoritysmp.mod.fx.Effects.r;

/**
 * The Depths, the dark dimension under the overworld: the fall into it through black fog (with the world-loading
 * screen kept black so there's no break), and while you're down there a closing-in vignette, film grain, sounds
 * that shouldn't be there, and mythril and adamantine glinting in the dark.
 */
public final class DepthsFx {
	private DepthsFx() {}

	static final Identifier DEPTHS = Identifier.fromNamespaceAndPath("authority", "depths");
	static final Identifier VIGNETTE = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/depths_vignette.png");
	static final Identifier GRAIN = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/depths_grain.png");

	/** how black the screen is (0..1), and how long it stays fully black */
	static float black, prevBlack;
	static int hold;
	/** ticks spent in the Depths, and until the next thing you hear */
	static int inside, nextScare = 400, scareStep, scareKind;
	static Vec3 scareAt;
	static float dread, prevDread;

	/** the deep caves: the overworld under vanilla's old bottom (y -64), down to the bedrock at -256 */
	public static final double DEEP = -66;

	public static boolean inDepths() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel l = mc.level;
		return l != null && mc.player != null && l.dimension().identifier().getPath().equals("overworld") && mc.player.getY() < DEEP;
	}

	/** the plugin moved this player between the worlds (down = into the Depths) */
	public static void drop(boolean down) {
		hold = down ? 26 : 18;
		black = 1;
		prevBlack = 1;
	}

	/** keeps the world-loading screen black while falling between the worlds */
	public static boolean blackout() { return black > 0.05f || hold > 0; }

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		prevBlack = black;
		prevDread = dread;
		if (mc.level == null || mc.player == null) { black = 0; hold = 0; inside = 0; return; }
		double y = mc.player.getY();
		boolean depths = inDepths();
		// falling out of the bottom of the overworld: it goes black before the drop
		float want = 0;
		if (!depths && mc.level.dimension().identifier().getPath().equals("overworld") && y < mc.level.getMinY())
			want = (float) Math.min(1, (mc.level.getMinY() - y) / 30.0);
		if (hold > 0) { hold--; want = 1; }
		black += (want - black) * (want > black ? 0.35f : 0.06f);
		if (black < 0.003f) black = 0;
		if (!depths) { inside = 0; dread *= 0.9f; return; }
		inside++;
		// dread: deeper and darker = closer vignette and heavier grain
		int light = mc.level.getBrightness(LightLayer.BLOCK, mc.player.blockPosition().above());
		// it creeps in over the first 20 blocks down, then gets heavier the deeper you go
		float in = (float) Math.min(1, Math.max(0, (DEEP - y) / 20.0));
		float depth = (float) Math.min(1, Math.max(0, (DEEP - y) / 180.0));
		float target = in * (0.4f + 0.3f * depth + (light <= 2 ? 0.25f : light <= 6 ? 0.1f : 0f));
		dread += (target - dread) * 0.04f;
		scares(mc, light);
		sparkle(mc);
		biomeFx(mc);
	}

	// ------------------------------------------------------------------ sounds that shouldn't be there

	static SoundEvent sound(String id) { return SoundEvent.createVariableRangeEvent(Identifier.parse(id)); }

	static void play(Vec3 at, String id, float vol, float pitch) {
		Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, sound(id), SoundSource.AMBIENT, vol, pitch, false);
	}

	static void scares(Minecraft mc, int light) {
		var pl = mc.player;
		if (scareStep > 0) {
			// footsteps creeping up behind you, then nothing
			scareStep--;
			if (scareKind == 0 && scareStep % 9 == 0 && scareStep > 0) {
				Vec3 back = pl.getLookAngle().multiply(1, 0, 1).normalize().scale(-(2.5 + scareStep * 0.12));
				play(pl.position().add(back), "minecraft:block.deepslate.step", 0.55f, 0.6f + (float) r(0, 0.15));
			}
			if (scareKind == 1 && scareStep % 16 == 0) play(pl.position(), "minecraft:entity.warden.heartbeat", 0.9f, 0.8f);
			return;
		}
		if (inside < 200 || --nextScare > 0) return;
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		nextScare = 700 + rnd.nextInt(1600) - (light <= 2 ? 400 : 0);
		Vec3 far = pl.position().add(r(-1, 1) * 28, r(-4, 4), r(-1, 1) * 28);
		switch (rnd.nextInt(7)) {
			case 0 -> { scareKind = 0; scareStep = 54; }
			case 1 -> { scareKind = 1; scareStep = 64; }
			case 2 -> play(far, "minecraft:entity.warden.ambient", 0.35f, 0.55f);
			case 3 -> play(far, "minecraft:entity.ghast.scream", 0.25f, 0.45f);
			case 4 -> play(far, "minecraft:entity.enderman.stare", 0.18f, 0.5f);
			case 5 -> play(far, "minecraft:block.sculk_shrieker.shriek", 0.2f, 0.5f);
			default -> play(pl.position().add(pl.getLookAngle().scale(-1.5)), "minecraft:ambient.soul_sand_valley.additions", 0.8f, 0.6f);
		}
	}

	// ------------------------------------------------------------------ ores glinting in the dark

	static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

	/** 1 palladium, 2 mythril, 3 adamantine, 0 not an ore */
	public static int ore(BlockState s) {
		if (!s.is(Blocks.MUSHROOM_STEM)) return 0;
		if (!s.getValue(BlockStateProperties.UP) || !s.getValue(BlockStateProperties.DOWN) || !s.getValue(BlockStateProperties.WEST)) return 0;
		boolean n = !s.getValue(BlockStateProperties.NORTH), e = !s.getValue(BlockStateProperties.EAST), so = !s.getValue(BlockStateProperties.SOUTH);
		if (n && !e && !so) return 1;
		if (n && e && !so) return 2;
		if (n && e && so) return 3;
		return 0;
	}

	static void sparkle(Minecraft mc) {
		ClientLevel level = mc.level;
		BlockPos c = mc.player.blockPosition();
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		for (int i = 0; i < 260; i++) {
			POS.set(c.getX() + rnd.nextInt(-14, 15), c.getY() + rnd.nextInt(-10, 11), c.getZ() + rnd.nextInt(-14, 15));
			int o = ore(level.getBlockState(POS));
			if (o == 0 || (o == 1 && rnd.nextInt(3) != 0)) continue;
			// a glint on a random face that's open to the air
			for (int t = 0; t < 3; t++) {
				var dir = net.minecraft.core.Direction.values()[rnd.nextInt(6)];
				if (!level.getBlockState(POS.relative(dir)).isAir()) continue;
				Vec3 at = Vec3.atCenterOf(POS).add(dir.getStepX() * 0.55 + r(-0.35, 0.35) * (dir.getStepX() == 0 ? 1 : 0),
						dir.getStepY() * 0.55 + r(-0.35, 0.35) * (dir.getStepY() == 0 ? 1 : 0),
						dir.getStepZ() * 0.55 + r(-0.35, 0.35) * (dir.getStepZ() == 0 ? 1 : 0));
				FxParticle q = p(o == 3 ? "glow" : "spark", at, new Vec3(0, o == 3 ? 0.004 : o == 1 ? 0.012 : 0, 0));
				if (q != null) {
					if (o == 1) q.color(1f, 0.55f, 0.25f).size(0.12f, 0f).fade(0.9f, 0f).life(14 + rnd.nextInt(8));
					else if (o == 2) q.color(0.6f, 1f, 0.78f).size(0.16f, 0f).fade(1f, 0f).life(10 + rnd.nextInt(8));
					else q.color(1f, 0.25f, 0.55f).size(0.22f, 0.05f).fade(0.85f, 0f).life(18 + rnd.nextInt(10));
				}
				break;
			}
		}
	}

	// ------------------------------------------------------------------ each cave biome's own feel

	static final Identifier GLOW = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/depths_glow.png");
	/** the colour glowing in from the screen's edges, and how strongly (eased towards the biome you're in) */
	static float tintR, tintG, tintB, tintA, prevTintA;
	static String biome = "";

	static String biomeAt(Minecraft mc) {
		var key = mc.level.getBiome(mc.player.blockPosition()).unwrapKey();
		if (key.isEmpty() || !key.get().identifier().getNamespace().equals("authority")) return "";
		return key.get().identifier().getPath();
	}

	static void biomeFx(Minecraft mc) {
		biome = biomeAt(mc);
		ThreadLocalRandom r = ThreadLocalRandom.current();
		Vec3 me = mc.player.position();
		float[] t = switch (biome) {
			case "glowshroom_grotto" -> new float[] {0.2f, 0.55f, 1f, 0.38f};
			case "crystal_hollows" -> new float[] {0.75f, 0.35f, 1f, 0.3f};
			case "magma_rift" -> new float[] {1f, 0.35f, 0.08f, 0.32f};
			case "frozen_abyss" -> new float[] {0.75f, 0.9f, 1f, 0.35f};
			case "sulfur_pits" -> new float[] {0.95f, 0.85f, 0.2f, 0.3f};
			case "sculk_hive" -> new float[] {0.1f, 0.75f, 0.8f, 0.12f + 0.2f * (float) Math.max(0, Math.sin(inside * 0.07))};
			case "weeping_grotto" -> new float[] {0.9f, 0.05f, 0.1f, 0.18f + 0.12f * (float) Math.max(0, Math.sin(inside * 0.05))};
			case "jungle_depths", "rotting_gardens" -> new float[] {0.3f, 0.7f, 0.25f, 0.18f};
			case "pale_burrows", "marble_halls" -> new float[] {0.9f, 0.9f, 0.85f, 0.12f};
			case "granite_halls" -> new float[] {0.9f, 0.45f, 0.35f, 0.14f};
			case "sandstone_crypts" -> new float[] {0.95f, 0.75f, 0.4f, 0.16f};
			case "obsidian_maw" -> new float[] {0.55f, 0.15f, 0.9f, 0.2f};
			default -> new float[] {tintR, tintG, tintB, 0f};
		};
		prevTintA = tintA;
		tintR += (t[0] - tintR) * 0.05f; tintG += (t[1] - tintG) * 0.05f; tintB += (t[2] - tintB) * 0.05f;
		tintA += (t[3] - tintA) * 0.04f;
		// motes drifting round you
		int n = switch (biome) { case "glowshroom_grotto" -> 4; case "crystal_hollows", "magma_rift", "frozen_abyss", "jungle_depths" -> 2; case "sulfur_pits", "pale_burrows" -> 1; default -> 0; };
		for (int i = 0; i < n; i++) {
			Vec3 at = me.add(r(-9, 9), r(-2, 5), r(-9, 9));
			if (!mc.level.getBlockState(BlockPos.containing(at)).isAir()) continue;
			FxParticle q;
			switch (biome) {
				case "glowshroom_grotto" -> {
					q = p(r.nextInt(4) == 0 ? "spark" : "glow", at, new Vec3(r(-0.01, 0.01), r(0.004, 0.02), r(-0.01, 0.01)));
					if (q != null) q.color(0.3f, 0.65f + (float) r(0, 0.3), 1f).size((float) r(0.06, 0.16), 0f).fade(0.95f, 0f).life(40 + r.nextInt(40));
				}
				case "crystal_hollows" -> {
					q = p("spark", at, Vec3.ZERO);
					if (q != null) q.color(0.85f, 0.55f, 1f).size((float) r(0.08, 0.2), 0f).fade(1f, 0f).life(12 + r.nextInt(10));
				}
				case "magma_rift" -> {
					q = p("glow", at.add(0, -3, 0), new Vec3(r(-0.01, 0.01), r(0.03, 0.08), r(-0.01, 0.01)));
					if (q != null) q.color(1f, (float) r(0.3, 0.6), 0.1f).size((float) r(0.05, 0.12), 0f).fade(1f, 0f).life(30 + r.nextInt(30));
				}
				case "frozen_abyss" -> {
					q = p("glow", at.add(0, 4, 0), new Vec3(r(-0.02, 0.02), -r(0.02, 0.05), r(-0.02, 0.02)));
					if (q != null) q.color(0.95f, 0.98f, 1f).size((float) r(0.05, 0.1), 0.03f).fade(0.9f, 0.2f).life(60).physics(true);
				}
				case "jungle_depths" -> {
					q = p("glow", at, new Vec3(r(-0.01, 0.01), r(-0.01, 0.01), r(-0.01, 0.01)));
					if (q != null) q.color(0.6f, 1f, 0.3f).size(0.07f, 0f).fade(r.nextInt(3) == 0 ? 1f : 0.4f, 0f).life(30 + r.nextInt(30));
				}
				case "sulfur_pits" -> {
					q = p("smoke", at.add(0, -2, 0), new Vec3(0, 0.01, 0));
					if (q != null) q.color(0.9f, 0.85f, 0.3f).size(0.6f, 2f).fade(0.15f, 0f).life(60).unlit();
				}
				default -> {
					q = p("glow", at, new Vec3(0, -0.005, 0));
					if (q != null) q.color(0.95f, 0.95f, 0.9f).size(0.06f, 0f).fade(0.6f, 0f).life(50);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the screen

	/** under the whole HUD: the darkness closing in and a faint grain (never over the hotbar, F3 or the elixir bar) */
	public static void renderUnder(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (!inDepths()) return;
		float pt = delta.getGameTimeDeltaPartialTick(false);
		int w = g.guiWidth(), h = g.guiHeight();
		float d = prevDread + (dread - prevDread) * pt;
		int va = Math.min(255, (int) (255 * Math.min(1, d * 1.15f)));
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, w, h, 256, 256, 256, 256, va << 24);
		// very light grain that only shifts a few times a second
		if (Minecraft.getInstance().level.getGameTime() % 3 == 0) { grainX = ThreadLocalRandom.current().nextInt(128); grainY = ThreadLocalRandom.current().nextInt(128); }
		int ga = (int) (4 + 6 * d);
		g.blit(RenderPipelines.GUI_TEXTURED, GRAIN, 0, 0, grainX, grainY, w, h, w, h, 128, 128, (ga << 24) | 0xFFFFFF);
		// the biome's colour glowing in from the edges
		float ta = prevTintA + (tintA - prevTintA) * pt;
		if (ta > 0.01f) {
			int argb = (Math.min(255, (int) (ta * 255)) << 24) | ((int) (tintR * 255) << 16) | ((int) (tintG * 255) << 8) | (int) (tintB * 255);
			g.blit(RenderPipelines.GUI_TEXTURED, GLOW, 0, 0, 0f, 0f, w, h, 256, 256, 256, 256, argb);
		}
	}

	static int grainX, grainY;

	/** over everything: the black of the fall between the worlds */
	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		float pt = delta.getGameTimeDeltaPartialTick(false);
		float b = prevBlack + (black - prevBlack) * pt;
		if (b > 0.003f) g.fill(0, 0, g.guiWidth(), g.guiHeight(), (Math.min(255, (int) (b * 255)) << 24));
	}

	/** drawn instead of the world-loading screen while falling between the worlds */
	public static void renderBlack(GuiGraphicsExtractor g) {
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
	}
}
