package dev.authoritysmp.mod.tree;

import java.util.HashMap;
import java.util.Map;

/**
 * The skill tree's title font: Cinzel Bold (SIL Open Font License, by Natanael Gama) baked into an atlas
 * ({@code font.png}) with a blurred copy for its glow ({@code font_glow.png}). Generated - don't edit by hand.
 */
final class TreeFont {
	private TreeFont() {}

	/** the atlas, the height of one cell and its padding, and the font's size in atlas pixels */
	static final int TEX_W = 1024, TEX_H = 440, CELL_H = 110, PAD = 18, SIZE = 64;
	static final double SPACE = 16.0;

	/** x, y, cell width, left bearing, advance */
	static final Map<Character, double[]> GLYPHS = new HashMap<>();

	static void put(char c, double x, double y, double w, double l, double adv) { GLYPHS.put(c, new double[]{x, y, w, l, adv}); }

	static {
		put('A', 0, 0, 87, -2, 45.9);
		put('B', 87, 0, 79, 0, 43.1);
		put('C', 166, 0, 86, 0, 49.9);
		put('D', 252, 0, 89, 0, 53.0);
		put('E', 341, 0, 76, 0, 40.4);
		put('F', 417, 0, 74, 0, 38.1);
		put('G', 491, 0, 90, 0, 53.5);
		put('H', 581, 0, 91, 0, 55.1);
		put('I', 672, 0, 61, 0, 24.7);
		put('J', 733, 0, 61, 0, 24.6);
		put('K', 794, 0, 87, 0, 48.5);
		put('L', 881, 0, 76, 0, 39.5);
		put('M', 0, 110, 99, -1, 61.0);
		put('N', 99, 110, 91, 0, 55.4);
		put('O', 190, 110, 92, 0, 56.2);
		put('P', 282, 110, 78, 0, 42.0);
		put('Q', 360, 110, 123, 0, 56.5);
		put('R', 483, 110, 87, 0, 47.8);
		put('S', 570, 110, 73, 0, 37.0);
		put('T', 643, 110, 79, 0, 42.7);
		put('U', 722, 110, 89, 0, 52.6);
		put('V', 811, 110, 87, -3, 46.6);
		put('W', 898, 110, 102, -2, 62.2);
		put('X', 0, 220, 87, -2, 46.7);
		put('Y', 87, 220, 86, -3, 45.0);
		put('Z', 173, 220, 78, 0, 42.3);
		put('0', 251, 220, 78, 0, 41.8);
		put('1', 329, 220, 61, 0, 25.1);
		put('2', 390, 220, 75, 0, 39.5);
		put('3', 465, 220, 72, 0, 36.0);
		put('4', 537, 220, 76, 0, 39.6);
		put('5', 613, 220, 71, 0, 35.5);
		put('6', 684, 220, 76, 0, 40.3);
		put('7', 760, 220, 71, 0, 34.8);
		put('8', 831, 220, 75, 0, 38.6);
		put('9', 906, 220, 76, 0, 40.3);
		put('\'', 0, 330, 49, 0, 12.8);
		put('-', 49, 330, 60, 0, 24.3);
		put('.', 109, 330, 50, 0, 14.2);
		put(',', 159, 330, 51, 0, 14.8);
		put(':', 210, 330, 50, 0, 14.2);
		put('!', 260, 330, 53, 0, 17.2);
		put('?', 313, 330, 66, 0, 29.5);
		put('&', 379, 330, 91, 0, 51.6);
		put('(', 470, 330, 63, 0, 27.1);
		put(')', 533, 330, 63, 0, 27.1);
		put('/', 596, 330, 63, 0, 27.3);
		put('+', 659, 330, 67, 0, 30.8);
		put('%', 726, 330, 83, 0, 47.4);
	}
}
