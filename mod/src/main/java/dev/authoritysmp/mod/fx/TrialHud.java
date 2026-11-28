package dev.authoritysmp.mod.fx;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static dev.authoritysmp.mod.fx.Effects.p;
import static dev.authoritysmp.mod.fx.Effects.r;

/**
 * A shrine trial as you see it (70 from the server, every quarter second while you're near one):
 * the wall of light round the arena, the world taking on the shrine's colour while you're sealed in, and the trial's
 * HUD (the phase, its pips, the clock against the shrine's par, what's left to kill, a boss bar, and the big banners).
 */
public final class TrialHud {
	private TrialHud() {}

	// what the server last said
	static int role = 3, style, palette = 0xFFD98A, stage, phase, phases, elapsed, par, limit, mobs, bossRgb, reward, got, bonus, alertId = -1;
	static Vec3 center;
	static float radius, bossFrac = -1, lost;
	static String title = "", sub = "", bossName = "", alert = "", owner = "";
	static long lastPacket;

	// on our side
	static int age, phaseShownAt, alertAt = -999, endAt = -999, lastPhase = -1, endStage;
	static float shownBoss = -1, trailBoss = -1, presence;
	/** the meadow's sky (0 none, 1 clear blue, 3 rot, 4 eclipse) and how far it has faded in; read by the fog mixin */
	static int sky, skyShown;
	public static float skyK;
	static final ShaderQuad[] SKYQ = new ShaderQuad[48];

	/** inside the meadow, under its sky */
	public static boolean underSky() { return skyK > 0.02f; }

	static void skyTick(Minecraft mc) {
		boolean want = sky > 0 && sealed() && stage < 4;
		if (want) skyShown = sky;
		skyK += ((want ? 1 : 0) - skyK) * (want ? 0.035f : 0.06f);
		if (skyK < 0.01f) {
			skyK = 0;
			for (int i = 0; i < SKYQ.length; i++) if (SKYQ[i] != null) { SKYQ[i].remove(); SKYQ[i] = null; }
			return;
		}
		Vec3 cam = mc.player.getEyePosition();
		double R = 150;
		int fadeB = Math.max(0, Math.min(255, (int) (skyK * 255)));
		for (int i = 0; i < SKYQ.length; i++) {
			double y = 1 - (i + 0.5) * 2.0 / SKYQ.length, rad = Math.sqrt(Math.max(0, 1 - y * y)), phi = i * 2.39996323;
			Vec3 d = new Vec3(Math.cos(phi) * rad, y, Math.sin(phi) * rad);
			ShaderQuad q = SKYQ[i];
			if (q == null || !q.isAlive()) {
				q = ShaderQuad.spawn(ShaderQuad.TRIALSKY, cam.x + d.x * R, cam.y + d.y * R, cam.z + d.z * R);
				if (q == null) break;
				q.size((float) (R * 0.62));
				SKYQ[i] = q;
			}
			q.data((skyShown << 16) | (fadeB << 8), i);
			q.jumpTo(cam.x + d.x * R, cam.y + d.y * R, cam.z + d.z * R);
		}
	}
	/** how strongly the world is tinted (0..1), and towards which colour; read by the lightmap mixin */
	public static float tintK;
	public static float tr = 1, tg = 1, tb = 1;

	static String readUtf(ByteBuffer b) {
		int n = b.getShort() & 0xFFFF;
		byte[] s = new byte[n];
		b.get(s);
		return new String(s, StandardCharsets.UTF_8);
	}

	static void state(ByteBuffer b) {
		int newRole = b.get() & 0xFF;
		Vec3 c = Effects.vec(b);
		float rad = b.getFloat();
		int st = b.get();
		int pal = b.getInt();
		int sg = b.get();
		int ph = b.get(), phs = b.get();
		String ti = readUtf(b), su = readUtf(b);
		int el = b.getInt(), pr = b.getInt(), lim = b.getInt();
		int left = b.getShort();
		float bf = b.getFloat();
		String bn = readUtf(b);
		int brgb = b.getInt();
		int rw = b.getInt(), gt = b.getInt(), bo = b.getInt();
		int aid = b.getInt();
		String al = readUtf(b);
		String ow = readUtf(b);
		float lo = b.getFloat();
		int sk = b.remaining() >= 1 ? b.get() : 0;
		lastPacket = System.currentTimeMillis();
		if (newRole == 3) {
			// it's over (for us)
			if (role <= 1 && endAt < age - 200) { endAt = age; endStage = sg == 4 ? 4 : 5; }
			role = 3;
			return;
		}
		if (role == 3 && newRole <= 1) { phaseShownAt = age; lastPhase = -1; }
		role = newRole; center = c; radius = rad; style = st; palette = pal; stage = sg; phase = ph; phases = phs;
		title = ti; sub = su; elapsed = el; par = pr; limit = lim; mobs = left; bossFrac = bf; bossName = bn; bossRgb = brgb;
		reward = rw; got = gt; bonus = bo; owner = ow; lost = lo; sky = sk;
		if (ph != lastPhase) { lastPhase = ph; phaseShownAt = age; }
		if (aid != alertId) {
			boolean first = alertId == -1;
			alertId = aid;
			alert = al;
			if (!first && !al.isEmpty() && role <= 1) alertAt = age;
		}
		if ((sg == 4 || sg == 5) && endAt < age - 200 && role <= 1) { endAt = age; endStage = sg; }
	}

	static boolean sealed() { return role <= 1 && center != null && System.currentTimeMillis() - lastPacket < 3000; }

	static float[] rgb(int c) { return new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f}; }

	// ------------------------------------------------------------------ the veil (75): the world dissolving round you

	static int veilPhase, veilRgb = 0xFFFFFF, veilAge, veilLen = 30;
	static float white;

	static void veil(ByteBuffer b) {
		veilPhase = b.get();
		veilRgb = b.getInt();
		veilLen = Math.max(1, b.getInt());
		veilAge = 0;
		if (veilPhase == 2) { white = 1; ScreenFx.addShake(1.5f); }
	}

	static void veilTick(Minecraft mc) {
		if (veilPhase == 0) { white = Math.max(0, white - 0.05f); return; }
		veilAge++;
		float[] c = rgb(veilRgb);
		Vec3 me = mc.player.position();
		var level = mc.level;
		if (veilPhase == 1) {
			// the world comes apart: the ground lifts away in pieces and light rises out of it, faster and faster
			float k = Math.min(1, veilAge / (float) veilLen);
			white = Math.max(white, k * k * k);
			int n = (int) (6 + 30 * k);
			for (int i = 0; i < n; i++) {
				double a = r(0, Math.PI * 2), d = r(1.5, 4 + 18 * k);
				double x = me.x + Math.cos(a) * d, z = me.z + Math.sin(a) * d;
				net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(x, me.y - 0.5, z);
				for (int dy = 0; dy < 4 && level.getBlockState(bp).isAir(); dy++) bp = bp.below();
				var st = level.getBlockState(bp);
				if (!st.isAir() && i % 2 == 0)
					level.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, st),
							x, bp.getY() + 1.05, z, r(-0.1, 0.1), r(0.3, 0.9) * (0.4 + k), r(-0.1, 0.1));
				FxParticle q = p(i % 3 == 0 ? "spark" : "glow", new Vec3(x, bp.getY() + 1 + r(0, 2), z), new Vec3(0, r(0.1, 0.4) * (0.5 + k), 0));
				if (q != null) q.color(c[0], c[1], c[2]).size(0.12f, 0f).fade(0.9f, 0f).life((int) r(14, 28));
			}
			ScreenFx.addShake(0.3f + 1.2f * k);
			// held white until we arrive (or give up after a few seconds)
			if (veilAge > veilLen + 100) veilPhase = 0;
		} else {
			// arriving: the light falls back down and settles into the world round you, a ripple running outwards
			float k = Math.min(1, veilAge / (float) veilLen);
			white = Math.max(0, 1 - k * 1.3f);
			double ring = 3 + k * 30;
			for (int i = 0; i < 24; i++) {
				double a = r(0, Math.PI * 2);
				Vec3 at = new Vec3(me.x + Math.cos(a) * ring, me.y + r(0, 0.4), me.z + Math.sin(a) * ring);
				FxParticle q = p("glow", at, new Vec3(0, r(0.02, 0.08), 0));
				if (q != null) q.color(c[0], c[1], c[2]).size(0.16f, 0f).fade(0.85f * (1 - k), 0f).life(14);
			}
			for (int i = 0; i < 10; i++) {
				Vec3 at = me.add(r(-14, 14), r(6, 14), r(-14, 14));
				FxParticle q = p(i % 3 == 0 ? "spark" : "glow", at, new Vec3(0, -r(0.25, 0.5), 0));
				if (q != null) q.color(c[0], c[1], c[2]).size(0.1f, 0.02f).fade(0.9f, 0f).life((int) r(16, 30));
			}
			if (veilAge >= veilLen) veilPhase = 0;
		}
	}

	/** every client tick: the wall, the tint, the air */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		age++;
		if (mc.player != null && mc.level != null && !mc.isPaused()) { veilTick(mc); skyTick(mc); }
		else if (mc.level == null) { /* loading the next world: keep the white up */ }
		boolean near = role <= 2 && center != null && System.currentTimeMillis() - lastPacket < 3000;
		if (!near && role != 3 && System.currentTimeMillis() - lastPacket > 3000) role = 3;
		presence += ((near ? 1 : 0) - presence) * 0.05f;
		// the world's colour: only for those sealed in
		float want = sealed() && stage < 4 ? 1 : 0;
		tintK += (want - tintK) * (want > tintK ? 0.03f : 0.02f);
		if (tintK < 0.002f) tintK = 0;
		float[] t = switch (style) {
			case 1 -> new float[]{0.78f, 0.95f, 1.12f};
			case 2 -> new float[]{0.86f, 0.58f, 1.12f};
			case 3 -> new float[]{1.18f, 0.5f, 0.42f};
			default -> new float[]{1.1f, 0.9f, 0.6f};
		};
		tr += (t[0] - tr) * 0.05f; tg += (t[1] - tg) * 0.05f; tb += (t[2] - tb) * 0.05f;
		if (sealed() && stage < 4) ScreenFx.holdVignette(style == 3 ? 0.38f : 0.22f, style == 3 ? 0xB01A10 : palette);
		if (mc.level == null || mc.player == null || mc.isPaused() || presence < 0.05f || center == null) return;
		wall(mc);
		if (sealed() && stage < 4) air(mc);
	}

	/** the wall of light: streaks rising along the ring, thickest where you're looking at it from */
	static void wall(Minecraft mc) {
		if (role == 2 && sky > 0) { mist(mc); return; }
		float[] c = rgb(style == 3 ? 0xFF5A3A : palette);
		Vec3 me = mc.player.position();
		double toMe = Math.atan2(me.z - center.z, me.x - center.x);
		double dist = Math.hypot(me.x - center.x, me.z - center.z);
		int n = (int) (10 * presence);
		for (int i = 0; i < n; i++) {
			// most near you, some all the way round
			double a = i < n * 0.65 ? toMe + r(-0.9, 0.9) : r(0, Math.PI * 2);
			double x = center.x + Math.cos(a) * radius, z = center.z + Math.sin(a) * radius;
			double y = Math.max(center.y - 2, me.y - 3) + r(-0.5, 1.5);
			FxParticle q = p(i % 3 == 0 ? "spark" : "glow", new Vec3(x, y, z), new Vec3(0, r(0.12, 0.3), 0));
			if (q != null) q.color(c[0], c[1], c[2]).size(i % 3 == 0 ? 0.05f : 0.09f, 0f).fade(0.85f * presence, 0f).life((int) r(16, 34));
		}
		// close to it: it shimmers like a sheet of glass
		if (dist > radius - 3.5 && dist < radius + 3.5) {
			for (int i = 0; i < 3; i++) {
				double a = toMe + r(-0.25, 0.25);
				Vec3 at = new Vec3(center.x + Math.cos(a) * radius, me.y + r(-0.5, 2.5), center.z + Math.sin(a) * radius);
				FxParticle q = p("glow", at, new Vec3(0, r(0.0, 0.03), 0));
				if (q != null) q.color(c[0], c[1], c[2]).size(0.22f, 0.05f).fade(0.35f, 0f).life((int) r(10, 20));
			}
		}
		// the ground line
		if (age % 2 == 0) {
			for (int i = 0; i < 4; i++) {
				double a = toMe + r(-1.2, 1.2);
				Vec3 at = new Vec3(center.x + Math.cos(a) * radius, Math.max(center.y, me.y - 1.5) + 0.1, center.z + Math.sin(a) * radius);
				FxParticle q = p("glow", at, Vec3.ZERO);
				if (q != null) q.color(c[0], c[1], c[2]).size(0.14f, 0.1f).fade(0.7f * presence, 0f).life(12);
			}
		}
	}

	/** from outside a meadow: a wall of white mist, the same white as the Spirit World, so nothing inside shows */
	static void mist(Minecraft mc) {
		Vec3 me = mc.player.position();
		double toMe = Math.atan2(me.z - center.z, me.x - center.x);
		double dist = Math.hypot(me.x - center.x, me.z - center.z);
		if (dist > radius + 40) return;
		int n = (int) (34 * presence);
		for (int i = 0; i < n; i++) {
			double a = toMe + r(-1, 1) * Math.min(1.2, 30 / Math.max(10, radius));
			double rr = radius + r(0.5, 2.5);
			Vec3 at = new Vec3(center.x + Math.cos(a) * rr, me.y + r(-4, 14), center.z + Math.sin(a) * rr);
			FxParticle q = p("glow", at, new Vec3(r(-0.01, 0.01), r(0, 0.01), r(-0.01, 0.01)));
			if (q != null) q.color(1f, 1f, 1f).size((float) r(2.5, 4), (float) r(3, 4.5)).fade(0.95f, 0.6f).life((int) r(16, 26)).unlit();
		}
	}

	/** inside: motes of the shrine's light drift round you (ash, when it's foul) */
	static void air(Minecraft mc) {
		float[] c = rgb(style == 3 ? 0xFF6A3A : palette);
		Vec3 me = mc.player.position();
		for (int i = 0; i < 2; i++) {
			Vec3 at = me.add(r(-8, 8), r(-1, 5), r(-8, 8));
			boolean ash = style == 2 || style == 3;
			FxParticle q = p(ash ? "smoke" : "glow", at, new Vec3(r(-0.01, 0.01), ash ? -r(0.01, 0.03) : r(0.005, 0.02), r(-0.01, 0.01)));
			if (q == null) continue;
			if (ash) q.color(0.12f, 0.06f, 0.14f).size(0.12f, 0.2f).fade(0.5f, 0f).life((int) r(40, 80)).unlit();
			else q.color(c[0], c[1], c[2]).size(0.05f, 0f).fade(0.8f, 0f).life((int) r(40, 80));
		}
	}

	// ------------------------------------------------------------------ the HUD

	static int argb(int rgb, float a) { return (Math.max(0, Math.min(255, (int) (a * 255))) << 24) | (rgb & 0xFFFFFF); }

	static int mix(int a, int b, float k) {
		int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
		int g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
		int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
		return (r << 16) | (g << 8) | bl;
	}

	/** centred text with a shadow */
	static void ctext(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, String s, int x, int y, int col, boolean shadow) {
		g.text(font, s, x - font.width(s) / 2, y, col, shadow);
	}

	static String clock(int ticks) {
		int s = Math.max(0, ticks) / 20;
		return (s / 60) + ":" + String.format("%02d", s % 60);
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		int w = g.guiWidth(), h = g.guiHeight();
		var font = mc.font;
		int top = dev.authoritysmp.mod.tree.ElixirHud.height(w) + 4;
		int accent = style == 3 ? 0xFF5A3A : palette;
		boolean live = sealed() && stage < 4;

		if (live) {
			float in = Math.min(1, (age - phaseShownAt + 1) / 12f);
			int cx = w / 2;
			// the phase, with pips for each one
			String head = title;
			int tw = font.width(head);
			g.fillGradient(cx - tw / 2 - 30, top, cx + tw / 2 + 30, top + 13, argb(0x000000, 0f), argb(0x000000, 0f));
			g.fill(cx - tw / 2 - 24, top + 6, cx - tw / 2 - 6, top + 7, argb(accent, 0.55f * in));
			g.fill(cx + tw / 2 + 6, top + 6, cx + tw / 2 + 24, top + 7, argb(accent, 0.55f * in));
			ctext(g, font, head, cx, top + 2, argb(mix(accent, 0xFFFFFF, 0.35f), in), true);
			int pw = phases * 8;
			for (int i = 0; i < phases; i++) {
				int x = cx - pw / 2 + i * 8 + 2;
				int y = top + 14;
				boolean done = i < phase - 1, cur = i == phase - 1;
				int col = done ? accent : cur ? mix(accent, 0xFFFFFF, 0.5f + 0.5f * (float) Math.sin(age * 0.2)) : 0x3A3A44;
				g.fill(x + 1, y, x + 3, y + 1, argb(col, 0.95f));
				g.fill(x, y + 1, x + 4, y + 3, argb(col, 0.95f));
				g.fill(x + 1, y + 3, x + 3, y + 4, argb(col, 0.95f));
			}
			// the clock against par
			int bw = 150, bx = cx - bw / 2, by = top + 22;
			g.fill(bx - 1, by - 1, bx + bw + 1, by + 4, argb(0x000000, 0.55f));
			float k = Math.min(1, elapsed / (float) Math.max(1, limit));
			float parK = Math.min(1, par / (float) Math.max(1, limit));
			int fillW = (int) (bw * k);
			boolean over = elapsed > par;
			int c1 = over ? 0xFF8A3A : accent, c2 = over ? 0xFF3A2A : mix(accent, 0xFFFFFF, 0.4f);
			if (fillW > 0) g.fillGradient(bx, by, bx + fillW, by + 3, argb(c2, 0.95f), argb(c1, 0.95f));
			int pmx = bx + (int) (bw * parK);
			g.fill(pmx, by - 2, pmx + 1, by + 5, argb(0xFFFFFF, 0.9f));
			String left = clock(elapsed);
			String right = over ? "§c" + clock(limit - elapsed) + " left" : "par " + clock(par);
			g.text(font, left, bx, by + 6, argb(over ? 0xFF8A6A : 0xE8E8F0, 0.95f), true);
			g.text(font, right, bx + bw - font.width(right), by + 6, argb(over ? 0xFF8A6A : 0xB8B8C8, 0.9f), true);
			String rem = mobs > 0 ? "✦ " + mobs + " remain" : stage == 3 ? "the shrine breathes" : "";
			if (!rem.isEmpty()) ctext(g, font, rem, cx, by + 6, argb(0xD8D8E8, 0.85f), true);
			int y = by + 18;
			// the phase's line, for a few seconds
			float subA = Math.max(0, Math.min(1, (120 - (age - phaseShownAt)) / 30f));
			if (subA > 0 && !sub.isEmpty()) { ctext(g, font, "§o" + sub, cx, y, argb(0xC8C8D8, subA), true); y += 11; }
			if (role == 1) { ctext(g, font, "§c§lINTRUDER §7in " + owner + "'s trial · the shrine gives you nothing", cx, y, argb(0xFFFFFF, 0.95f), true); y += 11; }
			// a boss bar
			if (bossFrac >= 0) {
				if (shownBoss < 0) { shownBoss = bossFrac; trailBoss = bossFrac; }
				shownBoss += (bossFrac - shownBoss) * 0.3f;
				trailBoss = trailBoss > shownBoss ? trailBoss - 0.004f : shownBoss;
				int bbw = 220, bbx = cx - bbw / 2, bby = y + 10;
				ctext(g, font, bossName, cx, y, argb(mix(bossRgb, 0xFFFFFF, 0.3f), 1f), true);
				g.fill(bbx - 2, bby - 2, bbx + bbw + 2, bby + 7, argb(0x000000, 0.65f));
				g.fill(bbx - 1, bby - 1, bbx + bbw + 1, bby + 6, argb(mix(bossRgb, 0x000000, 0.7f), 0.9f));
				g.fill(bbx, bby, bbx + (int) (bbw * trailBoss), bby + 5, argb(0xFFFFFF, 0.55f));
				g.fillGradient(bbx, bby, bbx + (int) (bbw * shownBoss), bby + 5, argb(mix(bossRgb, 0xFFFFFF, 0.35f), 1f), argb(bossRgb, 1f));
				for (int i = 1; i < 10; i++) g.fill(bbx + bbw * i / 10, bby, bbx + bbw * i / 10 + 1, bby + 5, argb(0x000000, 0.35f));
			} else shownBoss = -1;
		}

		// the big banner in the middle of the screen
		int since = age - alertAt;
		if (since >= 0 && since < 70 && !alert.isEmpty()) {
			float a = since < 6 ? since / 6f : since > 50 ? (70 - since) / 20f : 1f;
			float s = 2.4f - Math.min(1, since / 8f) * 0.4f;
			int y = (int) (h * 0.3);
			g.pose().pushMatrix();
			g.pose().translate(w / 2f, y);
			g.pose().scale(s, s);
			int tw = font.width(alert);
			g.fill(-tw / 2 - 40, 3, -tw / 2 - 8, 4, argb(accent, a * 0.8f));
			g.fill(tw / 2 + 8, 3, tw / 2 + 40, 4, argb(accent, a * 0.8f));
			ctext(g, font, alert, 0, 0, argb(mix(accent, 0xFFFFFF, 0.45f), a), true);
			g.pose().popMatrix();
		}

		// the ending
		int es = age - endAt;
		if (es >= 0 && es < 120) {
			float a = es < 10 ? es / 10f : es > 90 ? (120 - es) / 30f : 1f;
			boolean won = endStage == 4;
			String big = won ? "ᴛʀɪᴀʟ ᴄʟᴇᴀʀᴇᴅ" : "ᴛʜᴇ ᴛʀɪᴀʟ ɪs ʟᴏsᴛ";
			int col = won ? mix(palette, 0xFFFFFF, 0.4f) : 0xFF5A4A;
			int y = (int) (h * 0.36);
			g.pose().pushMatrix();
			g.pose().translate(w / 2f, y);
			float s = 3f - Math.min(1, es / 10f) * 0.6f;
			g.pose().scale(s, s);
			ctext(g, font, big, 0, 0, argb(col, a), true);
			g.pose().popMatrix();
			if (won && got + bonus > 0) {
				String line = "+" + got + "⌀" + (bonus > 0 ? "   §6§lSWIFT §e+" + bonus + "⌀" : "") + (lost > 0 ? "   §c(the Gleaners took some)" : "");
				ctext(g, font, line, w / 2, y + 26, argb(0xFFE27A, a), true);
				ctext(g, font, "cleared in " + clock(elapsed) + " · par " + clock(par), w / 2, y + 38, argb(0xC8C8D8, a * 0.9f), true);
			}
		}
		// the veil over everything
		if (white > 0.004f) g.fill(0, 0, w, h, argb(veilRgb, Math.min(1f, white)));
	}
}
