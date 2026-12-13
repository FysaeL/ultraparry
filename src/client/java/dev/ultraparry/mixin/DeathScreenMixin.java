package dev.ultraparry.mixin;

import dev.ultraparry.ParryConfig;
import dev.ultraparry.ParryOverlay;
import dev.ultraparry.UltraDeath;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ULTRAKILL death screen (see {@link UltraDeath}). Press R: the feedbacker parries
 * the "[R]" and the player respawns (see {@link ParryOverlay}).
 * Hardcore, or the death screen turned off in settings: the vanilla screen,
 * whose Respawn button still parries.
 */
@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin extends Screen {
	@Shadow @Final private boolean hardcore;
	@Shadow @Final private List<Button> exitButtons;
	@Shadow @Final private @Nullable Component causeOfDeath;
	@Shadow @Final private LocalPlayer player;
	@Shadow private int delayTicker;

	@Unique private UltraDeath ultraparry$death;

	protected DeathScreenMixin(Component title) { super(title); }

	@Inject(method = "<init>", at = @At("TAIL"))
	private void ultraparry$create(Component causeOfDeath, boolean hardcore, LocalPlayer player, CallbackInfo ci) {
		ParryConfig cfg = ParryConfig.get();
		if (cfg.enabled && cfg.deathScreen && !hardcore) {
			this.ultraparry$death = new UltraDeath(causeOfDeath, player);
		}
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void ultraparry$init(CallbackInfo ci) {
		if (!ParryConfig.get().enabled || this.hardcore || this.exitButtons.isEmpty()) return;
		if (this.ultraparry$death != null) {
			// ULTRAKILL has no buttons: only R
			for (Button b : this.exitButtons) b.visible = false;
			return;
		}
		// vanilla look: the Respawn button parries
		Button old = this.exitButtons.get(0);
		this.removeWidget(old);
		Button parry = Button.builder(old.getMessage(), b -> {
				if (ParryOverlay.running()) return;
				b.active = false;
				ParryOverlay.begin(b.getX() + b.getWidth() / 2, b.getY() + b.getHeight() / 2);
			})
			.bounds(old.getX(), old.getY(), old.getWidth(), old.getHeight())
			.build();
		parry.active = old.active;
		this.exitButtons.set(0, this.addRenderableWidget(parry));
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void ultraparry$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (this.ultraparry$death == null) return;
		this.ultraparry$death.extractBackground(graphics, this.width, this.height);
		ci.cancel();
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void ultraparry$render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (this.ultraparry$death == null) return;
		this.ultraparry$death.extractRenderState(graphics, this.font, this.width, this.height);
		ci.cancel();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.ultraparry$death != null && event.key() == InputConstants.KEY_R
				&& this.delayTicker >= 20 && !ParryOverlay.running()) {
			this.ultraparry$death.stopSounds();
			// same spot as the vanilla Respawn button, so the arm sits where it always did
			ParryOverlay.begin(this.width / 2, this.height / 4 + 72 + 10);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		if (this.ultraparry$death != null) this.ultraparry$death.stopSounds();
		super.removed();
	}
}
