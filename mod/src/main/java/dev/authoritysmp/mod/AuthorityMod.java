package dev.authoritysmp.mod;

import dev.authoritysmp.mod.fx.Sprites;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Registers the mod's particle types (their textures live in assets/authoritysmp). */
public final class AuthorityMod implements ModInitializer {
	public static final String ID = "authoritysmp";

	@Override
	public void onInitialize() {
		for (String name : Sprites.NAMES) {
			SimpleParticleType type = FabricParticleTypes.simple(true);
			Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath(ID, name), type);
			Sprites.TYPES.put(name, type);
		}
	}
}
