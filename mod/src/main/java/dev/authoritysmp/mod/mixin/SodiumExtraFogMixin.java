package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.ServerFog;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium Extra's fog controls act as vanilla while on the Authority server (skipped if Sodium Extra isn't installed) */
@Pseudo
@Mixin(targets = "me.flashyreese.mods.sodiumextra.client.fog.FogDistanceHelper", remap = false)
public abstract class SodiumExtraFogMixin {
	@Inject(method = "getAtmosphericSettings", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	@SuppressWarnings({"rawtypes", "unchecked"})
	private static void authority$vanillaAtmosphericFog(ClientLevel level, CallbackInfoReturnable cir) {
		if (!ServerFog.fogLocked()) return;
		Object v = ServerFog.vanilla();
		if (v != null) cir.setReturnValue(v);
	}

	@Inject(method = "shouldModifyProtectedGameplayFog", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private static void authority$vanillaGameplayFog(CallbackInfoReturnable<Boolean> cir) {
		if (ServerFog.fogLocked()) cir.setReturnValue(false);
	}
}
