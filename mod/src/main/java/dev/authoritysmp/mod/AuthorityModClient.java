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
		dev.authoritysmp.mod.tree.SkillScreen.warm();
		dev.authoritysmp.mod.fx.Shade.init();
		dev.authoritysmp.mod.fx.WrathSky.warm();
		ModUpdater.start();
		// /fxtest: shows every effect shader in front of you
		net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
				dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("fxtest").executes(ctx -> {
					dev.authoritysmp.mod.fx.Shade.test();
					ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal("§7Effect test: orb, glow, beam, ring, runes, slash, aura, blood (left to right), 15s"));
					return 1;
				})));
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
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Effects.tick(client);
			ScreenFx.tick();
		});
		HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(AuthorityMod.ID, "wrath_grade"), dev.authoritysmp.mod.fx.WrathSky::render);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(AuthorityMod.ID, "screen_fx"), ScreenFx::render);
	}
}
