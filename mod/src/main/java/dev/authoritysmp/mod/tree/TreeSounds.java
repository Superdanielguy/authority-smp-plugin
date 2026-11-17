package dev.authoritysmp.mod.tree;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.util.EnumMap;
import java.util.Map;

/**
 * While the skill tree is open the outside world goes silent (every sound channel but the interface and master is
 * turned down, and put back exactly as it was on close) and the tree plays its own ambience.
 */
final class TreeSounds {
	private TreeSounds() {}

	static final SoundSource[] WORLD = {SoundSource.MUSIC, SoundSource.RECORDS, SoundSource.WEATHER, SoundSource.BLOCKS,
			SoundSource.HOSTILE, SoundSource.NEUTRAL, SoundSource.PLAYERS, SoundSource.AMBIENT, SoundSource.VOICE};
	static final Map<SoundSource, Double> SAVED = new EnumMap<>(SoundSource.class);
	static SoundInstance drone, hum;
	static final RandomSource RND = RandomSource.create();

	static SimpleSoundInstance ui(String key, float vol, float pitch, boolean loop) {
		return new SimpleSoundInstance(Identifier.fromNamespaceAndPath("minecraft", key), SoundSource.UI, vol, pitch, RND, loop, 0,
				SoundInstance.Attenuation.NONE, 0, 0, 0, true);
	}

	static void play(String key, float vol, float pitch) {
		Minecraft.getInstance().getSoundManager().play(ui(key, vol, pitch, false));
	}

	static void muteWorld() {
		Minecraft mc = Minecraft.getInstance();
		if (!SAVED.isEmpty()) return;
		for (SoundSource s : WORLD) {
			OptionInstance<Double> o = mc.options.getSoundSourceOptionInstance(s);
			SAVED.put(s, o.get());
			o.set(0.0);
		}
		mc.getSoundManager().stop();
		drone = ui("ambient.soul_sand_valley.loop", 0.55f, 0.6f, true);
		hum = ui("block.beacon.ambient", 0.45f, 0.5f, true);
		mc.getSoundManager().play(drone);
		mc.getSoundManager().play(hum);
	}

	static void restoreWorld() {
		Minecraft mc = Minecraft.getInstance();
		if (drone != null) mc.getSoundManager().stop(drone);
		if (hum != null) mc.getSoundManager().stop(hum);
		drone = hum = null;
		for (Map.Entry<SoundSource, Double> e : SAVED.entrySet()) mc.options.getSoundSourceOptionInstance(e.getKey()).set(e.getValue());
		SAVED.clear();
	}

	/** now and then a distant chime, like something in the stars */
	static void ambience(int age) {
		if (age % 70 == 35 && RND.nextFloat() < 0.8f) play("block.amethyst_block.chime", 0.35f, 0.5f + RND.nextFloat() * 1.2f);
		if (age % 160 == 80) play("block.amethyst_block.resonate", 0.25f, 0.5f + RND.nextFloat() * 0.3f);
		if (age % 240 == 10) play("block.conduit.ambient.short", 0.35f, 0.6f);
	}
}
