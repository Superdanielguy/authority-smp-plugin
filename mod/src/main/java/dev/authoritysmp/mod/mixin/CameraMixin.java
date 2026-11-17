package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.fx.ScreenFx;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.ThreadLocalRandom;

/** Screen shake: nudges the camera a little after vanilla sets it up (never moves where you aim). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow protected abstract void setRotation(float yRot, float xRot);
	@Shadow public abstract float yRot();
	@Shadow public abstract float xRot();

	@Inject(method = "update", at = @At("TAIL"))
	private void authoritysmp$shake(DeltaTracker delta, CallbackInfo ci) {
		float s = ScreenFx.shake;
		if (s <= 0) return;
		ThreadLocalRandom r = ThreadLocalRandom.current();
		setRotation(yRot() + (float) r.nextGaussian() * s * 0.6f, xRot() + (float) r.nextGaussian() * s * 0.6f);
	}
}
