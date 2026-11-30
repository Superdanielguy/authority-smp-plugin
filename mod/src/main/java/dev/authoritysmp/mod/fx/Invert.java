package dev.authoritysmp.mod.fx;

/**
 * Inverted World (77 from the server: you're inside the field, for this many ticks, sent again while you stay):
 * your view rolls a full half turn, so up is down and left is right. It turns over with a sickening lurch and a
 * little overshoot, sways while you're in it, and rights itself the same way once the field lets you go.
 */
public final class Invert {
	private Invert() {}

	static int left;
	static float angle, prevAngle, speed;
	static int age;

	public static void hit(int ticks) {
		boolean fresh = left <= 0 && angle < 5;
		left = Math.max(left, ticks);
		if (fresh) {
			age = 0;
			ScreenFx.holdVignette(0.55f, 0x6B5A8E);
			ScreenFx.addShake(0.6f);
		}
	}

	public static void tick() {
		prevAngle = angle;
		if (left > 0) { left--; age++; }
		float target = left > 0 ? 180f : 0f;
		// a spring: it lurches over, overshoots a little and settles
		speed += (target - angle) * 0.045f;
		speed *= 0.80f;
		angle += speed;
		if (left > 0) {
			// a slow sway while you're in it
			angle += (float) Math.sin(age * 0.07) * 0.35f;
			if (age % 30 == 0) ScreenFx.holdVignette(0.25f, 0x6B5A8E);
		}
		if (left <= 0 && Math.abs(angle) < 0.05f && Math.abs(speed) < 0.05f) { angle = 0; speed = 0; }
	}

	public static float roll(float partial) {
		if (angle == 0 && prevAngle == 0) return 0;
		return prevAngle + (angle - prevAngle) * partial;
	}

	public static void reset() { left = 0; angle = prevAngle = speed = 0; }
}
