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
	/** the high-detail stone textures are 256px, the rest 128px */
	static int texSize(String name) { return name.equals("socket") || name.equals("gem") || name.equals("halo") ? 256 : 128; }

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
		/** its colour: the authority's, or its path's */
		int rgb;
		/** set when this orb is a boon */
		TreeData.Boon boon;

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
				bursts.add(new Burst(n.x, n.y, n.rgb, new int[]{0}));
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
		// stones are all about the same size, a little bigger for what matters more
		if (name.contains("💹")) return 26;
		if (name.contains("‹※›") || name.contains("‹ɪ›")) return 24;
		if (name.contains("‹ζ›")) return 22;
		return 19;
	}

	/** a small menu (a hopper): its parts form a chain */
	static boolean hopper(TreeData.Page pg) {
		for (TreeData.Item it : pg.items) if (it.slot >= 9) return false;
		return true;
	}

	/** a path's own colour, bright enough to glow on the dark map */
	static int bright(int rgb) {
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255, m = Math.max(r, Math.max(g, b));
		if (m < 1) return 0xFFFFFF;
		double k = m < 210 ? 210.0 / m : 1;
		r = (int) Math.min(255, r * k + 20);
		g = (int) Math.min(255, g * k + 20);
		b = (int) Math.min(255, b * k + 20);
		return (r << 16) | (g << 8) | b;
	}

	/** an edge of an authority's tree: which orb needs which (read from the menu's link panes) */
	record Edge(Node a, Node b, boolean lit) {}

	static final double R0 = 175, STEP = 80, MIN_GAP = 50;

	/** true when this authority already has one of its later pages open (a path picked) */
	static boolean anyOpen(TreeData.Auth a) {
		for (int i = 1; i < a.pages.size(); i++) if (a.pages.get(i).open) return true;
		return false;
	}

	/** the orb a page starts from: the lowest row (nearest the core in the old menu), then the middle */
	static Node rootOf(List<Node> orbs) {
		Node best = null;
		for (Node n : orbs) {
			if (best == null) { best = n; continue; }
			int r = n.item.slot / 9, br = best.item.slot / 9, c = Math.abs(n.item.slot % 9 - 4), bc = Math.abs(best.item.slot % 9 - 4);
			if (r > br || (r == br && c < bc)) best = n;
		}
		return best;
	}

	/** the orb a page leads on from: the highest row, then the middle */
	static Node topOf(List<Node> orbs) {
		Node best = null;
		for (Node n : orbs) {
			if (n.item.plainName.contains("‹ζ›")) continue;
			if (best == null) { best = n; continue; }
			int r = n.item.slot / 9, br = best.item.slot / 9, c = Math.abs(n.item.slot % 9 - 4), bc = Math.abs(best.item.slot % 9 - 4);
			if (r < br || (r == br && c < bc)) best = n;
		}
		return best;
	}

	void setData(TreeData d, boolean first) {
		data = d;
		pathLabel.clear();
		pathFrom.clear();
		authStar.clear();
		nodes.clear();
		links.clear();
		trunks.clear();
		labels.clear();
		int mineIdx = 0;
		for (int i = 0; i < d.auths.size(); i++) if (d.auths.get(i).id == d.mine) mineIdx = i;
		int na = Math.max(1, d.auths.size());
		for (int i = 0; i < d.auths.size(); i++) {
			TreeData.Auth a = d.auths.get(i);
			boolean mine = a.id == d.mine;
			double axis = Math.toRadians(-90 + (i - mineIdx) * 360.0 / na);
			double wedge = Math.toRadians(360.0 / na * 0.84);
			layoutAuth(a, mine, axis, wedge);
		}
		if (first) {
			camX = 0;
			camY = 0;
			zoom = 0.22;
			tCamX = homeX;
			tCamY = homeY;
			tZoom = 0.85;
			if (d.mine == 0) {
				// picking an authority: show the whole map
				tCamX = tCamY = 0;
				tZoom = 0.42;
			}
		}
	}

	void layoutAuth(TreeData.Auth a, boolean mine, double axis, double wedge) {
		List<Node> orbs = new ArrayList<>();
		Map<Node, Node> parent = new HashMap<>();
		Map<Node, Boolean> litIn = new HashMap<>();
		Map<TreeData.Page, List<Node>> pageOrbs = new HashMap<>();
		Map<TreeData.Page, Map<Integer, TreeData.Item>> grids = new HashMap<>();
		Map<TreeData.Page, Map<Integer, Node>> orbAts = new HashMap<>();
		Map<Integer, Node> pathOrb = new HashMap<>();
		TreeData.Page pathPage = null;
		for (TreeData.Page pg : a.pages) {
			if (pg.side != 0) continue;
			for (TreeData.Item it : pg.items) if (it.plainName.contains("‹ζ›")) pathPage = pg;
		}
		for (TreeData.Page pg : a.pages) {
			Map<Integer, TreeData.Item> grid = new HashMap<>();
			Map<Integer, Node> orbAt = new HashMap<>();
			List<Node> po = new ArrayList<>();
			for (TreeData.Item it : pg.items) {
				grid.put(it.slot, it);
				if (it.kind == 4 || it.kind == 5) continue;
				Node nd = new Node();
				nd.auth = a;
				nd.page = pg;
				nd.item = it;
				nd.mine = mine;
				nd.rgb = a.rgb;
				nd.shape = shapeOf(it.plainName);
				nd.size = sizeOf(nd.shape, it.plainName);
				nd.special = it.plainName.contains("‹※›") || it.plainName.contains("‹ɪ›") || it.plainName.contains("💹");
				if (hopper(pg)) {
					nd.shape = "hexagon";
					nd.size = 19;
				}
				orbAt.put(it.slot, nd);
				po.add(nd);
				orbs.add(nd);
			}
			pageOrbs.put(pg, po);
			grids.put(pg, grid);
			orbAts.put(pg, orbAt);
			if (pg == pathPage) {
				int minC = 99, maxC = -1;
				for (Node o : po) {
					if (!o.item.plainName.contains("‹ζ›")) continue;
					int c = o.item.slot % 9;
					if (c < minC) { minC = c; pathOrb.put(-1, o); }
					if (c > maxC) { maxC = c; pathOrb.put(1, o); }
				}
			}
		}
		// where each page starts, and what it hangs off: the next straight page off the top of the one before,
		// a path's pages off its path orb
		Map<TreeData.Page, Node> pageRoot = new HashMap<>();
		Node prevTop = null, root = null;
		for (TreeData.Page pg : a.pages) {
			if (pg.side != 0) continue;
			List<Node> po = pageOrbs.get(pg);
			if (po == null || po.isEmpty()) continue;
			Node r = null;
			for (Node o : po) if (o.item.plainName.contains("💹")) r = o;
			if (r == null) r = rootOf(po);
			pageRoot.put(pg, r);
			if (root == null) root = r;
			else if (prevTop != null) {
				parent.put(r, prevTop);
				litIn.put(r, mine && pg.open);
			}
			prevTop = topOf(po);
		}
		if (root == null) return;
		for (TreeData.Page pg : a.pages) {
			if (pg.side == 0) continue;
			List<Node> po = pageOrbs.get(pg);
			if (po == null || po.isEmpty()) continue;
			Node from = pathOrb.getOrDefault(pg.side, prevTop);
			if (from == null) from = root;
			Node r = rootOf(po);
			pageRoot.put(pg, r);
			parent.put(r, from);
			litIn.put(r, mine && pg.open);
			Node p0 = pathOrb.get(pg.side);
			int col = bright(p0 != null && p0.item.rgb >= 0 ? p0.item.rgb : a.rgb);
			for (Node o : po) o.rgb = col;
			if (p0 != null) {
				p0.rgb = col;
				pathLabel.put(r, new String[]{p0.item.plainName.replace("‹ζ›", "").trim(), String.valueOf(col)});
				pathFrom.put(r, p0);
			}
		}
		// inside a page: follow the link panes out from where the page starts, one step at a time, so each orb hangs off
		// the orb its link actually comes from (a chain, not one orb fanning out to everything the link touches)
		for (TreeData.Page pg : a.pages) {
			Node pr = pageRoot.get(pg);
			if (pr == null) continue;
			Map<Integer, TreeData.Item> grid = grids.get(pg);
			Map<Integer, Node> orbAt = orbAts.get(pg);
			boolean usable = pg.open || !mine;
			if (hopper(pg)) {
				for (int c = 0; c < 8; c++) {
					Node p = orbAt.get(c), q = orbAt.get(c + 1);
					if (p != null && q != null && q != pr && !parent.containsKey(q)) {
						parent.put(q, p);
						litIn.put(q, usable);
					}
				}
				continue;
			}
			// skills the server says come after another one hang off that one
			for (Node o : orbAt.values()) {
				if (o.item.after < 0 || o == pr) continue;
				Node from = orbAt.get(o.item.after);
				if (from == null) continue;
				parent.put(o, from);
				litIn.put(o, usable && (from.item.kind == 2 || from.item.kind == 6) && (o.item.kind == 2 || o.item.kind == 6));
			}
			java.util.ArrayDeque<Object[]> q = new java.util.ArrayDeque<>();
			java.util.Set<Integer> seen = new java.util.HashSet<>();
			seen.add(pr.item.slot);
			q.add(new Object[]{pr.item.slot, pr, true});
			while (!q.isEmpty()) {
				Object[] cur = q.poll();
				int s = (Integer) cur[0];
				Node last = (Node) cur[1];
				boolean lit = (Boolean) cur[2];
				for (int nb : neighbours(s)) {
					if (seen.contains(nb)) continue;
					TreeData.Item it = grid.get(nb);
					if (it == null) continue;
					seen.add(nb);
					if (it.kind == 4 || it.kind == 5) {
						q.add(new Object[]{nb, last, lit && it.kind == 4});
						continue;
					}
					Node o = orbAt.get(nb);
					if (o == null) continue;
					if (o != pr && !parent.containsKey(o)) {
						parent.put(o, last);
						litIn.put(o, lit && usable);
					}
					q.add(new Object[]{nb, o, true});
				}
			}
		}
		// orbs no link reaches hang off the nearest orb on their page that is already in the tree
		java.util.Set<Node> inTree = new java.util.HashSet<>();
		while (true) {
			inTree.clear();
			inTree.add(root);
			boolean grew = true;
			while (grew) {
				grew = false;
				for (Node o : orbs) {
					if (inTree.contains(o)) continue;
					Node p = parent.get(o);
					if (p != null && inTree.contains(p)) { inTree.add(o); grew = true; }
				}
			}
			Node lone = null, near = null;
			int best = 1 << 20;
			for (Node o : orbs) {
				if (inTree.contains(o)) continue;
				for (Node p : orbs) {
					if (!inTree.contains(p) || p.page != o.page) continue;
					int ds = Math.abs(o.item.slot / 9 - p.item.slot / 9) + Math.abs(o.item.slot % 9 - p.item.slot % 9);
					if (ds < best) { best = ds; lone = o; near = p; }
				}
				if (lone == null) { lone = o; near = root; }
			}
			if (lone == null) break;
			parent.put(lone, near);
			litIn.put(lone, false);
		}
		// boons: small orbs hanging off the skill they need
		TreeData.Page boonPage = new TreeData.Page();
		boonPage.number = 120;
		boonPage.open = true;
		for (TreeData.Boon b : a.boons) {
			Node anchor = null;
			for (Node o : orbs) if (o.item.plainName.contains(b.anchor) && o.item.kind != 3) { anchor = o; break; }
			if (anchor == null) for (Node o : orbs) if (o.item.plainName.contains(b.anchor)) { anchor = o; break; }
			if (anchor == null) continue;
			TreeData.Item it = new TreeData.Item();
			it.slot = 200 + b.idx;
			it.kind = b.state == 2 ? 2 : b.state == 1 ? 1 : 3;
			it.name = b.name;
			it.plainName = "boon";
			it.lore.addAll(b.lore);
			Node nd = new Node();
			nd.auth = a;
			nd.page = boonPage;
			nd.item = it;
			nd.mine = mine;
			nd.rgb = anchor.rgb;
			nd.shape = "star";
			nd.size = 13;
			nd.boon = b;
			orbs.add(nd);
			parent.put(nd, anchor);
			litIn.put(nd, b.state == 2);
		}
		Map<Node, List<Node>> kids = new HashMap<>();
		for (Map.Entry<Node, Node> e : parent.entrySet()) {
			if (e.getKey().boon != null) continue; // boons are placed beside their skill afterwards
			kids.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(e.getKey());
		}
		Map<Node, Integer> depth = new HashMap<>();
		java.util.ArrayDeque<Node> bq = new java.util.ArrayDeque<>();
		depth.put(root, 0);
		bq.add(root);
		while (!bq.isEmpty()) {
			Node n = bq.poll();
			for (Node k : kids.getOrDefault(n, List.of())) {
				if (depth.containsKey(k)) continue;
				depth.put(k, depth.get(n) + 1);
				bq.add(k);
			}
		}
		// children run left to right the way they sat in the menu (a left path stays on the left), boons last
		for (List<Node> ks : kids.values()) ks.sort((x, y) -> Double.compare(order(x), order(y)));
		Map<Node, Integer> leaves = new HashMap<>();
		countLeaves(root, kids, leaves);
		place(root, axis - wedge / 2, axis + wedge / 2, kids, leaves, depth);
		// each boon sits just beside its skill, off to one side of the line into it
		Map<Node, Integer> perAnchor = new HashMap<>();
		for (Node o : orbs) {
			if (o.boon == null) continue;
			Node an = parent.get(o), ap = parent.get(an);
			double dx = ap == null ? an.x : an.x - ap.x, dy = ap == null ? an.y : an.y - ap.y, len = Math.max(1, Math.hypot(dx, dy));
			int k = perAnchor.merge(an, 1, Integer::sum);
			double side = (o.boon.idx + k) % 2 == 0 ? 1 : -1, ang = Math.atan2(dy, dx) + side * Math.toRadians(80);
			o.x = an.x + Math.cos(ang) * STEP * 0.5;
			o.y = an.y + Math.sin(ang) * STEP * 0.5;
		}
		relax(orbs, parent, root);
		placeBoons(orbs, parent);
		nodes.addAll(orbs);
		for (Map.Entry<Node, Node> e : parent.entrySet()) {
			Node c = e.getKey(), p = e.getValue();
			links.add(new Link(p, c, litIn.getOrDefault(c, false), mine, c.rgb, (p.item.slot * 0.37 + c.item.slot * 0.11) % 1));
		}
		trunks.add(new Trunk(Math.cos(axis) * 48, Math.sin(axis) * 48, root.x - Math.cos(axis) * 17, root.y - Math.sin(axis) * 17, a.rgb, mine, false));
		labels.add(new Label(a.name, Math.cos(axis) * 110, Math.sin(axis) * 110, a.rgb, mine));
		List<double[]> placed = new ArrayList<>();
		for (Map.Entry<Node, String[]> e : pathLabel.entrySet()) {
			Node r = e.getKey();
			if (r.auth != a) continue;
			Node from = pathFrom.getOrDefault(r, root);
			double[] at = labelSpot(e.getValue()[0], r, from, orbs, parent, placed);
			labels.add(new Label(e.getValue()[0], at[0], at[1], Integer.parseInt(e.getValue()[1]),
					mine && (r.page.open || !anyOpen(a))));
		}
		if (mine) {
			homeX = root.x + Math.cos(axis) * 170;
			homeY = root.y + Math.sin(axis) * 170;
		}
		if (authStar.get(a.id) == null) authStar.put(a.id, root);
	}

	/** a switch waiting for its second click */
	int pendingSwitch = -1, pendingAt;

	/** each authority's star (clicked to choose an authority) */
	final Map<Integer, Node> authStar = new HashMap<>();

	final Map<Node, String[]> pathLabel = new HashMap<>();
	final Map<Node, Node> pathFrom = new HashMap<>();

	static int[] neighbours(int s) {
		List<Integer> l = new ArrayList<>();
		if (s % 9 != 8) l.add(s + 1);
		if (s % 9 != 0) l.add(s - 1);
		l.add(s + 9);
		if (s >= 9) l.add(s - 9);
		int[] r = new int[l.size()];
		for (int i = 0; i < r.length; i++) r[i] = l.get(i);
		return r;
	}

	static double order(Node n) {
		if (n.boon != null) return 1000 + n.boon.idx;
		return n.page.side * 100 + (n.item.slot % 9) - (n.item.slot / 9) * 0.01;
	}

	static int countLeaves(Node n, Map<Node, List<Node>> kids, Map<Node, Integer> out) {
		List<Node> ks = kids.get(n);
		int c = 0;
		if (ks == null || ks.isEmpty()) c = 1;
		else for (Node k : ks) c += countLeaves(k, kids, out);
		out.put(n, c);
		return c;
	}

	void place(Node n, double a0, double a1, Map<Node, List<Node>> kids, Map<Node, Integer> leaves, Map<Node, Integer> depth) {
		double mid = (a0 + a1) / 2, r = R0 + depth.get(n) * STEP;
		// a small fixed wobble so branches don't look ruled
		int h = (n.auth.id * 131 + n.page.number * 977 + n.item.slot * 7919) & 0xFFFF;
		double wob = ((h % 13) - 6) * 0.004;
		n.x = Math.cos(mid + wob) * r;
		n.y = Math.sin(mid + wob) * r;
		List<Node> ks = kids.get(n);
		if (ks == null) return;
		double total = leaves.get(n), cur = a0;
		for (Node k : ks) {
			double span = (a1 - a0) * leaves.get(k) / total;
			place(k, cur, cur + span, kids, leaves, depth);
			cur += span;
		}
	}

	// ------------------------------------------------------------------ keeping boons and path names clear

	/** how close a point comes to the segment a-b */
	static double segDist(double px, double py, double ax, double ay, double bx, double by) {
		double dx = bx - ax, dy = by - ay, l2 = dx * dx + dy * dy;
		double t = l2 < 1e-6 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / l2));
		return Math.hypot(px - (ax + dx * t), py - (ay + dy * t));
	}

	/** distance between two segments (0 when they cross) */
	static double segSeg(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy) {
		double d1 = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax), d2 = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax);
		double d3 = (dx - cx) * (ay - cy) - (dy - cy) * (ax - cx), d4 = (dx - cx) * (by - cy) - (dy - cy) * (bx - cx);
		if (d1 * d2 < 0 && d3 * d4 < 0) return 0;
		return Math.min(Math.min(segDist(ax, ay, cx, cy, dx, dy), segDist(bx, by, cx, cy, dx, dy)),
				Math.min(segDist(cx, cy, ax, ay, bx, by), segDist(dx, dy, ax, ay, bx, by)));
	}

	/**
	 * each boon goes to whichever spot round its skill is furthest from the other stones and lines,
	 * so it never sits right on top of a dashed link
	 */
	static void placeBoons(List<Node> orbs, Map<Node, Node> parent) {
		for (Node o : orbs) {
			if (o.boon == null) continue;
			Node an = parent.get(o);
			if (an == null) continue;
			double best = -1e9, bx = o.x, by = o.y;
			double base = Math.atan2(o.y - an.y, o.x - an.x);
			for (int k = 0; k < 24; k++) {
				double ang = base + Math.PI * 2 * k / 24;
				for (double dist : new double[]{STEP * 0.5, STEP * 0.62}) {
					double x = an.x + Math.cos(ang) * dist, y = an.y + Math.sin(ang) * dist;
					double clear = 1e9;
					for (Node q : orbs) {
						if (q == o) continue;
						clear = Math.min(clear, Math.hypot(q.x - x, q.y - y) - q.size * 0.75 - o.size * 0.75);
						// the boon's own line shouldn't run over other stones either
						if (q != an) clear = Math.min(clear, segDist(q.x, q.y, an.x, an.y, x, y) - q.size * 0.75);
					}
					for (Map.Entry<Node, Node> e : parent.entrySet()) {
						Node c = e.getKey(), p = e.getValue();
						if (c == o) continue;
						// the stone against other lines
						clear = Math.min(clear, segDist(x, y, p.x, p.y, c.x, c.y) - o.size * 0.75 - 4);
						// its line against other lines (sharing the skill it hangs off is fine)
						if (p != an && c != an) clear = Math.min(clear, segSeg(an.x, an.y, x, y, p.x, p.y, c.x, c.y) - 3);
					}
					// a slight preference for the shorter link and for where it was
					double score = Math.min(clear, 40) - (dist > STEP * 0.55 ? 3 : 0) - Math.abs(Math.sin((ang - base) / 2)) * 2;
					if (score > best) {
						best = score;
						bx = x;
						by = y;
					}
				}
			}
			o.x = bx;
			o.y = by;
		}
	}

	/** where a path's name fits best near its first stone: away from every stone, line and other name */
	double[] labelSpot(String text, Node r, Node from, List<Node> orbs, Map<Node, Node> parent, List<double[]> placed) {
		double hw = (font == null ? text.length() * 6 : font.width(text)) * 1.3 / 2 + 3, hh = 8;
		double base = Math.atan2(r.y - from.y, r.x - from.x);
		double best = -1e9, bx = r.x + Math.cos(base) * 34, by = r.y + Math.sin(base) * 34;
		for (int k = 0; k < 16; k++) {
			double ang = base + Math.PI * 2 * k / 16;
			for (double dist : new double[]{26, 34, 44, 56}) {
				// the box's centre is pushed out further sideways, since names are wide
				double x = r.x + Math.cos(ang) * (dist + Math.abs(Math.cos(ang)) * Math.max(0, hw - 12)), y = r.y + Math.sin(ang) * dist;
				double clear = 1e9;
				for (Node q : orbs) {
					double dx = Math.max(0, Math.abs(q.x - x) - hw), dy = Math.max(0, Math.abs(q.y - y) - hh);
					clear = Math.min(clear, Math.hypot(dx, dy) - q.size * 0.8);
				}
				for (Map.Entry<Node, Node> e : parent.entrySet()) {
					Node c = e.getKey(), p = e.getValue();
					for (int i = 0; i <= 8; i++) {
						double px = p.x + (c.x - p.x) * i / 8, py = p.y + (c.y - p.y) * i / 8;
						double dx = Math.max(0, Math.abs(px - x) - hw), dy = Math.max(0, Math.abs(py - y) - hh);
						clear = Math.min(clear, Math.hypot(dx, dy) - 2);
					}
				}
				for (double[] l : placed) {
					double dx = Math.max(0, Math.abs(l[0] - x) - hw - l[2]), dy = Math.max(0, Math.abs(l[1] - y) - hh * 2);
					clear = Math.min(clear, Math.hypot(dx, dy) - 4);
				}
				double score = Math.min(clear, 14) - dist * 0.08 - Math.abs(Math.sin((ang - base) / 2)) * 1.5;
				if (score > best) {
					best = score;
					bx = x;
					by = y;
				}
			}
		}
		placed.add(new double[]{bx, by, hw});
		return new double[]{bx, by};
	}

	static void relax(List<Node> orbs, Map<Node, Node> parent, Node root) {
		for (int it = 0; it < 60; it++) {
			for (int i = 0; i < orbs.size(); i++) {
				Node p = orbs.get(i);
				for (int j = i + 1; j < orbs.size(); j++) {
					Node o = orbs.get(j);
					double dx = o.x - p.x, dy = o.y - p.y, dd = Math.hypot(dx, dy);
					double gap = p.boon != null || o.boon != null ? 30 : MIN_GAP;
					if (dd >= gap) continue;
					if (dd < 0.01) { dx = 1; dy = 0; dd = 1; }
					double push = (gap - dd) / 2 / dd;
					if (p != root) { p.x -= dx * push; p.y -= dy * push; }
					if (o != root) { o.x += dx * push; o.y += dy * push; }
				}
			}
			// links pull back toward their normal length
			for (Node o : orbs) {
				Node p = parent.get(o);
				if (p == null || o == root) continue;
				double dx = o.x - p.x, dy = o.y - p.y, dd = Math.hypot(dx, dy);
				if (dd < 0.01) continue;
				double want = o.boon != null ? STEP * 0.5 : STEP * 1.05, k = (dd - want) / dd * 0.15;
				o.x -= dx * k;
				o.y -= dy * k;
			}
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
			double r = n.size * zoom * 1.4 * 0.55 + 3;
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
		// no authority yet: clicking an authority's star picks it
		if (data.mine == 0) {
			if (!n.item.plainName.contains("💹")) {
				TreeSounds.play("block.note_block.bass", 0.6f, 0.6f);
				return;
			}
			send(new byte[]{4, (byte) n.auth.id});
			TreeSounds.play("block.beacon.power_select", 0.8f, 1.2f);
			TreeSounds.play("block.amethyst_cluster.break", 0.8f, 1.1f);
			bursts.add(new Burst(n.x, n.y, n.rgb, new int[]{0}));
			return;
		}
		// another authority's star: click it twice to switch to it (costs points and resets your skills)
		if (!n.mine && n.item.plainName.contains("💹")) {
			if (pendingSwitch == n.auth.id && age - pendingAt < 80) {
				send(new byte[]{6, (byte) n.auth.id});
				TreeSounds.play("block.beacon.power_select", 0.8f, 0.9f);
				bursts.add(new Burst(n.x, n.y, n.rgb, new int[]{0}));
				pendingSwitch = -1;
			} else {
				pendingSwitch = n.auth.id;
				pendingAt = age;
				TreeSounds.play("block.note_block.pling", 0.6f, 0.8f);
			}
			return;
		}
		if (n.boon != null) {
			if (!n.mine || n.boon.state != 1) {
				TreeSounds.play("block.note_block.bass", 0.6f, 0.6f);
				return;
			}
			send(new byte[]{5, (byte) n.auth.id, (byte) n.boon.idx});
			TreeSounds.play("block.amethyst_block.place", 0.6f, 1.5f);
			return;
		}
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
		int ts = texSize(name);
		g.blit(RenderPipelines.GUI_TEXTURED, tex(name), x, y, 0f, 0f, s, s, ts, ts, ts, ts, color);
	}

	void imgRot(GuiGraphicsExtractor g, String name, double cx, double cy, double size, double rot, int color) {
		int s = (int) Math.round(size);
		if (s < 1) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) cx, (float) cy);
		m.rotate((float) rot);
		int ts = texSize(name);
		g.blit(RenderPipelines.GUI_TEXTURED, tex(name), -s / 2, -s / 2, 0f, 0f, s, s, ts, ts, ts, ts, color);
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


	static int mix(int a, int b, double f) {
		int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
		int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
		int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
		return (r << 16) | (g << 8) | bl;
	}

	/** a texture of any size, centred on (cx, cy), turned by rot */
	void imgTex(GuiGraphicsExtractor g, String name, double cx, double cy, double w, double h, double rot, int tw, int th, int color) {
		int iw = (int) Math.round(w), ih = (int) Math.round(h);
		if (iw < 1 || ih < 1) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) cx, (float) cy);
		m.rotate((float) rot);
		g.blit(RenderPipelines.GUI_TEXTURED, tex(name), -iw / 2, -ih / 2, 0f, 0f, iw, ih, tw, th, tw, th, color);
		m.popMatrix();
	}

	/** a link: burning bright with a spark running along it when unlocked, a dashed line in its colour when not */
	void drawLink(GuiGraphicsExtractor g, double wx1, double wy1, double wx2, double wy2, int rgb, boolean lit, boolean mine, double phase, double t) {
		double x1 = sx(wx1), y1 = sy(wy1), x2 = sx(wx2), y2 = sy(wy2);
		double a = mine ? 1 : 0.45, z = zoom;
		if (lit) {
			line(g, x1, y1, x2, y2, 11 * z, argb(rgb, 0.16 * a));
			line(g, x1, y1, x2, y2, 4.5 * z, argb(rgb, 0.55 * a));
			line(g, x1, y1, x2, y2, 1.8 * z, argb(mix(rgb, 0xFFFFFF, 0.7), 0.95 * a));
			if (mine) {
				double f = (t * 0.025 + phase) % 1;
				imgRot(g, "sparkle", x1 + (x2 - x1) * f, y1 + (y2 - y1) * f, 16 * z, t * 0.05, argb(0xFFFFFF, 0.9));
				img(g, "glow", x1 + (x2 - x1) * f, y1 + (y2 - y1) * f, 12 * z, argb(rgb, 0.8));
			}
			return;
		}
		double len = Math.hypot(x2 - x1, y2 - y1), dash = 6 * z, gap = 6 * z;
		if (len < 1) return;
		double ux = (x2 - x1) / len, uy = (y2 - y1) / len, off = (t * 0.3 * z) % (dash + gap);
		for (double d = off - dash; d < len; d += dash + gap) {
			double d0 = Math.max(0, d), d1 = Math.min(len, d + dash);
			if (d1 <= d0) continue;
			line(g, x1 + ux * d0, y1 + uy * d0, x1 + ux * d1, y1 + uy * d1, 1.8 * z, argb(rgb, (mine ? 0.7 : 0.35)));
		}
	}

	/** one stone: a socket with a gem (lit up and sparkling once unlocked), a nebula for ultimates, a sun for boons */
	void drawStone(GuiGraphicsExtractor g, Node n, double x, double y, double s, int st, double a, double t) {
		int c = n.rgb;
		boolean auth = n.item.plainName.contains("💹"), path = n.item.plainName.contains("‹ζ›");
		boolean ult = !auth && (n.item.plainName.contains("‹※›") || n.item.plainName.contains("‹ɪ›"));
		double p = 0.5 + 0.5 * Math.sin(t * 0.07 + n.x * 0.013 + n.y * 0.007);
		if (n.boon != null) {
			if (st == 2) img(g, "glow", x, y, s * 2.6, argb(c, (0.35 + 0.2 * p) * a));
			imgRot(g, "boon", x, y, s * 1.1, t * 0.008, argb(st == 2 ? mix(c, 0xFFFFFF, 0.25) : st == 1 ? c : mix(c, 0x0A0C14, 0.6), (st == 0 ? 0.8 : 1) * a));
			if (st == 2) img(g, "glow", x, y, s * 0.6, argb(0xFFFFFF, 0.7 * a));
			return;
		}
		if (ult) {
			double us = s * 1.5;
			if (st == 2) {
				img(g, "glow", x, y, us * 3.2, argb(c, (0.4 + 0.2 * p) * a));
				img(g, "glow", x, y, us * 1.6, argb(mix(c, 0xFFFFFF, 0.3), 0.6 * a));
			} else img(g, "glow", x, y, us * 2, argb(c, (st == 1 ? 0.2 : 0.08) * a));
			imgRot(g, "ult", x, y, us * 1.25, t * 0.012, argb(st == 0 ? mix(c, 0x0A0C14, 0.65) : c, (st == 2 ? 1 : 0.75) * a));
			imgRot(g, "ult", x, y, us * 0.8, -t * 0.02, argb(st == 2 ? mix(c, 0xFFFFFF, 0.5) : mix(c, 0x0A0C14, 0.4), (st == 2 ? 0.9 : 0.5) * a));
			img(g, "halo", x, y, us * 1.3, argb(c, (st == 2 ? 0.8 : 0.35) * a));
			if (st == 2) {
				img(g, "core", x, y, us * 0.45, argb(0xFFFFFF, 0.9 * a));
				sparkles(g, x, y, us * 0.75, c, a, t, 5);
			}
			return;
		}
		// bloom behind the stone
		if (st == 2) {
			img(g, "glow", x, y, s * (2.4 + 0.3 * p), argb(c, (0.42 + 0.18 * p) * a));
			img(g, "glow", x, y, s * 1.35, argb(mix(c, 0xFFFFFF, 0.4), 0.55 * a));
		} else if (st == 1) img(g, "glow", x, y, s * 1.7, argb(c, 0.14 * a));
		if (auth || path) img(g, "halo", x, y, s * 1.42, argb(st == 0 ? mix(c, 0x3B414E, 0.6) : c, (st == 2 ? 0.9 : 0.45) * a));
		img(g, "socket", x, y, s, argb(0xFFFFFF, a));
		if (st == 2) {
			// lit: the gem burns white-hot in its colour
			img(g, "gem", x, y, s, argb(mix(c, 0xFFFFFF, 0.45), a));
			img(g, "glow", x, y, s * 0.62, argb(0xFFFFFF, (0.65 + 0.25 * p) * a));
			sparkles(g, x, y, s * 0.62, c, a, t, auth ? 4 : 2);
		} else if (st == 1) {
			img(g, "gem", x, y, s, argb(mix(c, 0x10131C, 0.2), 0.95 * a));
		} else {
			img(g, "gem", x, y, s, argb(mix(c, 0x0A0C14, 0.74), 0.95 * a));
		}
		if (auth) imgRot(g, "sparkle", x, y, s * 1.5, Math.PI / 4 + t * 0.004, argb(0xFFFFFF, (st == 2 ? 0.6 : 0.25) * a));
	}

	/** little stars of light dancing around a stone */
	void sparkles(GuiGraphicsExtractor g, double x, double y, double r, int c, double a, double t, int n) {
		for (int i = 0; i < n; i++) {
			double ang = t * 0.03 + i * Math.PI * 2 / n + Math.sin(t * 0.05 + i) * 0.4;
			double rr = r * (0.8 + 0.35 * Math.sin(t * 0.07 + i * 1.7));
			double tw = 0.5 + 0.5 * Math.sin(t * 0.15 + i * 2.3);
			imgRot(g, "sparkle", x + Math.cos(ang) * rr, y + Math.sin(ang) * rr, r * (0.35 + 0.3 * tw), t * 0.02, argb(mix(c, 0xFFFFFF, 0.6), tw * a));
		}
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

		// deep blue space with drifting nebula clouds
		g.fillGradient(0, 0, width, height, 0xFF0B1631, 0xFF050913);
		for (int i = 0; i < 7; i++) {
			double wx = Math.cos(i * 2.1) * 900, wy = Math.sin(i * 1.7) * 750, p = 0.35;
			double px = width / 2.0 + (wx - camX * p) * zoom * p, py = height / 2.0 + (wy - camY * p) * zoom * p;
			double sz = (900 + 300 * (i % 3)) * Math.max(0.5, zoom * 0.8);
			imgTex(g, "clouds", px, py, sz, sz, i * 0.9 + t * 0.0004, 512, 512, argb(i % 3 == 0 ? 0x7A4FD0 : 0x3C6FE0, i % 3 == 0 ? 0.16 : 0.22));
		}
		for (double[] s : stars) {
			double px = width / 2.0 + (s[0] - camX * s[2]) * zoom * s[2];
			double py = height / 2.0 + (s[1] - camY * s[2]) * zoom * s[2];
			if (px < -4 || py < -4 || px > width + 4 || py > height + 4) continue;
			double tw = 0.45 + 0.55 * Math.sin(t * 0.05 + s[3]);
			img(g, "twinkle", px, py, 2 + s[2] * 5, argb(0xCFE0FF, 0.25 + 0.6 * tw * s[2]));
		}
		// light rays fanning out from the core
		double cx = sx(0), cy = sy(0);
		for (int i = 0; i < 12; i++) {
			double ang = i * Math.PI * 2 / 12 + t * 0.0012 + (i % 2) * 0.13;
			double len = (i % 3 == 0 ? 2600 : 1700) * Math.max(0.6, zoom);
			double th = (i % 2 == 0 ? 90 : 55) * Math.max(0.6, zoom);
			Matrix3x2fStack m = g.pose();
			m.pushMatrix();
			m.translate((float) cx, (float) cy);
			m.rotate((float) ang);
			g.blit(RenderPipelines.GUI_TEXTURED, tex("ray"), 0, (int) (-th / 2), 0f, 0f, (int) len, (int) th, 256, 32, 256, 32,
					argb(i % 3 == 1 ? 0x9FC8FF : 0xFFFFFF, 0.06 + 0.02 * Math.sin(t * 0.02 + i)));
			m.popMatrix();
		}
		// a soft glow behind each authority's branch
		for (Node n : nodes) {
			if (!n.item.plainName.contains("💹")) continue;
			img(g, "glow", sx(n.x * 1.6), sy(n.y * 1.6), 900 * zoom, argb(n.auth.rgb, n.mine ? 0.12 : 0.06));
		}

		// the core: layers of light, two rings turning against each other, a cross of light
		double pulse = 0.5 + 0.5 * Math.sin(t * 0.08);
		img(g, "glow", cx, cy, (420 + 40 * pulse) * zoom, argb(0x3A7BFF, 0.35));
		img(g, "glow", cx, cy, 220 * zoom, argb(0x8FC8FF, 0.75));
		imgRot(g, "ornate", cx, cy, 150 * zoom, t * 0.006, argb(0xCFE6FF, 0.75));
		imgRot(g, "ornate", cx, cy, 118 * zoom, -t * 0.01, argb(0xFFFFFF, 0.55));
		imgRot(g, "ult", cx, cy, 120 * zoom, t * 0.004, argb(0xBFE0FF, 0.6));
		img(g, "core", cx, cy, (100 + 8 * pulse) * zoom, argb(0xEAF6FF, 1));
		imgRot(g, "sparkle", cx, cy, (190 + 20 * pulse) * zoom, Math.PI / 4 + t * 0.002, argb(0xFFFFFF, 0.8));

		// links: unlocked ones burn bright and sparkle, the rest are dashed lines in their colour
		for (Trunk tr : trunks) drawLink(g, tr.x1(), tr.y1(), tr.x2(), tr.y2(), tr.rgb(), tr.mine() && !tr.dashed(), tr.mine(), 0.37, t);
		for (Link l : links) drawLink(g, l.a().x, l.a().y, l.b().x, l.b().y, l.rgb(), l.lit(), l.mine(), l.phase(), t);

		// branch names
		float ls = (float) Math.max(0.35, Math.min(1.5, zoom * 1.3));
		for (Label l : labels) {
			int w = font.width(l.text());
			Matrix3x2fStack m = g.pose();
			m.pushMatrix();
			m.translate((float) sx(l.x()), (float) sy(l.y()));
			m.scale(ls, ls);
			g.text(font, Component.literal(l.text()).withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(l.rgb()))), -w / 2, -4,
					argb(0xFFFFFF, l.mine() || data.mine == 0 ? 1 : 0.6), true);
			m.popMatrix();
		}

		// the stones
		hovered = pick(mx, my);
		for (Node n : nodes) {
			if (!n.isOrb()) continue;
			double x = sx(n.x), y = sy(n.y);
			double s = Math.max(2, n.size * zoom * 1.4) * (n == hovered ? 1.12 : 1);
			if (x < -s * 3 || y < -s * 3 || x > width + s * 3 || y > height + s * 3) continue;
			boolean lockedPage = n.mine && !n.page.open;
			int kind = lockedPage ? 3 : n.item.kind;
			boolean pick = data.mine == 0 && n.item.plainName.contains("💹");
			if (pick) kind = 2;
			int st = kind == 2 || kind == 6 ? 2 : kind == 1 ? 1 : 0; // 2 unlocked, 1 can unlock, 0 locked
			double a = n.mine || pick ? 1 : 0.6;
			drawStone(g, n, x, y, s, st, a, t);
			if (n == hovered) img(g, "halo", x, y, s * 1.65, argb(0xFFFFFF, 0.55 + 0.25 * Math.sin(t * 0.3)));
		}

		// unlock bursts
		for (Burst b : bursts) {
			double f = b.age()[0] / 24.0;
			double x = sx(b.x()), y = sy(b.y());
			imgRot(g, "ornate", x, y, (20 + 110 * f) * zoom, f * 2, argb(b.rgb(), 1 - f));
			img(g, "glow", x, y, (70 + 80 * f) * zoom, argb(b.rgb(), 0.8 * (1 - f)));
			imgRot(g, "sparkle", x, y, (80 + 60 * f) * zoom, f, argb(0xFFFFFF, 1 - f));
		}

		// dark edges
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, width, height, width, height, 0xC0000000);

		// header and footer
		g.centeredText(font, Component.literal(data.mine == 0 ? "C H O O S E   Y O U R   A U T H O R I T Y" : "S K I L L   T R E E").withStyle(Style.EMPTY.withBold(true)), width / 2, 10, 0xFFBFD8FF);
		if (data.mine == 0)
			g.centeredText(font, "Click an authority's star to choose it", width / 2, 22, 0xFF8FA3C0);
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
			if (data.mine == 0) {
				if (hovered.item.plainName.contains("💹")) {
					lines.add(Component.empty());
					lines.add(Component.literal("Click to choose " + hovered.auth.name + ".").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(hovered.rgb)).withBold(true)));
				}
			} else if (hovered.boon != null) {
				if (hovered.mine && hovered.boon.state == 0) {
					lines.add(Component.empty());
					lines.add(Component.literal("Unlock the skill it hangs off first.").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888)).withItalic(true)));
				}
			} else if (!hovered.mine && hovered.item.plainName.contains("💹")) {
				lines.add(Component.empty());
				boolean armed = pendingSwitch == hovered.auth.id && age - pendingAt < 80;
				lines.add(Component.literal(armed ? "Click again to switch to " + hovered.auth.name + "!" : "Click twice to switch to " + hovered.auth.name + ".")
						.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(hovered.rgb)).withBold(true)));
				lines.add(Component.literal("Costs " + data.switchCost + "⌀ and resets your skills.").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFD34D))));
			} else if (!hovered.mine) {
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
