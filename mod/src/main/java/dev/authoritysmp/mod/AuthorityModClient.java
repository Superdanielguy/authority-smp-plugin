package dev.authoritysmp.mod;

import dev.authoritysmp.mod.fx.FxPayload;
import dev.authoritysmp.mod.fx.Effects;
import dev.authoritysmp.mod.fx.FxParticle;
import dev.authoritysmp.mod.fx.ScreenFx;
import dev.authoritysmp.mod.fx.Sprites;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;

public final class AuthorityModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		dev.authoritysmp.mod.fx.FxParticle.init();
		dev.authoritysmp.mod.fx.ShaderQuad.init();
		Keys.init();
		ServerFog.init();
		dev.authoritysmp.mod.tree.SkillScreen.warm();
		ModUpdater.start();
		// /modupdate: check for a new build of the mod right now
		net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
				dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("modupdate").executes(ctx -> {
					var src = ctx.getSource();
					src.sendFeedback(net.minecraft.network.chat.Component.literal("§7Checking for a new Authority SMP mod build..."));
					ModUpdater.checkNow(msg -> src.getClient().execute(() ->
							src.sendFeedback(net.minecraft.network.chat.Component.literal("§eAuthority mod: §f" + msg))));
					return 1;
				})));
		// particle textures: keep each sprite set so the effects can build particles directly
		for (String name : Sprites.NAMES) {
			SimpleParticleType type = Sprites.TYPES.get(name);
			ParticleProviderRegistry.getInstance().register(type, sprites -> {
				Sprites.SETS.put(name, sprites);
				return (t, level, x, y, z, dx, dy, dz, random) -> new FxParticle(level, x, y, z, dx, dy, dz, sprites.get(random));
			});
		}
		// effects sent by the AuthoritySMP plugin
		PayloadTypeRegistry.clientboundPlay().register(FxPayload.TYPE, FxPayload.CODEC);
		// skill tree clicks back to the plugin
		PayloadTypeRegistry.serverboundPlay().register(dev.authoritysmp.mod.tree.ActPayload.TYPE, dev.authoritysmp.mod.tree.ActPayload.CODEC);
		ClientPlayNetworking.registerGlobalReceiver(FxPayload.TYPE, (payload, context) -> context.client().execute(() -> Effects.handle(payload.data())));
		net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, outline) -> !dev.authoritysmp.mod.fx.Spirit.hideOutline());
		net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, level, hand, pos, dir) ->
				level.isClientSide() && dev.authoritysmp.mod.fx.Spirit.unbreakable(level, pos) ? net.minecraft.world.InteractionResult.FAIL : net.minecraft.world.InteractionResult.PASS);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Keys.tick(client);
			Effects.tick(client);
			dev.authoritysmp.mod.fx.Corrupt.tick();
			ScreenFx.tick();
			dev.authoritysmp.mod.fx.TrialHud.tick();
			dev.authoritysmp.mod.tree.ElixirHud.tick();
			dev.authoritysmp.mod.tree.ThermoHud.tick();
		});
		// the elixir bar sits at the top where the boss bar was; any real boss bars move down below it
		HudElementRegistry.attachElementBefore(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.BOSS_BAR,
				Identifier.fromNamespaceAndPath(AuthorityMod.ID, "elixir"), dev.authoritysmp.mod.tree.ElixirHud::render);
		HudElementRegistry.replaceElement(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.BOSS_BAR, vanilla -> (g, delta) -> {
			int h = dev.authoritysmp.mod.tree.ElixirHud.height(g.guiWidth());
			g.pose().pushMatrix();
			g.pose().translate(0, h);
			vanilla.extractRenderState(g, delta);
			g.pose().popMatrix();
		});
		// Infernal Body's thermometer, on top of the hunger bar
		HudElementRegistry.attachElementAfter(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.FOOD_BAR,
				Identifier.fromNamespaceAndPath(AuthorityMod.ID, "thermometer"), dev.authoritysmp.mod.tree.ThermoHud::render);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(AuthorityMod.ID, "screen_fx"), ScreenFx::render);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(AuthorityMod.ID, "corrupt"), dev.authoritysmp.mod.fx.Corrupt::render);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(AuthorityMod.ID, "trial"), dev.authoritysmp.mod.fx.TrialHud::render);
	}
}
