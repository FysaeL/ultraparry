package dev.ultraparry.compat;

import dev.ultraparry.ParryConfig;
import dev.ultraparry.ParryConfig.ShakeMoment;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ClothConfigScreen {
	private ClothConfigScreen() {}

	private static Component t(String key) { return Component.translatable("ultraparry.config." + key); }
	private static Component tip(String key) { return Component.translatable("ultraparry.config." + key + ".tooltip"); }

	static Screen create(Screen parent) {
		ParryConfig c = ParryConfig.get();
		ParryConfig d = new ParryConfig(); // defaults
		ConfigBuilder builder = ConfigBuilder.create()
			.setParentScreen(parent)
			.setTitle(t("title"))
			.setSavingRunnable(c::save);
		ConfigEntryBuilder e = builder.entryBuilder();

		ConfigCategory general = builder.getOrCreateCategory(t("general"));
		general.addEntry(e.startBooleanToggle(t("enabled"), c.enabled)
			.setDefaultValue(d.enabled).setTooltip(tip("enabled"))
			.setSaveConsumer(v -> c.enabled = v).build());
		general.addEntry(e.startBooleanToggle(t("deathScreen"), c.deathScreen)
			.setDefaultValue(d.deathScreen).setTooltip(tip("deathScreen"))
			.setSaveConsumer(v -> c.deathScreen = v).build());
		general.addEntry(e.startBooleanToggle(t("cameraFall"), c.cameraFall)
			.setDefaultValue(d.cameraFall).setTooltip(tip("cameraFall"))
			.setSaveConsumer(v -> c.cameraFall = v).build());
		general.addEntry(e.startIntSlider(t("fallDurationMs"), c.fallDurationMs, 100, 2000)
			.setDefaultValue(d.fallDurationMs)
			.setTextGetter(v -> Component.literal(v + " ms"))
			.setSaveConsumer(v -> c.fallDurationMs = v).build());
		general.addEntry(e.startIntSlider(t("hitstopMs"), c.hitstopMs, 0, 3000)
			.setDefaultValue(d.hitstopMs).setTooltip(tip("hitstopMs"))
			.setTextGetter(v -> Component.literal(v + " ms"))
			.setSaveConsumer(v -> c.hitstopMs = v).build());
		general.addEntry(e.startBooleanToggle(t("freezeSounds"), c.freezeSounds)
			.setDefaultValue(d.freezeSounds).setTooltip(tip("freezeSounds"))
			.setSaveConsumer(v -> c.freezeSounds = v).build());
		general.addEntry(e.startIntSlider(t("flashOpacity"), c.flashOpacity, 0, 100)
			.setDefaultValue(d.flashOpacity).setTooltip(tip("flashOpacity"))
			.setTextGetter(v -> Component.literal(v + "%"))
			.setSaveConsumer(v -> c.flashOpacity = v).build());

		general.addEntry(e.startBooleanToggle(t("glassBreak"), c.glassBreak)
			.setDefaultValue(d.glassBreak).setTooltip(tip("glassBreak"))
			.setSaveConsumer(v -> c.glassBreak = v).build());

		ConfigCategory shake = builder.getOrCreateCategory(t("shake"));
		shake.addEntry(e.startBooleanToggle(t("shakeEnabled"), c.shakeEnabled)
			.setDefaultValue(d.shakeEnabled)
			.setSaveConsumer(v -> c.shakeEnabled = v).build());
		shake.addEntry(e.startEnumSelector(t("shakeMoment"), ShakeMoment.class, c.shakeMoment)
			.setDefaultValue(d.shakeMoment).setTooltip(tip("shakeMoment"))
			.setEnumNameProvider(m -> t("shakeMoment." + m.name().toLowerCase()))
			.setSaveConsumer(v -> c.shakeMoment = v).build());
		shake.addEntry(e.startIntSlider(t("shakeStrength"), c.shakeStrength, 0, 50)
			.setDefaultValue(d.shakeStrength).setTooltip(tip("shakeStrength"))
			.setSaveConsumer(v -> c.shakeStrength = v).build());
		shake.addEntry(e.startIntSlider(t("shakeDurationMs"), c.shakeDurationMs, 0, 2000)
			.setDefaultValue(d.shakeDurationMs)
			.setTextGetter(v -> Component.literal(v + " ms"))
			.setSaveConsumer(v -> c.shakeDurationMs = v).build());

		ConfigCategory sounds = builder.getOrCreateCategory(t("sounds"));
		sounds.addEntry(e.startIntSlider(t("feedbackerVolume"), c.feedbackerVolume, 0, 100)
			.setDefaultValue(d.feedbackerVolume).setTextGetter(v -> Component.literal(v + "%"))
			.setSaveConsumer(v -> c.feedbackerVolume = v).build());
		sounds.addEntry(e.startIntSlider(t("parryVolume"), c.parryVolume, 0, 100)
			.setDefaultValue(d.parryVolume).setTextGetter(v -> Component.literal(v + "%"))
			.setSaveConsumer(v -> c.parryVolume = v).build());
		sounds.addEntry(e.startIntSlider(t("explosionVolume"), c.explosionVolume, 0, 100)
			.setDefaultValue(d.explosionVolume).setTextGetter(v -> Component.literal(v + "%"))
			.setSaveConsumer(v -> c.explosionVolume = v).build());

		return builder.build();
	}
}
