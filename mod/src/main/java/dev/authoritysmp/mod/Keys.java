package dev.authoritysmp.mod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Controls > Authority SMP: keys that run /skill, /ability 1 and /ability 2 (unbound until you set them) */
public final class Keys {
	static KeyMapping TREE, A1, A2;

	static void init() {
		KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("authoritysmp", "main"));
		TREE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.authoritysmp.skilltree", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), cat));
		A1 = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.authoritysmp.ability1", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), cat));
		A2 = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.authoritysmp.ability2", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), cat));
	}

	static void tick(Minecraft mc) {
		if (mc.player == null || mc.getConnection() == null) {
			while (TREE.consumeClick()) {}
			while (A1.consumeClick()) {}
			while (A2.consumeClick()) {}
			return;
		}
		while (TREE.consumeClick()) mc.getConnection().sendCommand("skill");
		while (A1.consumeClick()) mc.getConnection().sendCommand("ability 1");
		while (A2.consumeClick()) mc.getConnection().sendCommand("ability 2");
	}
}
