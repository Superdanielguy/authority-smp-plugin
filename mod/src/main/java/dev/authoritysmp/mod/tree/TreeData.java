package dev.authoritysmp.mod.tree;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The skill tree as the plugin sent it: every authority, its menu pages, and the items on them. */
public final class TreeData {
	public boolean opening;
	public int mine;
	public String points;
	/** skill points it costs to switch authorities */
	public int switchCost;
	public final List<Auth> auths = new ArrayList<>();

	public static final class Auth {
		public int id, rgb;
		public String name;
		public final List<Page> pages = new ArrayList<>();
		public final List<Boon> boons = new ArrayList<>();
	}

	/** a boon: hangs off the orb whose name contains `anchor`; state 0 = needs that skill, 1 = can buy, 2 = owned */
	public static final class Boon {
		public int idx, state;
		public String anchor;
		public Component name;
		public final List<Component> lore = new ArrayList<>();
	}

	public static final class Page {
		public int number, side;
		/** this page can be used now (your authority, and the path you picked) */
		public boolean open;
		public final List<Item> items = new ArrayList<>();
	}

	public static final class Item {
		public int slot, kind;
		/** the slot of the skill this one comes after (same page), or -1 to follow the menu's link lines */
		public int after = -1;
		public Component name;
		public String plainName = "";
		/** colour of the longest piece of its name (a path's own colour), -1 if none */
		public int rgb = -1;
		public final List<Component> lore = new ArrayList<>();
	}

	static int lastMainRgb;

	static Component text(DataInputStream in, int defaultRgb, StringBuilder plain) throws IOException {
		int n = in.readShort();
		int longest = -1;
		lastMainRgb = -1;
		MutableComponent c = Component.empty();
		for (int i = 0; i < n; i++) {
			String t = in.readUTF();
			int rgb = in.readInt(), f = in.readByte();
			if (plain != null) plain.append(t);
			if (rgb >= 0 && t.trim().length() > longest && t.trim().length() > 2) {
				longest = t.trim().length();
				lastMainRgb = rgb;
			}
			Style s = Style.EMPTY.withColor(TextColor.fromRgb(rgb < 0 ? defaultRgb : rgb)).withItalic((f & 2) != 0);
			if ((f & 1) != 0) s = s.withBold(true);
			if ((f & 4) != 0) s = s.withUnderlined(true);
			if ((f & 8) != 0) s = s.withStrikethrough(true);
			c.append(Component.literal(t).withStyle(s));
		}
		return c;
	}

	public static TreeData read(byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		in.readByte(); // 30
		TreeData d = new TreeData();
		d.opening = in.readBoolean();
		d.mine = in.readByte();
		d.points = in.readUTF();
		d.switchCost = in.readShort();
		int na = in.readByte();
		for (int a = 0; a < na; a++) {
			Auth au = new Auth();
			au.id = in.readByte();
			au.name = in.readUTF();
			au.rgb = in.readInt();
			int np = in.readByte();
			for (int p = 0; p < np; p++) {
				Page pg = new Page();
				pg.number = in.readByte();
				pg.side = in.readByte();
				pg.open = in.readBoolean();
				int ni = in.readShort();
				for (int i = 0; i < ni; i++) {
					Item it = new Item();
					it.slot = in.readByte() & 0xFF;
					it.kind = in.readByte();
					it.after = in.readByte();
					StringBuilder plain = new StringBuilder();
					it.name = text(in, 0xFFFFFF, plain);
					it.plainName = plain.toString();
					it.rgb = lastMainRgb;
					int nl = in.readShort();
					for (int l = 0; l < nl; l++) it.lore.add(text(in, 0xAAAAAA, null));
					pg.items.add(it);
				}
				au.pages.add(pg);
			}
			int nb = in.readByte();
			for (int b = 0; b < nb; b++) {
				Boon bo = new Boon();
				bo.idx = in.readByte();
				bo.anchor = in.readUTF();
				bo.state = in.readByte();
				bo.name = text(in, 0xFFFFFF, null);
				int nl = in.readShort();
				for (int l = 0; l < nl; l++) bo.lore.add(text(in, 0xAAAAAA, null));
				au.boons.add(bo);
			}
			d.auths.add(au);
		}
		return d;
	}
}
