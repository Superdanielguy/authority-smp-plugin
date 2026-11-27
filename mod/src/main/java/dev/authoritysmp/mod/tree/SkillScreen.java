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
	static int texSize(String name) {
		return switch (name) {
			case "socket", "gem", "halo", "bloom", "flare", "sphere", "ringline", "bead", "nebula" -> 256;
			case "emblem_wrath", "emblem_heat", "emblem_sky", "emblem_life", "emblem_corruption" -> 512;
			case "mote" -> 32;
			default -> 128;
		};
	}

	/** the pipeline light is drawn with (additive where the game has one, so glows add up like real light) */
	static final com.mojang.blaze3d.pipeline.RenderPipeline LIGHT = Light.pipeline();

	/** registers the light pipeline at startup, before the game builds its pipelines */
	public static void warm() {}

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
		/** a boon sitting in the chain itself (skill, boon, next skill) instead of off to the side */
		boolean inline;
		/** the orb it hangs off */
		Node up;

		boolean isOrb() { return item.kind == 1 || item.kind == 2 || item.kind == 3 || item.kind == 6; }

		String key() { return auth.id + ":" + page.number + ":" + item.slot; }
	}

	record Link(Node a, Node b, boolean lit, boolean mine, int rgb, double phase) {}

	record Trunk(double x1, double y1, double x2, double y2, int rgb, boolean mine, boolean dashed) {}

	record Label(String text, double x, double y, int rgb, boolean mine, boolean big) {}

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
	/** 1 normally; drops to 0 as the tree fades out on exit */
	double fadeAll = 1;
	/** ticks since the exit began (-1 = not leaving) */
	int closing = -1;
	/** the warp in before the tree appears, the flash after it, and the warp out */
	static final int ENTER_T = 9, FLASH_T = 18, EXIT_ZOOM_T = 10, EXIT_T = 22;

	/** no clicking while warping in or out */
	boolean busy() { return age < ENTER_T || closing >= 0; }

	@Override
	public void onClose() {
		if (closing >= 0) return;
		closing = 0;
		tCamX = 0;
		tCamY = 0;
		tZoom = 0.012;
		TreeSounds.play("block.beacon.deactivate", 0.6f, 1.3f);
		TreeSounds.play("block.respawn_anchor.deplete", 0.5f, 1.4f);
		TreeSounds.play("item.trident.riptide_1", 0.35f, 1.6f);
	}
	double pressX, pressY;
	int pressButton = -1;
	Node hovered, lastHovered;

	/** only used to borrow the title-font drawing (the patron screen) */
	SkillScreen() {
		super(Component.literal("Skill Tree"));
	}

	/** opened straight out of the patron screen's white flash: skip the warp in and start at the flash */
	public SkillScreen(TreeData d, boolean fromPatron) {
		this(d);
		if (fromPatron) {
			age = ENTER_T;
			camX = 0;
			camY = 0;
			zoom = 0.45;
			tCamX = 0;
			tCamY = 0;
			tZoom = 0.6;
		}
	}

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
		if (mc.gui.screen() instanceof PatronScreen ps) ps.update(d);
		else if (mc.gui.screen() instanceof SkillScreen s) {
			// no authority any more (/patron): the patron screen takes over
			if (d.mine == 0) mc.gui.setScreen(new PatronScreen(d));
			else s.update(d);
		} else if (d.opening) mc.gui.setScreen(d.mine == 0 ? new PatronScreen(d) : new SkillScreen(d));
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
	/** a dark colour lifted only enough to show on the map, without washing it out */
	static int dim(int rgb) {
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255, m = Math.max(r, Math.max(g, b));
		if (m < 1) return 0x40104F;
		double k = m < 150 ? 150.0 / m : 1;
		return ((int) Math.min(255, r * k) << 16) | ((int) Math.min(255, g * k) << 8) | (int) Math.min(255, b * k);
	}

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
		boolean row = true;
		for (Node n : orbs) if (n.item.slot >= 9) row = false;
		if (row) {
			// a one-row menu (like a terminal's upgrades) reads left to right: it starts at the leftmost orb
			for (Node n : orbs) if (best == null || n.item.slot < best.item.slot) best = n;
			return best;
		}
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
		int na = Math.max(1, d.auths.size());
		for (int i = 0; i < d.auths.size(); i++) {
			TreeData.Auth a = d.auths.get(i);
			boolean mine = a.id == d.mine;
			// every authority keeps its place whichever one you use (the camera goes to yours instead)
			double axis = Math.toRadians(-90 + i * 360.0 / na);
			double wedge = Math.toRadians(360.0 / na * 0.84);
			layoutAuth(a, mine, axis, wedge);
		}
		if (first) {
			camX = 0;
			camY = 0;
			zoom = 0.1;
			// fly in onto the core in the middle
			tCamX = 0;
			tCamY = 0;
			tZoom = 0.6;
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
					// a terminal's upgrades: plain stones (only the terminals themselves get the galaxy)
					nd.shape = "hexagon";
					nd.size = 19;
					nd.special = false;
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
				// the line into a page lights once its first skill is bought (an open page alone isn't enough)
				litIn.put(r, mine && pg.open && owned(r) && owned(prevTop));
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
			litIn.put(r, mine && pg.open && owned(r) && owned(from));
			Node p0 = pathOrb.get(pg.side);
			int base = p0 != null && p0.item.rgb >= 0 ? p0.item.rgb : a.rgb;
			// the Path of Decay keeps its dark purple instead of being brightened like the others
			int col = p0 != null && p0.item.plainName.contains("ᴅᴇᴄᴀʏ") ? dim(base) : bright(base);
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
				// chain outward from where the page starts, both ways (terminal upgrades run right to left from the base)
				int rc = pr.item.slot % 9;
				for (int dir = -1; dir <= 1; dir += 2) {
					Node p = pr;
					for (int c = rc + dir; c >= 0 && c < 9; c += dir) {
						Node q = orbAt.get(c);
						if (q == null) continue;
						if (!parent.containsKey(q)) {
							parent.put(q, p);
							litIn.put(q, usable && owned(p) && owned(q));
						}
						p = q;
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
				// lit once this skill is bought (it may need a skill elsewhere, not the one it hangs off)
				litIn.put(o, usable && owned(o));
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
						litIn.put(o, lit && usable && owned(o) && owned(last));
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
		// anything that comes after a path's orb (even on page 1, like Frost Piercer) takes that path's colour
		for (Node o : orbs) {
			if (o.item.plainName.contains("‹ζ›")) continue;
			Node q = parent.get(o);
			for (int guard = 0; q != null && guard < 64; guard++, q = parent.get(q)) {
				if (q.item.plainName.contains("‹ζ›")) { o.rgb = q.rgb; break; }
			}
		}
		// every other boon that hangs off a plain link in the chain goes into the chain itself; the rest stay beside it
		int eligible = 0;
		for (Node o : orbs) {
			if (o.boon == null) continue;
			Node an = parent.get(o);
			Node only = null;
			int count = 0, boonsHere = 0;
			for (Map.Entry<Node, Node> e : parent.entrySet()) {
				if (e.getValue() != an) continue;
				if (e.getKey().boon != null) { boonsHere++; continue; }
				count++;
				only = e.getKey();
			}
			if (count != 1 || boonsHere != 1 || only.page != an.page) continue;
			if (eligible++ % 2 != 0) continue;
			o.inline = true;
			parent.put(only, o);
		}
		Map<Node, List<Node>> kids = new HashMap<>();
		for (Map.Entry<Node, Node> e : parent.entrySet()) {
			if (e.getKey().boon != null && !e.getKey().inline) continue; // side boons are placed beside their skill afterwards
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
			if (o.boon == null || o.inline) continue;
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
			c.up = p;
			links.add(new Link(p, c, litIn.getOrDefault(c, false), mine, c.rgb, (p.item.slot * 0.37 + c.item.slot * 0.11) % 1));
		}
		trunks.add(new Trunk(Math.cos(axis) * 48, Math.sin(axis) * 48, root.x - Math.cos(axis) * 17, root.y - Math.sin(axis) * 17, a.rgb, mine, false));
		labels.add(new Label(a.name, Math.cos(axis) * 110, Math.sin(axis) * 110, a.rgb, mine, true));
		List<double[]> placed = new ArrayList<>();
		for (Map.Entry<Node, String[]> e : pathLabel.entrySet()) {
			Node r = e.getKey();
			if (r.auth != a) continue;
			Node from = pathFrom.getOrDefault(r, root);
			double[] at = labelSpot(e.getValue()[0], r, from, orbs, parent, placed);
			labels.add(new Label(e.getValue()[0], at[0], at[1], Integer.parseInt(e.getValue()[1]),
					mine && (r.page.open || !anyOpen(a)), false));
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
			if (o.boon == null || o.inline) continue;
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
		double hw = textWidth(text, PATH_EM * 1.3, PATH_TRACK) / 2 + 3, hh = 7;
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
				double want = o.inline || p.inline ? STEP * 0.72 : o.boon != null ? STEP * 0.5 : STEP * 1.05, k = (dd - want) / dd * 0.15;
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
		TreeSounds.play("block.respawn_anchor.charge", 0.5f, 1.5f);
		TreeSounds.play("item.trident.riptide_1", 0.35f, 1.3f);
		TreeSounds.play("block.amethyst_block.resonate", 0.8f, 0.8f);
	}

	@Override
	public void removed() {
		TreeSounds.restoreWorld();
		if (closing < 0) TreeSounds.play("block.beacon.deactivate", 0.5f, 1.6f);
		send(new byte[]{2});
	}

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	public void tick() {
		age++;
		// the moment the warp breaks through into the tree
		if (age == ENTER_T) {
			TreeSounds.play("block.beacon.activate", 0.6f, 1.4f);
			TreeSounds.play("block.amethyst_cluster.break", 0.7f, 0.9f);
		}
		if (closing >= 0 && ++closing >= EXIT_T) {
			super.onClose();
			return;
		}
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
		if (busy()) { pressButton = -1; return true; }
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
		if (closing >= 0) return true;
		// R / space: back to the middle
		if (e.key() == 82 || e.key() == 32) {
			tCamX = 0;
			tCamY = 0;
			tZoom = 0.6;
			TreeSounds.play("block.amethyst_block.chime", 0.5f, 1.2f);
			return true;
		}
		return super.keyPressed(e);
	}

	static boolean owned(Node n) { return n != null && (n.item.kind == 2 || n.item.kind == 6); }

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

	void img(GuiGraphicsExtractor g, String name, double cx, double cy, double size, int color) { img(g, RenderPipelines.GUI_TEXTURED, name, cx, cy, size, color); }

	/** light: glows, blooms, flares, sparkles */
	void lit(GuiGraphicsExtractor g, String name, double cx, double cy, double size, int color) { img(g, LIGHT, name, cx, cy, size, color); }

	void img(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline pipe, String name, double cx, double cy, double size, int color) {
		if ((color >>> 24) < 2) return;
		// sub-pixel sizes: scale a fixed quad so small stones don't jitter
		double s = size;
		if (s < 0.6) return;
		if (cx + s < 0 || cy + s < 0 || cx - s > width || cy - s > height) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) cx, (float) cy);
		m.scale((float) (s / 64.0), (float) (s / 64.0));
		int ts = texSize(name);
		g.blit(pipe, tex(name), -32, -32, 0f, 0f, 64, 64, ts, ts, ts, ts, color);
		m.popMatrix();
	}

	void imgRot(GuiGraphicsExtractor g, String name, double cx, double cy, double size, double rot, int color) { imgRot(g, RenderPipelines.GUI_TEXTURED, name, cx, cy, size, rot, color); }

	void litRot(GuiGraphicsExtractor g, String name, double cx, double cy, double size, double rot, int color) { imgRot(g, LIGHT, name, cx, cy, size, rot, color); }

	void imgRot(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline pipe, String name, double cx, double cy, double size, double rot, int color) {
		if ((color >>> 24) < 2 || size < 0.6) return;
		if (cx + size < 0 || cy + size < 0 || cx - size > width || cy - size > height) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) cx, (float) cy);
		m.rotate((float) rot);
		m.scale((float) (size / 64.0), (float) (size / 64.0));
		int ts = texSize(name);
		g.blit(pipe, tex(name), -32, -32, 0f, 0f, 64, 64, ts, ts, ts, ts, color);
		m.popMatrix();
	}

	/** a soft beam of light from one point to another */
	void beam(GuiGraphicsExtractor g, double x1, double y1, double x2, double y2, double th, int color) {
		double dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy);
		if (len < 0.5 || th < 0.3 || (color >>> 24) < 2) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) x1, (float) y1);
		m.rotate((float) Math.atan2(dy, dx));
		m.scale((float) (len / 64.0), (float) (th / 32.0));
		g.blit(LIGHT, tex("beam"), 0, -16, 0f, 0f, 64, 32, 64, 32, 64, 32, color);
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

	/** a link: a beam of light with glitter and a spark running along it when unlocked, a dotted trail in its colour when not */
	void drawLink(GuiGraphicsExtractor g, double wx1, double wy1, double wx2, double wy2, int rgb, boolean lit, boolean mine, double phase, double t) {
		double x1 = sx(wx1), y1 = sy(wy1), x2 = sx(wx2), y2 = sy(wy2);
		double a = (mine ? 1 : 0.45) * fadeAll, z = zoom;
		double len = Math.hypot(x2 - x1, y2 - y1);
		if (len < 1) return;
		double ux = (x2 - x1) / len, uy = (y2 - y1) / len;
		if (lit) {
			double fl = 0.85 + 0.15 * Math.sin(t * 0.09 + phase * 6);
			beam(g, x1, y1, x2, y2, 26 * z, argb(rgb, 0.22 * a * fl));
			beam(g, x1, y1, x2, y2, 9 * z, argb(rgb, 0.75 * a));
			beam(g, x1, y1, x2, y2, 3.6 * z, argb(mix(rgb, 0xFFFFFF, 0.8), a));
			// glitter clinging to the beam
			int n = (int) (len / (14 * z));
			for (int i = 0; i < n; i++) {
				double h = Math.sin(i * 12.9898 + phase * 78.233) * 43758.5453;
				h -= Math.floor(h);
				double tw = 0.5 + 0.5 * Math.sin(t * (0.08 + h * 0.1) + h * 40);
				if (tw < 0.55) continue;
				double d = (i + h) / Math.max(1, n) * len, off = (h - 0.5) * 16 * z;
				lit(g, "mote", x1 + ux * d - uy * off, y1 + uy * d + ux * off, (2 + 3 * tw) * z, argb(mix(rgb, 0xFFFFFF, 0.6), (tw - 0.5) * 2 * a));
			}
			if (mine) {
				for (int k = 0; k < 2; k++) {
					double f = (t * 0.02 + phase + k * 0.5) % 1;
					double px = x1 + (x2 - x1) * f, py = y1 + (y2 - y1) * f;
					lit(g, "bloom", px, py, 26 * z, argb(rgb, 0.8));
					litRot(g, "flare", px, py, 30 * z, t * 0.03, argb(0xFFFFFF, 0.85));
				}
			}
			return;
		}
		// dotted: little points of light in the path's colour drifting along
		double step = 11 * z, off = (t * 0.25 * z) % step;
		for (double d = off; d < len; d += step) {
			double fade = Math.min(1, Math.min(d, len - d) / (14 * z));
			lit(g, "mote", x1 + ux * d, y1 + uy * d, 5.5 * z, argb(rgb, (mine ? 0.85 : 0.4) * fade * fadeAll));
		}
	}

	static double hash(double v) {
		double h = Math.sin(v * 12.9898) * 43758.5453;
		return h - Math.floor(h);
	}

	/** one stone: a glassy bead with a light inside it, burning white-hot with dust in the air once unlocked */
	void drawStone(GuiGraphicsExtractor g, Node n, double x, double y, double s, int st, double a, double t) {
		int c = n.rgb, hot = mix(c, 0xFFFFFF, 0.55);
		boolean auth = n.item.plainName.contains("💹"), path = n.item.plainName.contains("‹ζ›");
		boolean ult = !auth && n.special && (n.item.plainName.contains("‹※›") || n.item.plainName.contains("‹ɪ›"));
		double seed = n.x * 0.013 + n.y * 0.007;
		double p = 0.5 + 0.5 * Math.sin(t * 0.07 + seed);
		if (ult) {
			double us = s * 1.7;
			if (st == 2) {
				lit(g, "bloom", x, y, us * 4.2, argb(c, (0.45 + 0.15 * p) * a));
				litRot(g, "nebula", x, y, us * 1.9, t * 0.006, argb(c, 0.95 * a));
				litRot(g, "nebula", x, y, us * 1.4, -t * 0.011 + 2, argb(hot, 0.8 * a));
				litRot(g, "flare", x, y, us * 2.6, t * 0.002 + seed, argb(hot, 0.55 * a));
				lit(g, "bloom", x, y, us * 0.9, argb(0xFFFFFF, 0.95 * a));
				dust(g, x, y, us * 0.9, c, a, t, 10, seed);
			} else {
				lit(g, "bloom", x, y, us * 2.4, argb(c, (st == 1 ? 0.28 + 0.1 * p : 0.1) * a));
				litRot(g, "nebula", x, y, us * 1.6, t * 0.004, argb(st == 1 ? mix(c, 0x0A0C14, 0.35) : mix(c, 0x0A0C14, 0.65), 0.8 * a));
				img(g, "bead", x, y, us * 0.75, argb(0xFFFFFF, a));
				lit(g, "bloom", x, y, us * 0.45, argb(c, (st == 1 ? 0.7 : 0.3) * a));
			}
			lit(g, "ringline", x, y, us * 1.15, argb(c, (st == 2 ? 0.75 : st == 1 ? 0.45 : 0.2) * a));
			return;
		}
		double bs = n.boon != null ? s * 0.9 : s;
		// light behind the stone
		if (st == 2) {
			lit(g, "bloom", x, y, bs * (4.8 + 0.5 * p), argb(c, (0.65 + 0.15 * p) * a));
			lit(g, "bloom", x, y, bs * 2, argb(hot, 0.7 * a));
		} else if (st == 1) lit(g, "bloom", x, y, bs * 2.2, argb(c, (0.18 + 0.12 * p) * a));
		if (auth || path) {
			lit(g, "ringline", x, y, bs * 1.55, argb(st == 0 ? mix(c, 0x3B414E, 0.6) : c, (st == 2 ? 0.85 : 0.4) * a));
			litRot(g, "flare", x, y, bs * (st == 2 ? 3.6 : 2.2), Math.PI / 4 + t * 0.003, argb(st == 2 ? 0xFFFFFF : c, (st == 2 ? 0.55 : 0.2) * a));
		}
		// the bead itself
		img(g, "bead", x, y, bs, argb(0xFFFFFF, (st == 2 ? 0.5 : 1) * a));
		if (n.boon != null) litRot(g, "boon", x, y, bs * 1.05, t * 0.008, argb(st == 2 ? hot : st == 1 ? c : mix(c, 0x0A0C14, 0.55), (st == 0 ? 0.6 : 0.9) * a));
		// its rim catches the colour
		lit(g, "ringline", x, y, bs * 0.98, argb(st == 0 ? mix(c, 0x0A0C14, 0.5) : c, (st == 2 ? 0.95 : st == 1 ? 0.55 + 0.25 * p : 0.3) * a));
		// the light inside
		if (st == 2) {
			lit(g, "bloom", x, y, bs * 1.6, argb(c, a));
			lit(g, "glow", x, y, bs * 0.9, argb(hot, a));
			lit(g, "glow", x, y, bs * (0.5 + 0.08 * p), argb(0xFFFFFF, a));
			litRot(g, "flare", x, y, bs * 2.6, t * 0.004 + seed, argb(hot, 0.7 * a));
			dust(g, x, y, bs * 0.7, c, a, t, auth ? 9 : 6, seed);
		} else if (st == 1) {
			lit(g, "glow", x, y, bs * 0.6, argb(c, (0.55 + 0.3 * p) * a));
		} else {
			lit(g, "bloom", x, y, bs * 0.45, argb(c, 0.22 * a));
		}
	}

	/** dust in the air round a lit stone: specks of light rising out of it, fading as they drift */
	void dust(GuiGraphicsExtractor g, double x, double y, double r, int c, double a, double t, int n, double seed) {
		for (int i = 0; i < n; i++) {
			double h = hash(seed * 31 + i), cyc = 90 + 60 * h;
			double f = ((t + h * cyc) % cyc) / cyc;
			double ang = h * Math.PI * 2 + Math.sin(t * 0.02 + i) * 0.3;
			double rr = r * (0.6 + 1.6 * f);
			double px = x + Math.cos(ang) * rr, py = y + Math.sin(ang) * rr - f * r * 0.8;
			double al = Math.sin(Math.PI * f) * a;
			lit(g, "mote", px, py, r * (0.18 + 0.12 * h), argb(mix(c, 0xFFFFFF, 0.5), al));
			if (i % 3 == 0) litRot(g, "sparkle", px, py, r * 0.55 * (1 - f), t * 0.03, argb(0xFFFFFF, al * 0.8));
		}
	}

	/** little stars of light dancing around a stone */
	void sparkles(GuiGraphicsExtractor g, double x, double y, double r, int c, double a, double t, int n) {
		for (int i = 0; i < n; i++) {
			double ang = t * 0.03 + i * Math.PI * 2 / n + Math.sin(t * 0.05 + i) * 0.4;
			double rr = r * (0.8 + 0.35 * Math.sin(t * 0.07 + i * 1.7));
			double tw = 0.5 + 0.5 * Math.sin(t * 0.15 + i * 2.3);
			litRot(g, "sparkle", x + Math.cos(ang) * rr, y + Math.sin(ang) * rr, r * (0.35 + 0.3 * tw), t * 0.02, argb(mix(c, 0xFFFFFF, 0.6), tw * a));
		}
	}

	// ------------------------------------------------------------------ the title font

	/** sizes (in map units) and letter spacing (in ems) of path and authority names */
	static final double PATH_EM = 10, PATH_TRACK = 0.1, AUTH_EM = 12, AUTH_TRACK = 0.18;
	static final String SMALL_CAPS = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";

	/** the server's names use small capitals; the font only has capitals */
	static String norm(String s) {
		StringBuilder b = new StringBuilder();
		for (char c : s.toCharArray()) {
			int k = SMALL_CAPS.indexOf(c);
			char u = k >= 0 ? (char) ('A' + k) : Character.toUpperCase(c);
			if (u == ' ' || TreeFont.GLYPHS.containsKey(u)) b.append(u);
		}
		return b.toString().trim();
	}

	static double textWidth(String text, double em, double track) {
		String s = norm(text);
		double k = em / TreeFont.SIZE, w = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			double[] gl = TreeFont.GLYPHS.get(c);
			w += (gl == null ? TreeFont.SPACE : gl[4]) * k;
			if (i < s.length() - 1) w += track * em;
		}
		return w;
	}

	/**
	 * a name in the title font, centred on (cx, cy): a dark halo so it reads over light, a glow in its colour,
	 * the letters themselves, and a glint that sweeps across them now and then
	 */
	void fancyText(GuiGraphicsExtractor g, String text, double cx, double cy, double em, int rgb, double a, double track, double glow, double t, boolean big) {
		String s = norm(text);
		if (s.isEmpty() || em < 2) return;
		double w = textWidth(s, em, track);
		if (cx + w < 0 || cx - w > width || cy + em < 0 || cy - em > height) return;
		double k = em / TreeFont.SIZE, x0 = cx - w / 2;
		double pulse = 0.85 + 0.15 * Math.sin(t * 0.06 + cx * 0.01);
		// the glint: a band of light running left to right every few seconds
		double sweep = ((t * 0.012 + (cx + cy) * 0.0007) % 1.6) - 0.3;
		int fill = mix(rgb, 0xFFFFFF, big ? 0.5 : 0.4);
		for (int pass = 0; pass < 4; pass++) {
			double pen = x0;
			for (int i = 0; i < s.length(); i++) {
				char c = s.charAt(i);
				double[] gl = TreeFont.GLYPHS.get(c);
				if (gl == null) { pen += TreeFont.SPACE * k + track * em; continue; }
				double f = (pen - x0) / Math.max(1, w);
				int col;
				com.mojang.blaze3d.pipeline.RenderPipeline pipe;
				String tx;
				switch (pass) {
					case 0 -> { pipe = RenderPipelines.GUI_TEXTURED; tx = "font_glow"; col = argb(0x000000, 0.6 * a); }
					case 1 -> { pipe = LIGHT; tx = "font_glow"; col = argb(rgb, glow * 0.95 * a * pulse); }
					case 2 -> { pipe = RenderPipelines.GUI_TEXTURED; tx = "font"; col = argb(fill, a); }
					default -> {
						double gl2 = Math.max(0, 1 - Math.abs(f - sweep) * 6);
						pipe = LIGHT; tx = "font"; col = argb(0xFFFFFF, gl2 * gl2 * 0.9 * a);
					}
				}
				if ((col >>> 24) >= 2) {
					Matrix3x2fStack m = g.pose();
					m.pushMatrix();
					m.translate((float) (pen - (TreeFont.PAD - gl[3]) * k), (float) (cy - (TreeFont.CELL_H / 2.0 - 2.5) * k));
					m.scale((float) k, (float) k);
					int cw = (int) gl[2];
					g.blit(pipe, tex(tx), 0, 0, (float) gl[0], (float) gl[1], cw, TreeFont.CELL_H, cw, TreeFont.CELL_H, TreeFont.TEX_W, TreeFont.TEX_H, col);
					m.popMatrix();
				}
				pen += gl[4] * k + track * em;
			}
		}
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		double in = age + pt, out = closing < 0 ? -1 : closing + pt;
		double diag = Math.hypot(width, height);
		if (out < 0 && in < ENTER_T) {
			// warping in: the world sinks into deep blue, light rushes past and a star swells in the middle
			double p = in / ENTER_T;
			g.fill(0, 0, width, height, argb(0x050913, Math.pow(p, 1.4) * 0.92));
			g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, width, height, width, height, argb(0x0B1631, Math.min(1, p * 1.6)));
			warp(g, in, p, false);
			lit(g, "ringline", width / 2.0, height / 2.0, diag * 1.1 * (1 - p) + 20, argb(0x9FCBFF, p * 0.8));
			lit(g, "ringline", width / 2.0, height / 2.0, diag * 0.7 * (1 - p * p) + 10, argb(0xFFFFFF, p * 0.5));
			lit(g, "bloom", width / 2.0, height / 2.0, 30 + diag * 0.9 * p * p * p, argb(0x8FC0FF, 0.4 + 0.6 * p));
			lit(g, "bloom", width / 2.0, height / 2.0, 12 + diag * 0.35 * p * p, argb(0xFFFFFF, 0.5 + 0.5 * p));
			litRot(g, "flare", width / 2.0, height / 2.0, 60 + diag * 0.8 * p * p, in * 0.02, argb(0xFFFFFF, 0.3 + 0.7 * p));
			return;
		}
		if (out >= EXIT_ZOOM_T) {
			// the whole tree is now a single star far away: it winks out and the blue drains off the world
			double p = Math.min(1, (out - EXIT_ZOOM_T) / (EXIT_T - EXIT_ZOOM_T));
			g.fill(0, 0, width, height, argb(0x050913, Math.pow(1 - p, 1.3) * 0.92));
			g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, width, height, width, height, argb(0x0B1631, 1 - p));
			warp(g, out, (1 - p) * 0.6, true);
			double star = p < 0.25 ? 1 + p * 2 : Math.max(0, 1.5 * (1 - (p - 0.25) / 0.75));
			lit(g, "bloom", width / 2.0, height / 2.0, 40 * star + 10, argb(0x8FC0FF, Math.min(1, star)));
			lit(g, "bloom", width / 2.0, height / 2.0, 16 * star, argb(0xFFFFFF, Math.min(1, star)));
			litRot(g, "flare", width / 2.0, height / 2.0, 90 * star, out * 0.05, argb(0xFFFFFF, Math.min(1, star) * 0.9));
			if (p < 0.3) lit(g, "ringline", width / 2.0, height / 2.0, diag * p * 2.5, argb(0x9FCBFF, (0.3 - p) * 2.5));
			return;
		}
		drawTree(g, mx, my, pt);
		if (out < 0 && in < ENTER_T + FLASH_T) {
			// the flash as the tree appears
			double f = 1 - (in - ENTER_T) / FLASH_T;
			warp(g, in, f, false);
			g.fill(0, 0, width, height, argb(0xEAF4FF, Math.pow(f, 2.2) * 0.95));
			lit(g, "bloom", width / 2.0, height / 2.0, diag * (1.2 - 0.6 * f), argb(0x8FC0FF, f * 0.7));
		}
		if (out >= 0) {
			// pulling away: the tree shrinks into the distance while light streaks rush in toward it
			double p = out / EXIT_ZOOM_T;
			warp(g, out, 0.4 + 0.6 * p, true);
			g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, width, height, width, height, argb(0x050913, p));
		}
	}

	/** streaks of light rushing out from the middle of the screen (faster and longer the stronger it is) */
	void warp(GuiGraphicsExtractor g, double t, double strength, boolean inward) {
		if (strength <= 0.01) return;
		double cx = width / 2.0, cy = height / 2.0, diag = Math.hypot(width, height) * 0.6;
		for (int i = 0; i < 110; i++) {
			double h = hash(i * 3.17 + 0.5), h2 = hash(i * 7.71 + 1.3);
			double ang = h * Math.PI * 2;
			double f = (h2 + t * (0.035 + 0.04 * h) * (0.6 + strength)) % 1;
			if (inward) f = 1 - f; // rushing in toward the middle instead
			double r0 = diag * Math.pow(f, 1.8), len = diag * (0.05 + 0.35 * strength) * f;
			double r1 = r0 + len;
			double x0 = cx + Math.cos(ang) * r0, y0 = cy + Math.sin(ang) * r0;
			double x1 = cx + Math.cos(ang) * r1, y1 = cy + Math.sin(ang) * r1;
			int c = i % 4 == 0 ? 0xFFFFFF : i % 4 == 1 ? 0xBFDDFF : i % 4 == 2 ? 0x8FB8FF : 0xC9A8FF;
			double a = strength * Math.min(1, f * 3) * (0.5 + 0.5 * h2) * (inward ? Math.min(1, (1 - f) * 4 + 0.2) : 1);
			beam(g, x0, y0, x1, y1, (1.5 + 3 * h) * (0.6 + strength), argb(c, a));
		}
	}

	void drawTree(GuiGraphicsExtractor g, int mx, int my, float pt) {
		double t = age + pt;
		// glide the camera (quickly when diving out, slowly while flying in)
		double k = closing >= 0 ? 0.3 : age < 30 ? 0.06 : 0.18;
		// leaving: the whole tree fades as it pulls away, so only the core is left as the last star
		fadeAll = closing < 0 ? 1 : Math.max(0, 1 - (closing + pt) / 5.0);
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
			lit(g, "twinkle", px, py, 2 + s[2] * 5, argb(0xCFE0FF, 0.25 + 0.6 * tw * s[2]));
		}
		double cx = sx(0), cy = sy(0), z = zoom;
		// soft light rays fanning out from the core
		for (int i = 0; i < 10; i++) {
			double ang = i * Math.PI * 2 / 10 + t * 0.0012 + (i % 2) * 0.17;
			double len = (i % 3 == 0 ? 2600 : 1700) * Math.max(0.6, z);
			double th = (i % 2 == 0 ? 110 : 60) * Math.max(0.6, z);
			Matrix3x2fStack m = g.pose();
			m.pushMatrix();
			m.translate((float) cx, (float) cy);
			m.rotate((float) ang);
			m.scale((float) (len / 256.0), (float) (th / 32.0));
			g.blit(LIGHT, tex("ray"), 0, -16, 0f, 0f, 256, 32, 256, 32, 256, 32,
					argb(i % 3 == 1 ? 0x7FA8FF : 0xBFD8FF, 0.05 + 0.02 * Math.sin(t * 0.02 + i)));
			m.popMatrix();
		}
		// long thin streaks of light cutting right across the map
		for (int i = 0; i < 6; i++) {
			double ang = i * Math.PI / 3 + 0.42 + Math.sin(t * 0.003 + i) * 0.015;
			double len = 3200 * Math.max(0.7, z), fl = 0.6 + 0.4 * Math.sin(t * 0.03 + i * 1.3);
			double ex = Math.cos(ang) * len, ey = Math.sin(ang) * len;
			beam(g, cx - ex, cy - ey, cx + ex, cy + ey, 5 * Math.max(0.7, z), argb(0xBFDDFF, 0.16 * fl));
			beam(g, cx - ex, cy - ey, cx + ex, cy + ey, 1.6 * Math.max(0.7, z), argb(0xFFFFFF, 0.35 * fl));
		}
		// a soft glow behind each authority's branch
		for (Node n : nodes) {
			if (!n.item.plainName.contains("💹")) continue;
			lit(g, "bloom", sx(n.x * 1.6), sy(n.y * 1.6), 1100 * z, argb(n.auth.rgb, (n.mine ? 0.16 : 0.08) * fadeAll));
		}

		// the core: a sphere of white light inside layers of bloom, a starburst and rings of light turning round it
		double pulse = 0.5 + 0.5 * Math.sin(t * 0.08), slow = 0.5 + 0.5 * Math.sin(t * 0.027);
		lit(g, "bloom", cx, cy, (900 + 60 * slow) * z, argb(0x2A5CFF, 0.45));
		lit(g, "bloom", cx, cy, (480 + 30 * pulse) * z, argb(0x6FA8FF, 0.6));
		lit(g, "bloom", cx, cy, 260 * z, argb(0xBFE0FF, 0.75));
		litRot(g, "flare", cx, cy, (640 + 40 * pulse) * z, t * 0.0015, argb(0xCFE4FF, 0.75));
		litRot(g, "flare", cx, cy, (420 + 30 * slow) * z, -t * 0.0022 + 0.39, argb(0x8FBFFF, 0.55));
		// rings of light: a crisp one hugging the sphere and fainter ones breathing out from it
		lit(g, "ringline", cx, cy, 170 * z, argb(0xDDEEFF, 0.75));
		for (int q = 0; q < 3; q++) {
			double f = ((t * 0.006 + q / 3.0) % 1);
			lit(g, "ringline", cx, cy, (170 + 260 * f) * z, argb(0x9FCBFF, 0.4 * (1 - f) * (1 - f)));
		}
		imgRot(g, "ornate", cx, cy, 205 * z, t * 0.004, argb(0xCFE6FF, 0.35));
		litRot(g, "ornate", cx, cy, 230 * z, -t * 0.006, argb(0x9FC8FF, 0.3));
		lit(g, "sphere", cx, cy, 150 * z, argb(0xEAF4FF, 1));
		lit(g, "bloom", cx, cy, (120 + 14 * pulse) * z, argb(0xFFFFFF, 1));
		lit(g, "bloom", cx, cy, 70 * z, argb(0xFFFFFF, 1));
		litRot(g, "sparkle", cx, cy, (210 + 20 * pulse) * z, Math.PI / 4 + t * 0.002, argb(0xFFFFFF, 0.7));
		// motes of light circling and falling into it
		for (int i = 0; i < 28; i++) {
			double h = hash(i * 7.31), cyc = 160 + 120 * h;
			double f = ((t + h * cyc) % cyc) / cyc;
			double ang = h * Math.PI * 2 + f * (1.5 + h);
			double rr = (95 + 190 * h) * (1 - f * 0.75) * z;
			double al = Math.sin(Math.PI * f);
			lit(g, "mote", cx + Math.cos(ang) * rr, cy + Math.sin(ang) * rr, (4 + 5 * h) * z, argb(i % 3 == 0 ? 0xFFFFFF : 0xA8CCFF, 0.9 * al));
		}

		// links: unlocked ones burn bright and sparkle, the rest are dashed lines in their colour
		for (Trunk tr : trunks) drawLink(g, tr.x1(), tr.y1(), tr.x2(), tr.y2(), tr.rgb(), tr.mine() && !tr.dashed(), tr.mine(), 0.37, t);
		for (Link l : links) drawLink(g, l.a().x, l.a().y, l.b().x, l.b().y, l.rgb(), l.lit(), l.mine(), l.phase(), t);

		// branch and authority names
		for (Label l : labels) {
			// sized like the game font was: grows with zoom up to a point, never vanishes zoomed out
			double em = (l.big() ? AUTH_EM : PATH_EM) * Math.max(0.35, Math.min(1.5, zoom * 1.3));
			double al = l.mine() || data.mine == 0 ? 1 : 0.55;
			if (closing >= 0) al *= Math.max(0, 1 - closing / 4.0); // names fade as the tree pulls away
			fancyText(g, l.text(), sx(l.x()), sy(l.y()), em, l.rgb(), al, l.big() ? AUTH_TRACK : PATH_TRACK, l.big() ? 1 : 0.8, t, l.big());
		}

		// the stones
		hovered = pick(mx, my);
		for (Node n : nodes) {
			if (!n.isOrb()) continue;
			double x = sx(n.x), y = sy(n.y);
			if (fadeAll <= 0.01) continue;
			double s = Math.max(closing >= 0 ? 0 : 2, n.size * zoom * 1.4) * (n == hovered ? 1.12 : 1);
			if (x < -s * 3 || y < -s * 3 || x > width + s * 3 || y > height + s * 3) continue;
			boolean lockedPage = n.mine && !n.page.open;
			int kind = lockedPage ? 3 : n.item.kind;
			boolean pick = data.mine == 0 && n.item.plainName.contains("💹");
			if (pick) kind = 2;
			int st = kind == 2 || kind == 6 ? 2 : kind == 1 ? 1 : 0; // 2 unlocked, 1 can unlock, 0 locked
			double a = (n.mine || pick ? 1 : 0.6) * fadeAll;
			drawStone(g, n, x, y, s, st, a, t);
			if (n == hovered) {
				lit(g, "ringline", x, y, s * 1.5, argb(0xFFFFFF, 0.55 + 0.25 * Math.sin(t * 0.3)));
				lit(g, "bloom", x, y, s * 2.4, argb(n.rgb, 0.25));
			}
		}

		// unlock bursts
		for (Burst b : bursts) {
			double f = b.age()[0] / 24.0;
			double x = sx(b.x()), y = sy(b.y());
			litRot(g, "ornate", x, y, (20 + 110 * f) * zoom, f * 2, argb(b.rgb(), 1 - f));
			lit(g, "ringline", x, y, (20 + 160 * f) * zoom, argb(mix(b.rgb(), 0xFFFFFF, 0.5), (1 - f) * (1 - f)));
			lit(g, "bloom", x, y, (90 + 120 * f) * zoom, argb(b.rgb(), 0.9 * (1 - f)));
			litRot(g, "flare", x, y, (120 + 80 * f) * zoom, f, argb(0xFFFFFF, 1 - f));
		}

		// dark edges
		g.blit(RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0f, 0f, width, height, width, height, 0xC0000000);

		// header and footer
		fancyText(g, data.mine == 0 ? "Choose your Authority" : "Skill Tree", width / 2.0, 15, 15, 0x8FC0FF, 1, 0.22, 1, t, true);
		if (data.mine == 0)
			g.centeredText(font, "Click an authority's star to choose it", width / 2, 32, 0xFF8FA3C0);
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
					lines.add(authLine("ᴄʟɪᴄᴋ ᴛᴏ ᴄʜᴏᴏsᴇ ", hovered.auth.name, ".", hovered));
				}
			} else if (hovered.boon != null) {
				if (hovered.mine && hovered.boon.state == 0) {
					lines.add(Component.empty());
					lines.add(Component.literal("Unlock the skill it hangs off first.").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888)).withItalic(true)));
				}
			} else if (!hovered.mine && hovered.item.plainName.contains("💹")) {
				lines.add(Component.empty());
				boolean armed = pendingSwitch == hovered.auth.id && age - pendingAt < 80;
				lines.add(armed ? authLine("ᴄʟɪᴄᴋ ᴀɢᴀɪɴ ᴛᴏ sᴡɪᴛᴄʜ ᴛᴏ ", hovered.auth.name, "!", hovered)
						: authLine("ᴄʟɪᴄᴋ ᴛᴡɪᴄᴇ ᴛᴏ sᴡɪᴛᴄʜ ᴛᴏ ", hovered.auth.name, ".", hovered));
				// the same as a skill's cost in its lore ("&8Cost: &e⌀ 30") and the menus' red warnings
				lines.add(Component.literal("Cost: ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x555555)))
						.append(Component.literal("⌀ " + data.switchCost).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFFF55)))));
				lines.add(Component.empty());
				lines.add(Component.literal("Warning: Switching deletes your current skills!").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFF5555))));
			} else if (!hovered.mine) {
				lines.add(Component.empty());
				lines.add(Component.literal("Only users of " + hovered.auth.name + " can unlock this.").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888)).withItalic(true)));
			} else if (!hovered.page.open) {
				lines.add(Component.empty());
				lines.add(Component.literal(hovered.page.side != 0 ? "Pick this path (and its skills) to open this branch." : "Unlock the skill before it to open this branch.")
						.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888)).withItalic(true)));
			} else if (hovered.item.kind == 3) {
				// locked: say what opens it (a path that isn't picked, or the skill it hangs off)
				String hint = "Unlock the skill it hangs off first.";
				if (!hovered.item.plainName.contains("‹ζ›")) {
					for (Node q = hovered.up; q != null; q = q.up) {
						if (q.item.plainName.contains("‹ζ›")) {
							if (!(q.item.kind == 2 || q.item.kind == 6)) hint = "Pick this path (and its skills) to open this branch.";
							break;
						}
					}
				}
				lines.add(Component.empty());
				lines.add(Component.literal(hint).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888)).withItalic(true)));
			}
			g.setComponentTooltipForNextFrame(font, lines, mx, my);
		}
	}

	/** text in the small capitals the menus use ("ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ") */
	static String smallCaps(String in) {
		String from = "abcdefghijklmnopqrstuvwxyz", to = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";
		StringBuilder b = new StringBuilder();
		for (char c : in.toCharArray()) {
			int k = from.indexOf(Character.toLowerCase(c));
			b.append(k < 0 ? c : to.charAt(k));
		}
		return b.toString();
	}

	/** the colour the orb's own name gives its authority (the "ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ sᴋʏ" part), or the map colour */
	static int nameColour(Node n) {
		int[] c = {-1};
		n.item.name.visit((style, text) -> {
			if (!text.isBlank() && style.getColor() != null) c[0] = style.getColor().getValue();
			return java.util.Optional.empty();
		}, Style.EMPTY);
		return c[0] < 0 ? n.rgb : c[0];
	}

	/** "ᴄʟɪᴄᴋ ᴛᴡɪᴄᴇ ᴛᴏ sᴡɪᴛᴄʜ ᴛᴏ sᴋʏ." in the authority's colour, its name bold like the title */
	static Component authLine(String lead, String name, String end, Node n) {
		Style st = Style.EMPTY.withColor(TextColor.fromRgb(nameColour(n)));
		return Component.literal(lead).withStyle(st)
				.append(Component.literal(smallCaps(name.toLowerCase())).withStyle(st.withBold(true)))
				.append(Component.literal(end).withStyle(st));
	}
}
