package dev.ultraparry;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Settings, stored in config/ultraparry.json. Edited from Mod Menu (Cloth Config) or by hand. */
public final class ParryConfig {
	public enum ShakeMoment { PARRY, RESPAWN, BOTH }

	public boolean enabled = true;

	public boolean deathScreen = true;    // ULTRAKILL death screen (off = vanilla screen, button still parries)
	public boolean cameraFall = true;     // camera falls to the ground on death
	public int fallDurationMs = 700;   // measured: ~0.7 s in real gameplay

	public int hitstopMs = 1000;          // parry stop length
	public boolean freezeSounds = true;   // pause game sounds during the parry stop

	public int flashOpacity = 46;
	public boolean glassBreak = true;     // cracks on contact, shards on respawn         // %, 46 = measured from the original

	public boolean shakeEnabled = true;
	public ShakeMoment shakeMoment = ShakeMoment.PARRY;
	public int shakeStrength = 10;        // GUI pixels
	public int shakeDurationMs = 350;

	public int feedbackerVolume = 100;    // %
	public int parryVolume = 100;
	public int explosionVolume = 100;

	// ---------------------------------------------------------------

	private static final Logger LOG = LoggerFactory.getLogger("ultraparry");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ultraparry.json");
	private static ParryConfig instance;

	public static ParryConfig get() {
		if (instance == null) instance = load();
		return instance;
	}

	private static ParryConfig load() {
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE)) {
				ParryConfig c = GSON.fromJson(r, ParryConfig.class);
				if (c != null) return c.clamp();
			} catch (Exception e) {
				LOG.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		ParryConfig c = new ParryConfig();
		c.save();
		return c;
	}

	public void save() {
		clamp();
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) { GSON.toJson(this, w); }
		} catch (Exception e) {
			LOG.warn("Could not save {}", FILE, e);
		}
	}

	private ParryConfig clamp() {
		hitstopMs = clamp(hitstopMs, 0, 5000);
		fallDurationMs = clamp(fallDurationMs, 50, 3000);
		flashOpacity = clamp(flashOpacity, 0, 100);
		shakeStrength = clamp(shakeStrength, 0, 50);
		shakeDurationMs = clamp(shakeDurationMs, 0, 3000);
		feedbackerVolume = clamp(feedbackerVolume, 0, 100);
		parryVolume = clamp(parryVolume, 0, 100);
		explosionVolume = clamp(explosionVolume, 0, 100);
		if (shakeMoment == null) shakeMoment = ShakeMoment.PARRY;
		return this;
	}

	private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
