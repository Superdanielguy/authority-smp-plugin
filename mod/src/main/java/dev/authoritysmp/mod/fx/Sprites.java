package dev.authoritysmp.mod.fx;

import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;

import java.util.HashMap;
import java.util.Map;

/** The mod's particle textures. */
public final class Sprites {
	public static final String[] NAMES = {"glow", "core", "spark", "drop", "smoke", "ring", "mist", "ember", "shard", "star", "mote", "rune", "crescent", "fleck", "orb"};
	public static final Map<String, SimpleParticleType> TYPES = new HashMap<>();
	public static final Map<String, SpriteSet> SETS = new HashMap<>();

	private Sprites() {}

	public static TextureAtlasSprite get(String name) {
		SpriteSet s = SETS.get(name);
		return s == null ? null : s.first();
	}
}
