package dev.ultraparry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * ULTRAKILL death screen, timed after real-time gameplay recordings (60 fps):
 *
 *   0 ms        world tints red, diagnostic lines print one by one (67 ms apart),
 *               red glitch blocks flicker
 *   2000 ms     camera-off: full-screen red squeezes to a band and is gone (~70 ms);
 *               then all black: [YOU ARE DEAD], death cause, skull, "Press [R] TO RESTART"
 *   + 600 ms    laugh loop, 1.0 s: "HA" + open jaw for 0.5 s, closed jaw for 0.5 s
 */
public final class UltraDeath {
	private static final FontDescription VCR = new FontDescription.Resource(Identifier.fromNamespaceAndPath("ultraparry", "vcr"));
	private static final Identifier SKULL_IDLE = id("textures/gui/death/skull_a.png");  // before the first laugh
	private static final Identifier SKULL_LAUGH = id("textures/gui/death/skull_b.png"); // jaw open
	private static final Identifier SKULL_REST = id("textures/gui/death/skull_c.png");  // jaw closed
	private static final Identifier SND_DIAG = id("death_diag");
	private static final Identifier SND_SHUTDOWN = id("death_shutdown");
	private static final Identifier SND_LOOP = id("death_loop");

	private static final int ORANGE = 0xFFF0882A;
	private static final int RED = 0xFFD80A10;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int TINT_RGB = 0xB92200;   // the red of the video

	// text from the video; true = red (error) line, false = orange
	private static final String[] LINES = {
		"WARNING: EXTREME DAMAGE SUSTAINED.",
		"RUNNING DIAGNOSTIC",
		"!ERROR: ARM CORE MODULE #1 NOT RESPONDING",
		"!ERROR: ARM CORE MODULE #2 NOT RESPONDING",
		"WARNING: COMBAT SYSTEMS INOPERABLE",
		"ATTEMPTING RECONSTRUCTION",
		"!ERROR: SELF-REPAIR NEXUS NOT RESPONDING",
		"!INSUFFICIENT BLOOD.",
		"!INSUFFICIENT BLOOD.",
		"INITIATING ESCAPE PROTOCOL",
		"ATTEMPTING CONNECTION WITH LIMBIC MODULES",
		"!ERROR: LEG CORE MODULE #1 NOT RESPONDING",
		"!ERROR: LEG CORE MODULE #2 NOT RESPONDING",
		"WARNING: UNABLE TO SUSTAIN MOTOR FUNCTIONS",
		"!ERROR: VISUAL CORTEX MALFUNCTION",
		"!ERROR: LIMBIC FUNCTION NOT RESPONDING",
		"!INSUFFICIENT BLOOD.",
		"!INSUFFICIENT BLOOD.",
		"WARNING: UNABLE TO SUSTAIN INTERNAL ORGANS",
		"!! PULSE FAILURE !",
		"!! PULSE FAILURE !",
		"!! PULSE FAILURE !",
		"!-!- SHUTDOWN IMMINENT -!-",
		"!ERROR: NO VOCAL INTERFACE DETECTED. UNABLE TO COMPLETE TASK.",
		"!! PULSE FAILURE !",
		"!! PULSE FAILURE !",
		"!INSUFFICIENT BLOOD.",
		"!INSUFFICIENT BLOOD.",
		"WARNING: UNABLE TO SUSTAIN BASIC FUNCTIONS",
		"!-!- SHUTDOWN IMMINENT -!-",
	};

	private static final long FIRST_LINE_MS = 20;
	private static final long LINE_STEP_MS = 67;
	private static final long TINT_MS = 760;          // red ramps in over this
	private static final float TINT_MAX = 0.55F;
	private static final long SHUTDOWN_MS = 2000;     // diagnostic audio ends here
	private static final long OFF_FULL_MS = 35;       // camera-off: full-screen red
	private static final long OFF_BAND_MS = 35;       // then a band, then nothing
	private static final long LOOP_AT_MS = SHUTDOWN_MS + 600;
	private static final long LAUGH_PERIOD_MS = 1000;
	private static final long GLITCH_SLOT_MS = 50;

	private final long start = Util.getMillis();
	private final Component deathCause;
	private boolean shutdownPlayed, loopStarted, stopped;
	private @Nullable SoundInstance diag, shutdown, loop;

	public UltraDeath(@Nullable Component causeOfDeath, LocalPlayer player) {
		this.deathCause = stripName(causeOfDeath, player);
		this.diag = play(SND_DIAG, false);
	}

	private static Identifier id(String s) {
		return Identifier.fromNamespaceAndPath("ultraparry", s);
	}

	/** "Steve was slain by Zombie" -> "WAS SLAIN BY ZOMBIE". */
	private static Component stripName(@Nullable Component cause, LocalPlayer player) {
		if (cause == null) return Component.empty();
		String text = cause.getString();
		String name = player.getName().getString();
		int i = text.indexOf(name);
		if (i >= 0) text = (text.substring(0, i) + text.substring(i + name.length())).trim();
		text = text.replaceAll("\\s{2,}", " ");
		return Component.literal(text.toUpperCase());
	}

	private @Nullable SoundInstance play(Identifier sound, boolean looping) {
		if (this.stopped) return null;
		// MASTER, not UI: the parry stop freezes these like every game sound
		SoundInstance s = new SimpleSoundInstance(sound, SoundSource.MASTER, 1.0F, 1.0F,
			SoundInstance.createUnseededRandom(), looping, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
		Minecraft.getInstance().getSoundManager().play(s);
		return s;
	}

	public void stopSounds() {
		this.stopped = true;
		var sm = Minecraft.getInstance().getSoundManager();
		if (this.diag != null) sm.stop(this.diag);
		if (this.shutdown != null) sm.stop(this.shutdown);
		if (this.loop != null) sm.stop(this.loop);
	}

	private long t() {
		return Util.getMillis() - this.start;
	}

	private static MutableComponent vcr(String s) {
		return Component.literal(s).withStyle(st -> st.withFont(VCR));
	}

	private static MutableComponent vcr(Component c) {
		return c.copy().withStyle(st -> st.withFont(VCR));
	}

	// ------------------------------------------------------------- background

	public void extractBackground(GuiGraphicsExtractor g, int w, int h) {
		long t = t();
		if (t < SHUTDOWN_MS) {
			float tint = TINT_MAX * Math.min(1.0F, t / (float) TINT_MS);
			g.fill(0, 0, w, h, ((int) (tint * 255) << 24) | TINT_RGB);
			return;
		}
		// picture is off: everything black
		g.fill(0, 0, w, h, 0xFF000000);
	}

	// ------------------------------------------------------------- foreground

	public void extractRenderState(GuiGraphicsExtractor g, Font font, int w, int h) {
		long t = t();
		if (t < SHUTDOWN_MS) {
			drawDiagnostic(g, font, w, h, t);
			return;
		}

		if (!this.shutdownPlayed) {
			this.shutdownPlayed = true;
			this.shutdown = play(SND_SHUTDOWN, false);
		}
		if (!this.loopStarted && t >= LOOP_AT_MS) {
			this.loopStarted = true;
			this.loop = play(SND_LOOP, true);
		}

		drawFinal(g, font, w, h, t);
		drawCameraOff(g, w, h, t - SHUTDOWN_MS);
	}

	private void drawDiagnostic(GuiGraphicsExtractor g, Font font, int w, int h, long t) {
		float lineH = h * 0.024F;
		float scale = lineH / 9.0F;
		float x = w * 0.01F;
		float y0 = h * 0.08F;
		int shown = (int) Math.min(LINES.length, t < FIRST_LINE_MS ? 0 : (t - FIRST_LINE_MS) / LINE_STEP_MS + 1);
		for (int i = 0; i < shown; i++) {
			String line = LINES[i];
			boolean red = line.startsWith("!");
			if (red) line = line.substring(1);
			text(g, font, vcr(line), x, y0 + i * lineH, scale, red ? RED : ORANGE);
		}
		// glitch blocks: translucent red rectangles, new ones every slot
		java.util.Random r = new java.util.Random(this.start * 31 + t / GLITCH_SLOT_MS);
		int n = r.nextInt(3);
		for (int i = 0; i < n; i++) {
			int bw = (int) (w * (0.05F + r.nextFloat() * 0.35F));
			int bh = (int) (h * (0.01F + r.nextFloat() * 0.06F));
			int bx = r.nextInt(Math.max(1, w - bw)), by = r.nextInt(Math.max(1, (int) (h * 0.7F)));
			g.fill(bx, by, bx + bw, by + bh, 0x66C00000);
		}
	}

	/**
	 * Final screen layout, measured on 1920x1080 gameplay: text is as wide as
	 * "Press [R] TO RESTART" spanning 91% of the width; rows at fixed heights.
	 */
	private static float textScale(Font font, int w, int h) {
		float byWidth = w * 0.91F / font.width(restartText());
		float byHeight = h * 0.108F / 6.0F;
		return Math.min(byWidth, byHeight);
	}

	private void drawFinal(GuiGraphicsExtractor g, Font font, int w, int h, long t) {
		float s = textScale(font, w, h);
		centered(g, font, vcr("[YOU ARE DEAD]"), w / 2.0F, h * 0.038F, s, WHITE);

		if (!this.deathCause.getString().isEmpty()) {
			float ms = s * 0.45F;
			int cw = font.width(vcr(this.deathCause));
			if (cw * ms > w * 0.95F) ms = w * 0.95F / cw;
			centered(g, font, vcr(this.deathCause), w / 2.0F, h * 0.165F, ms, WHITE);
		}

		Identifier skull = SKULL_IDLE;
		if (t >= LOOP_AT_MS) {
			long phase = (t - LOOP_AT_MS) % LAUGH_PERIOD_MS;
			skull = phase < LAUGH_PERIOD_MS / 2 ? SKULL_LAUGH : SKULL_REST;
		}
		int size = Math.round(h * 0.50F);
		int sx = Math.round(w / 2.0F - size / 2.0F), sy = Math.round(h * 0.25F);
		g.blit(RenderPipelines.GUI_TEXTURED, skull, sx, sy, 0.0F, 0.0F, size, size, 280, 280, 280, 280);

		centered(g, font, restartText(), w / 2.0F, h * 0.855F, s, WHITE);
	}

	private static Component restartText() {
		return vcr("Press [R] TO RESTART");
	}

	/** Camera-off, as in the game: full-screen red, then a band through the middle, then gone. */
	private void drawCameraOff(GuiGraphicsExtractor g, int w, int h, long s) {
		if (s < OFF_FULL_MS) {
			g.fill(0, 0, w, h, 0xFFE00000);
		} else if (s < OFF_FULL_MS + OFF_BAND_MS) {
			int half = h / 10, cy = h / 2;
			g.fill(0, cy - half, w, cy + half, 0xFFE00000);
		}
	}

	private static void text(GuiGraphicsExtractor g, Font font, Component c, float x, float y, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.text(font, c, 0, 0, color, false);
		g.pose().popMatrix();
	}

	private static void centered(GuiGraphicsExtractor g, Font font, Component c, float cx, float y, float scale, int color) {
		text(g, font, c, cx - font.width(c) * scale / 2.0F, y, scale, color);
	}
}
