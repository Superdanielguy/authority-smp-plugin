package dev.authoritysmp.mod.tree;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The skill tree as a star map: a glowing core in the middle, one branch per authority, and every skill an orb.
 * The orbs are the plugin's own menu pages laid out along the branch (the bottom of page 1 nearest the core, later pages
 * further out), so everything on them (requirements, costs, paths) is exactly what the old menu had.
 * Only your own authority can be unlocked; the others can be looked at.
 */
public final class SkillScreen extends Screen {
	static final double R0 = 230, SU = 30, SV = 24;
	/** how far path branches bend away (degrees), how far apart they start, and the gap after page 1 */
	static final double BRANCH = 20, LAT = 125, GAP = 40;

	/** true when this authority already has one of its later pages open (a path picked) */
	static boolean anyOpen(TreeData.Auth a) {
		for (int i = 1; i < a.pages.size(); i++) if (a.pages.get(i).open) return true;
		return false;
	}

	static Identifier tex(String name) { return Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/" + name + ".png"); }

	static final Identifier VIGNETTE = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/vignette.png");

	/** one orb or link point on the map */
	static final class Node {
		TreeData.Auth auth;
		TreeData.Page page;
		TreeData.Item item;
		double x, y;
		String shape = "circle";
		double size = 16;
		boolean mine, special;

		boolean isOrb() { return item.kind == 1 || item.kind == 2 || item.kind == 3 || item.kind == 6; }

		String key() { return auth.id + ":" + page.number + ":" + item.slot; }
	}

	record Link(Node a, Node b, boolean lit, boolean mine, int rgb, double phase) {}

	record Trunk(double x1, double y1, double x2, double y2, int rgb, boolean mine, boolean dashed) {}

	record Label(String text, double x, double y, int rgb, boolean mine) {}

	record Burst(double x, double y, int rgb, int[] age) {}

	TreeData data;
	final List<Node> nodes = new ArrayList<>();
	final List<Link> links = new ArrayList<>();
	final List<Trunk> trunks = new ArrayList<>();
	final List<Label> labels = new ArrayList<>();
	final List<Burst> bursts = new ArrayList<>();
	final double[][] stars = new double[320][4];

	double camX, camY, zoom = 0.3, tCamX, tCamY, tZoom = 1;
	double homeX, homeY;
	int age;
	boolean started, dragging;
	double pressX, pressY;
	int pressButton = -1;
	Node hovered, lastHovered;

	public SkillScreen(TreeData d) {
		super(Component.literal("Skill Tree"));
		Random r = new Random(1337);
		for (double[] s : stars) {
			s[0] = (r.nextDouble() * 2 - 1) * 1800;
			s[1] = (r.nextDouble() * 2 - 1) * 1800;
			s[2] = 0.25 + r.nextDouble() * 0.55; // parallax depth
			s[3] = r.nextDouble() * 100;         // twinkle phase
		}
		setData(d, true);
	}

	// ------------------------------------------------------------------ data

	public static void receive(byte[] bytes) {
		TreeData d;
		try {
			d = TreeData.read(bytes);
		} catch (IOException | RuntimeException e) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() instanceof SkillScreen s) s.update(d);
		else if (d.opening) mc.gui.setScreen(new SkillScreen(d));
	}

	void update(TreeData d) {
		Map<String, Integer> before = new HashMap<>();
		for (Node n : nodes) before.put(n.key(), n.item.kind);
		setData(d, false);
		boolean unlocked = false;
		for (Node n : nodes) {
			Integer k = before.get(n.key());
			if (n.isOrb() && n.item.kind == 2 && (k == null || k != 2)) {
				bursts.add(new Burst(n.x, n.y, n.auth.rgb, new int[]{0}));
				unlocked = true;
			}
		}
		if (unlocked) {
			TreeSounds.play("block.beacon.power_select", 0.7f, 1.4f);
			TreeSounds.play("block.amethyst_cluster.break", 0.8f, 1.1f);
		}
	}

	static String shapeOf(String name) {
		if (name.contains("💹")) return "star";
		if (name.contains("‹ζ›")) return "diamond";
		if (name.contains("‹※›") || name.contains("‹ɪ›")) return "hexagon";
		if (name.contains("‹↑›")) return "triangle";
		if (name.contains("‹ᴇ›")) return "hexagon";
		return "circle";
	}

	static double sizeOf(String shape, String name) {
		if (name.contains("💹")) return 34;
		if (name.contains("‹※›") || name.contains("‹ɪ›")) return 28;
		return switch (shape) {
			case "diamond" -> 24;
			case "hexagon" -> 21;
			case "triangle" -> 16;
			default -> 18;
		};
	}

	/** a small menu (a hopper): its parts are laid out as a chain */
	static boolean hopper(TreeData.Page pg) {
		for (TreeData.Item it : pg.items) if (it.slot >= 9) return false;
		return true;
	}

	/** puts one menu page on the map, starting at (bx, by) and growing along (fx, fy); returns its authority orb */
	Node place(TreeData.Auth a, TreeData.Page pg, double bx, double by, double fx, double fy, boolean mine) {
		double gx = -fy, gy = fx;
		boolean chain = hopper(pg);
		Node authNode = null;
		Map<Integer, Node> slots = new HashMap<>();
		for (TreeData.Item it : pg.items) {
			int row = it.slot / 9, col = it.slot % 9;
			double u, v;
			if (chain) {
				u = col * SU * 1.15;
				v = (col % 2 == 0 ? -1 : 1) * SV * 0.45;
			} else {
				u = (4 - row) * SU;
				v = (col - 4) * SV;
			}
			// a small fixed nudge per orb so it reads like a constellation, not a grid
			int h = (a.id * 131 + pg.number * 977 + it.slot * 7919) & 0xFFFF;
			u += ((h % 11) - 5) * 0.9;
			v += (((h / 11) % 11) - 5) * 0.9;
			Node nd = new Node();
			nd.auth = a;
			nd.page = pg;
			nd.item = it;
			nd.mine = mine;
			nd.x = bx + fx * u + gx * v;
			nd.y = by + fy * u + gy * v;
			nd.shape = shapeOf(it.plainName);
			nd.size = sizeOf(nd.shape, it.plainName);
			nd.special = it.plainName.contains("‹※›") || it.plainName.contains("‹ɪ›") || it.plainName.contains("💹");
			if (chain) {
				nd.shape = "hexagon";
				nd.size = 19;
			}
			nodes.add(nd);
			slots.put(it.slot, nd);
			if (it.plainName.contains("💹")) authNode = nd;
		}
		boolean usable = pg.open || !mine;
		if (chain) {
			// the parts of an ultimate, one after another
			for (int c = 0; c < 8; c++) {
				Node p = slots.get(c), q = slots.get(c + 1);
				if (p != null && q != null) links.add(new Link(p, q, usable, mine, a.rgb, (c * 0.29) % 1));
			}
			return null;
		}
		// links: every link pane joins the orbs and panes next to it
		for (Node p : slots.values()) {
			int k = p.item.kind;
			if (k != 4 && k != 5) continue;
			int sl = p.item.slot;
			int[] nb = {sl % 9 == 8 ? -1 : sl + 1, sl % 9 == 0 ? -1 : sl - 1, sl + 9, sl - 9};
			for (int t : nb) {
				Node q = slots.get(t);
				if (q == null) continue;
				boolean qPane = q.item.kind == 4 || q.item.kind == 5;
				if (qPane && t < sl) continue; // each pane-pane link once
				links.add(new Link(p, q, k == 4 && usable, mine, a.rgb, (sl * 0.37 + t * 0.11) % 1));
			}
		}
		return authNode;
	}

	void setData(TreeData d, boolean first) {
		data = d;
		nodes.clear();
		links.clear();
		trunks.clear();
		labels.clear();
		int mineIdx = 0;
		for (int i = 0; i < d.auths.size(); i++) if (d.auths.get(i).id == d.mine) mineIdx = i;
		int n = Math.max(1, d.auths.size());
		for (int i = 0; i < d.auths.size(); i++) {
			TreeData.Auth a = d.auths.get(i);
			boolean mine = a.id == d.mine;
			double ang = Math.toRadians(-90 + (i - mineIdx) * 360.0 / n);
			double dx = Math.cos(ang), dy = Math.sin(ang), ex = -dy, ey = dx;
			Node authNode = null;
			// straight pages run out along the trunk one after another; path pages split off to the side their path orb
			// is on, after the last straight page
			String leftPath = "", rightPath = "";
			for (TreeData.Page pg : a.pages) {
				if (pg.side != 0) continue;
				int minC = 99, maxC = -1;
				for (TreeData.Item it : pg.items) {
					if (!it.plainName.contains("‹ζ›")) continue;
					int c = it.slot % 9;
					String nm = it.plainName.replace("‹ζ›", "").trim();
					if (c < minC) { minC = c; leftPath = nm; }
					if (c > maxC) { maxC = c; rightPath = nm; }
				}
			}
			double base = R0 + SU, lastTop = base + 3 * SU;
			boolean firstStraight = true;
			for (TreeData.Page pg : a.pages) {
				if (pg.side != 0) continue;
				if (!firstStraight) {
					boolean lit = mine && pg.open;
					trunks.add(new Trunk(dx * lastTop, dy * lastTop, dx * (base - SU * 0.6), dy * (base - SU * 0.6), a.rgb, mine, !lit));
				}
				Node an = place(a, pg, dx * base, dy * base, dx, dy, mine);
				if (firstStraight && an != null) authNode = an;
				firstStraight = false;
				lastTop = base + 3 * SU;
				base += 4 * SU + GAP;
			}
			double split = lastTop + SU + GAP;
			for (TreeData.Page pg : a.pages) {
				if (pg.side == 0) continue;
				double br = Math.toRadians(BRANCH * pg.side), ca = Math.cos(br), sa = Math.sin(br);
				double fx = dx * ca - dy * sa, fy = dx * sa + dy * ca;
				double bx = dx * split + ex * LAT * pg.side, by = dy * split + ey * LAT * pg.side;
				place(a, pg, bx, by, fx, fy, mine);
				// a branch out to this page, solid once it's yours
				boolean lit = mine && pg.open;
				trunks.add(new Trunk(dx * lastTop, dy * lastTop, bx + fx * (-SU * 0.6), by + fy * (-SU * 0.6), a.rgb, mine, !lit));
				String pathName = pg.side < 0 ? leftPath : rightPath;
				double depth = hopper(pg) ? 4 * SU : 3 * SU;
				if (!pathName.isEmpty()) labels.add(new Label(pathName, bx + fx * (depth + 52), by + fy * (depth + 52), a.rgb, mine && (pg.open || !anyOpen(a))));
			}
			// the trunk from the core out to the authority orb
			double tbx = dx * (R0 + SU), tby = dy * (R0 + SU);
			if (authNode != null) { tbx = authNode.x; tby = authNode.y; }
			trunks.add(new Trunk(dx * 48, dy * 48, tbx - dx * 17, tby - dy * 17, a.rgb, mine, false));
			labels.add(new Label(a.name, dx * 86, dy * 86, a.rgb, mine));
			if (mine) {
				double hu = R0 + 2.5 * SU + (a.pages.size() > 1 ? 3.5 * SU : 0);
				homeX = dx * hu;
				homeY = dy * hu;
			}
		}
		if (first) {
			camX = 0;
			camY = 0;
			zoom = 0.28;
			tCamX = homeX;
			tCamY = homeY;
			tZoom = 1.0;
		}
	}

	// ------------------------------------------------------------------ lifecycle

	@Override
	protected void init() {
		if (started) return;
		started = true;
		TreeSounds.muteWorld();
		TreeSounds.play("block.beacon.activate", 0.6f, 1.4f);
		TreeSounds.play("block.amethyst_block.resonate", 0.8f, 0.8f);
	}

	@Override
	public void removed() {
		TreeSounds.restoreWorld();
		TreeSounds.play("block.beacon.deactivate", 0.5f, 1.6f);
		send(new byte[]{2});
	}

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	public void tick() {
		age++;
		TreeSounds.ambience(age);
		bursts.removeIf(b -> ++b.age()[0] > 24);
		if (hovered != lastHovered) {
			if (hovered != null) TreeSounds.play("block.amethyst_block.hit", 0.35f, 1.5f + (float) Math.random() * 0.3f);
			lastHovered = hovered;
		}
	}

	static void send(byte[] b) {
		try {
			ClientPlayNetworking.send(new ActPayload(b));
		} catch (RuntimeException ignored) {}
	}

	// ------------------------------------------------------------------ input

	double sx(double wx) { return width / 2.0 + (wx - camX) * zoom; }

	double sy(double wy) { return height / 2.0 + (wy - camY) * zoom; }

	Node pick(double mx, double my) {
		Node best = null;
		double bd = 1e9;
		for (Node n : nodes) {
			if (!n.isOrb()) continue;
			double r = n.size * zoom * 0.55 + 3;
			double d = Math.hypot(sx(n.x) - mx, sy(n.y) - my);
			if (d < r && d < bd) {
				bd = d;
				best = n;
			}
		}
		return best;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		pressX = e.x();
		pressY = e.y();
		pressButton = e.button();
		dragging = false;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (pressButton < 0) return false;
		if (!dragging && Math.hypot(e.x() - pressX, e.y() - pressY) > 4) dragging = true;
		if (dragging) {
			camX -= dx / zoom;
			camY -= dy / zoom;
			tCamX = camX;
			tCamY = camY;
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (!dragging && pressButton == e.button()) {
			Node n = pick(e.x(), e.y());
			if (n != null) click(n, e.button(), (e.modifiers() & 1) != 0);
		}
		pressButton = -1;
		dragging = false;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sxAmt, double syAmt) {
		double z0 = zoom, z1 = Math.max(0.25, Math.min(2.6, zoom * Math.pow(1.12, syAmt)));
		// zoom around the cursor
		double wx = camX + (mx - width / 2.0) / z0, wy = camY + (my - height / 2.0) / z0;
		zoom = tZoom = z1;
		camX = tCamX = wx - (mx - width / 2.0) / z1;
		camY = tCamY = wy - (my - height / 2.0) / z1;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		// R / space: back to your own branch
		if (e.key() == 82 || e.key() == 32) {
			tCamX = homeX;
			tCamY = homeY;
			tZoom = 1;
			TreeSounds.play("block.amethyst_block.chime", 0.5f, 1.2f);
			return true;
		}
		return super.keyPressed(e);
	}

	void click(Node n, int button, boolean shift) {
		if (!n.mine || !n.page.open) {
			TreeSounds.play("block.note_block.bass", 0.6f, 0.6f);
			return;
		}
		int b = button == 1 ? (shift ? 3 : 1) : (shift ? 2 : 0);
		try {
			ByteArrayOutputStream bo = new ByteArrayOutputStream();
			DataOutputStream o = new DataOutputStream(bo);
			o.writeByte(1);
			o.writeByte(n.auth.id);
			o.writeByte(n.page.number);
			o.writeByte(n.item.slot);
			o.writeByte(b);
			send(bo.toByteArray());
		} catch (IOException ignored) {}
		TreeSounds.play("block.amethyst_block.place", 0.6f, 1.3f);
		bursts.add(new Burst(n.x, n.y, 0xFFFFFF, new int[]{12}));
	}

	// ------------------------------------------------------------------ drawing helpers

	static int argb(int rgb, double a) { return ((int) Math.max(0, Math.min(255, a * 255)) << 24) | (rgb & 0xFFFFFF); }

	void img(GuiGraphicsExtractor g, String name, double cx, double cy, double size, int color) {
		int s = (int) Math.round(size);
		if (s < 1) return;
		int x = (int) Math.round(cx - s / 2.0), y = (int) Math.round(cy - s / 2.0);
		if (x > width || y > height || x + s < 0 || y + s < 0) return;
		g.blit(RenderPipelines.GUI_TEXTURED, tex(name), x, y, 0f, 0f, s, s, 128, 128, 128, 128, color);
	}

	void imgRot(GuiGraphicsExtractor g, String name, double cx, double cy, double size, double rot, int color) {
		int s = (int) Math.round(size);
		if (s < 1) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) cx, (float) cy);
		m.rotate((float) rot);
		g.blit(RenderPipelines.GUI_TEXTURED, tex(name), -s / 2, -s / 2, 0f, 0f, s, s, 128, 128, 128, 128, color);
		m.popMatrix();
	}

	void line(GuiGraphicsExtractor g, double x1, double y1, double x2, double y2, double th, int color) {
		double dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy);
		if (len < 0.5) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) x1, (float) y1);
		m.rotate((float) Math.atan2(dy, dx));
		m.scale(1f, (float) Math.max(0.5, th) / 2f);
		g.fill(0, -1, (int) Math.ceil(len), 1, color);
		m.popMatrix();
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		double t = age + pt;
		// glide the camera
		double k = age < 30 ? 0.06 : 0.18;
		camX += (tCamX - camX) * k;
		camY += (tCamY - camY) * k;
		zoom += (tZoom - zoom) * k;

		// deep space
		g.fillGradient(0, 0, width, height, 0xFF03050C, 0xFF070B18);
		for (double[] s : stars) {
			double px = width / 2.0 + (s[0] - camX * s[2]) * zoom * s[2];
			double py = height / 2.0 + (s[1] - camY * s[2]) * zoom * s[2];
			if (px < -4 || py < -4 || px > width + 4 || py > height + 4) continue;
			double tw = 0.45 + 0.55 * Math.sin(t * 0.05 + s[3]);
			img(g, "twinkle", px, py, 2 + s[2] * 5, argb(0xCFE0FF, 0.25 + 0.6 * tw * s[2]));
		}
		// a nebula glow behind each branch
		for (TreeData.Auth a : data.auths) {
			for (Node n : nodes) {
				if (n.auth != a || !n.item.plainName.contains("💹")) continue;
				boolean mine = a.id == data.mine;
				img(g, "glow", sx(n.x * 1.25), sy(n.y * 1.25), 720 * zoom, argb(a.rgb, mine ? 0.13 : 0.06));
				break;
			}
		}

		// the core
		double pulse = 0.5 + 0.5 * Math.sin(t * 0.08);
		double cx = sx(0), cy = sy(0);
		img(g, "glow", cx, cy, (260 + 30 * pulse) * zoom, argb(0x3A8DFF, 0.45));
		img(g, "glow", cx, cy, 150 * zoom, argb(0x7FC4FF, 0.7));
		img(g, "core", cx, cy, (92 + 6 * pulse) * zoom, argb(0xDDF1FF, 1));

		// trunks from the core
		for (Trunk tr : trunks) {
			double a = tr.mine() ? 1 : 0.35;
			if (tr.dashed()) {
				int seg = 10;
				for (int i = 0; i < seg; i += 2) {
					double f1 = (double) i / seg, f2 = (double) (i + 1) / seg;
					line(g, sx(tr.x1() + (tr.x2() - tr.x1()) * f1), sy(tr.y1() + (tr.y2() - tr.y1()) * f1),
							sx(tr.x1() + (tr.x2() - tr.x1()) * f2), sy(tr.y1() + (tr.y2() - tr.y1()) * f2), 2 * zoom, argb(tr.rgb(), 0.6 * a));
				}
				continue;
			}
			line(g, sx(tr.x1()), sy(tr.y1()), sx(tr.x2()), sy(tr.y2()), 7 * zoom, argb(tr.rgb(), 0.18 * a));
			line(g, sx(tr.x1()), sy(tr.y1()), sx(tr.x2()), sy(tr.y2()), 2.4 * zoom, argb(tr.rgb(), 0.95 * a));
			if (tr.mine()) {
				// light running out from the core
				double f = (t * 0.012) % 1;
				img(g, "glow", sx(tr.x1() + (tr.x2() - tr.x1()) * f), sy(tr.y1() + (tr.y2() - tr.y1()) * f), 14 * zoom, argb(0xFFFFFF, 0.8));
			}
		}
		for (Label l : labels) {
			int w = font.width(l.text());
			int lx = (int) (sx(l.x()) - w / 2.0), ly = (int) (sy(l.y()) - 4);
			g.fill(lx - 4, ly - 3, lx + w + 4, ly + 11, l.mine() ? 0xC0060A16 : 0x90060A16);
			g.text(font, Component.literal(l.text()).withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(l.rgb()))), lx, ly,
					argb(0xFFFFFF, l.mine() ? 1 : 0.55), true);
		}

		// links between orbs
		for (Link l : links) {
			double a = l.mine() ? 1 : 0.4;
			double x1 = sx(l.a().x), y1 = sy(l.a().y), x2 = sx(l.b().x), y2 = sy(l.b().y);
			if (l.lit()) {
				line(g, x1, y1, x2, y2, 6 * zoom, argb(l.rgb(), 0.22 * a));
				line(g, x1, y1, x2, y2, 2.2 * zoom, argb(l.rgb(), 0.95 * a));
				if (l.mine()) {
					double f = (t * 0.03 + l.phase()) % 1;
					img(g, "glow", x1 + (x2 - x1) * f, y1 + (y2 - y1) * f, 9 * zoom, argb(0xFFFFFF, 0.85));
				}
			} else line(g, x1, y1, x2, y2, 1.6 * zoom, argb(0x343A48, 0.9 * a));
		}

		// orbs
		hovered = pick(mx, my);
		for (Node n : nodes) {
			if (!n.isOrb()) continue;
			double x = sx(n.x), y = sy(n.y);
			double s = n.size * zoom * (n == hovered ? 1.18 : 1);
			if (x < -s * 2 || y < -s * 2 || x > width + s * 2 || y > height + s * 2) continue;
			boolean lockedPage = n.mine && !n.page.open;
			double a = n.mine ? (lockedPage ? 0.7 : 1) : 0.42;
			int kind = lockedPage ? 3 : n.item.kind;
			double spin = n.shape.equals("star") || n.special ? t * 0.01 : 0;
			if (kind == 2 || kind == 6) {
				double p = 0.5 + 0.5 * Math.sin(t * 0.07 + n.x * 0.01);
				img(g, "glow", x, y, s * (2.6 + 0.4 * p), argb(n.auth.rgb, (0.35 + 0.25 * p) * a));
				if (n.special) imgRot(g, "hexagon_line", x, y, s * 1.55, -spin * 2, argb(n.auth.rgb, 0.55 * a));
				imgRot(g, n.shape, x, y, s, spin, argb(n.auth.rgb, a));
				imgRot(g, n.shape, x, y, s * 0.5, spin, argb(0xFFFFFF, 0.75 * a));
				imgRot(g, n.shape + "_line", x, y, s, spin, argb(0xFFFFFF, 0.55 * a));
			} else if (kind == 1) {
				img(g, "glow", x, y, s * 2, argb(n.auth.rgb, 0.18 * a));
				if (n.special) imgRot(g, "hexagon_line", x, y, s * 1.5, -spin * 2, argb(n.auth.rgb, 0.3 * a));
				imgRot(g, n.shape, x, y, s, spin, argb(0x0B0F1A, a));
				imgRot(g, n.shape + "_line", x, y, s, spin, argb(n.auth.rgb, 0.9 * a));
				img(g, "glow", x, y, s * 0.45, argb(n.auth.rgb, 0.45 * a));
			} else {
				imgRot(g, n.shape, x, y, s * 0.9, spin, argb(0x080A10, a));
				imgRot(g, n.shape + "_line", x, y, s * 0.9, spin, argb(0x3B414E, a));
				img(g, "lock", x, y, s * 0.5, argb(0x6B7282, a));
			}
			if (n == hovered) img(g, "circle_line", x, y, s * 1.6, argb(0xFFFFFF, 0.35 + 0.25 * Math.sin(t * 0.3)));
		}

		// unlock bursts
		for (Burst b : bursts) {
			double f = b.age()[0] / 24.0;
			double x = sx(b.x()), y = sy(b.y());
			img(g, "circle_line", x, y, (20 + 90 * f) * zoom, argb(b.rgb(), 1 - f));
			img(g, "glow", x, y, (60 + 60 * f) * zoom, argb(b.rgb(), 0.8 * (1 - f)));
			img(g, "core", x, y, 30 * (1 - f) * zoom, argb(0xFFFFFF, 1 - f));
		}

		// dark edges
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, width, height, width, height, 0xC0000000);

		// header and footer
		g.centeredText(font, Component.literal("S K I L L   T R E E").withStyle(Style.EMPTY.withBold(true)), width / 2, 10, 0xFFBFD8FF);
		g.fill(8, 8, 160, 34, 0x99000000);
		g.text(font, "⌀ " + data.points + " Skill Points", 14, 12, 0xFFFFD34D, true);
		for (TreeData.Auth a : data.auths) {
			if (a.id != data.mine) continue;
			g.text(font, Component.literal(a.name).withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(a.rgb))), 14, 23, 0xFFFFFFFF, true);
		}
		g.centeredText(font, "LMB unlock / select   RMB ability 2   drag to move   scroll to zoom   R recenter", width / 2, height - 14, 0xFF7E8699);

		// what the hovered orb is
		if (hovered != null) {
			List<Component> lines = new ArrayList<>();
			lines.add(hovered.item.name);
			lines.addAll(hovered.item.lore);
			if (!hovered.mine) {
				lines.add(Component.empty());
				lines.add(Component.literal("Only users of " + hovered.auth.name + " can unlock this.").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888)).withItalic(true)));
			} else if (!hovered.page.open) {
				lines.add(Component.empty());
				lines.add(Component.literal(hovered.page.side != 0 ? "Pick this path (and its skills) to open this branch." : "Unlock the skill before it to open this branch.")
						.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888)).withItalic(true)));
			}
			g.setComponentTooltipForNextFrame(font, lines, mx, my);
		}
	}
}
