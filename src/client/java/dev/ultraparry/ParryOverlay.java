package dev.ultraparry;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

/**
 * The parry sequence. Lives outside the death screen, so the arm keeps
 * animating on top of the game after the player has already respawned.
 *
 *   click                  feedbacker sound, animation starts
 *   CONTACT_AT             fist touches the Respawn button:
 *                          parry clang + white flash (+ shake),
 *                          PARRY STOP: arm frozen, other sounds frozen
 *                          screen cracks from the fist (GlassBreak)
 *   + hitstop              time resumes: explosion + RESPAWN (+ shake), arm finishes,
 *                          the cracked screen shatters, shards fly to the edges
 *
 * Tunables live in {@link ParryConfig} (Mod Menu).
 */
public final class ParryOverlay {
	private static final Identifier FEEDBACKER = id("feedbacker");
	private static final Identifier PARRY = id("parry");
	private static final Identifier EXPLOSION = id("explosion");

	// --- animation (green-screen video, 1920x1080 @ 60 fps) ---
	private static final int FRAMES = 56;
	private static final int FROZEN_FRAMES = 9;   // frames 0..8 are the video's own hitstop (identical)
	private static final int FLASH_FRAMES = 14;   // frames 0..13 carry the flash in the original
	private static final double FRAME_MS = 1000.0 / 60.0;
	// where the fist is on frame 0, in video pixels
	private static final float TIP_X = 1021, TIP_Y = 536;
	// textures are the video cropped to y = 386..1080
	private static final float CROP_Y = 386, VIDEO_W = 1920, VIDEO_H = 1080;
	private static final Identifier[] FRAME_TEX = new Identifier[FRAMES];
	static {
		for (int i = 0; i < FRAMES; i++) FRAME_TEX[i] = id("textures/gui/parry/" + i + ".png");
	}

	private static final long CONTACT_AT = 40;

	private static long start = -1;
	private static int stage;            // 0 swing, 1 parry stop, 2 finishing
	private static int targetX, targetY; // Respawn button centre, GUI coords
	private static long shakeAt = -1;
	private static ParryConfig cfg;      // snapshot for the running sequence

	private ParryOverlay() {}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("ultraparry", path);
	}

	private static void play(Minecraft mc, Identifier sound, SoundSource source, int volumePercent) {
		if (volumePercent <= 0) return;
		mc.getSoundManager().play(new SimpleSoundInstance(
			sound, source, volumePercent / 100.0F, 1.0F, SoundInstance.createUnseededRandom(),
			false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
	}

	public static boolean running() {
		return start >= 0;
	}

	public static void begin(int buttonCenterX, int buttonCenterY) {
		Minecraft mc = Minecraft.getInstance();
		cfg = ParryConfig.get();
		targetX = buttonCenterX;
		targetY = buttonCenterY;
		start = Util.getMillis();
		stage = 0;
		shakeAt = -1;
		// not UI: so the parry stop freezes it like every other game sound
		play(mc, FEEDBACKER, SoundSource.PLAYERS, cfg.feedbackerVolume);
	}

	private static void shake(ParryConfig.ShakeMoment moment) {
		if (cfg.shakeEnabled && (cfg.shakeMoment == moment || cfg.shakeMoment == ParryConfig.ShakeMoment.BOTH)) {
			shakeAt = Util.getMillis();
		}
	}

	/** Called every frame after screens are drawn. */
	public static void render(GuiGraphicsExtractor graphics, int width, int height) {
		if (start < 0) return;
		Minecraft mc = Minecraft.getInstance();
		long t = Util.getMillis() - start;
		if (t < CONTACT_AT) return;

		if (stage == 0) { // contact with the button
			stage = 1;
			if (cfg.freezeSounds) mc.getSoundManager().pauseAllExcept(SoundSource.UI);
			play(mc, PARRY, SoundSource.UI, cfg.parryVolume);
			shake(ParryConfig.ShakeMoment.PARRY);
			if (cfg.glassBreak) GlassBreak.crack(targetX, targetY, width, height);
		}

		long resumeAt = CONTACT_AT + cfg.hitstopMs;
		if (stage == 1 && t >= resumeAt) { // parry stop over
			stage = 2;
			if (cfg.freezeSounds) mc.getSoundManager().resume();
			play(mc, EXPLOSION, SoundSource.UI, cfg.explosionVolume);
			shake(ParryConfig.ShakeMoment.RESPAWN);
			GlassBreak.shatter(width, height);
			if (mc.player != null) mc.player.respawn();
		}

		int frame = t < resumeAt ? 0 : FROZEN_FRAMES + (int) ((t - resumeAt) / FRAME_MS);
		if (frame >= FRAMES) {
			start = -1;
			return;
		}

		// scale so the fist lands on the button and the arm still reaches the
		// bottom and right edges of the screen
		float k = Math.max(width / VIDEO_W,
			Math.max((height - targetY) / (VIDEO_H - TIP_Y), (width - targetX) / (VIDEO_W - TIP_X)));
		int x0 = Math.round(targetX - TIP_X * k);
		int y0 = Math.round(targetY - (TIP_Y - CROP_Y) * k);
		int x1 = Math.round(x0 + VIDEO_W * k);
		int y1 = Math.round(y0 + (VIDEO_H - CROP_Y) * k);
		float[] s = shakeOffset();
		graphics.pose().pushMatrix();
		graphics.pose().translate(s[0], s[1]);
		graphics.blit(FRAME_TEX[frame], x0, y0, x1, y1, 0.0F, 1.0F, 0.0F, 1.0F);
		graphics.pose().popMatrix();

		if (frame < FLASH_FRAMES && cfg.flashOpacity > 0) {
			int alpha = Math.round(cfg.flashOpacity * 2.55F);
			graphics.fill(0, 0, width, height, (alpha << 24) | 0xFFFFFF);
		}
	}

	/** Current screen-shake offset {dx, dy}; zero outside the shake window. */
	public static float[] shakeOffset() {
		if (shakeAt < 0 || cfg == null || cfg.shakeDurationMs <= 0) return new float[] {0, 0};
		long s = Util.getMillis() - shakeAt;
		if (s >= cfg.shakeDurationMs) {
			shakeAt = -1;
			return new float[] {0, 0};
		}
		float amp = cfg.shakeStrength * (1.0F - s / (float) cfg.shakeDurationMs);
		ThreadLocalRandom r = ThreadLocalRandom.current();
		return new float[] {(r.nextFloat() * 2 - 1) * amp, (r.nextFloat() * 2 - 1) * amp};
	}
}
