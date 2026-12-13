package dev.ultraparry.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ultraparry.GlassBreak;
import dev.ultraparry.ParryOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
	private static final String SCREEN_RENDER =
		"Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";

	/** Shake the current screen (the death screen) on parry. */
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = SCREEN_RENDER))
	private void ultraparry$shakeBegin(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded,
			CallbackInfo ci, @Local GuiGraphicsExtractor graphics) {
		float[] shake = ParryOverlay.shakeOffset();
		graphics.pose().pushMatrix();
		graphics.pose().translate(shake[0], shake[1]);
	}

	@Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = SCREEN_RENDER, shift = At.Shift.AFTER))
	private void ultraparry$shakeEnd(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded,
			CallbackInfo ci, @Local GuiGraphicsExtractor graphics) {
		graphics.pose().popMatrix();
	}

	private static final String HUD_RENDER =
		"Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V";

	/** Shake the HUD too, for the shake on respawn. */
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = HUD_RENDER))
	private void ultraparry$hudShakeBegin(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded,
			CallbackInfo ci, @Local GuiGraphicsExtractor graphics) {
		float[] shake = ParryOverlay.shakeOffset();
		graphics.pose().pushMatrix();
		graphics.pose().translate(shake[0], shake[1]);
	}

	@Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = HUD_RENDER, shift = At.Shift.AFTER))
	private void ultraparry$hudShakeEnd(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded,
			CallbackInfo ci, @Local GuiGraphicsExtractor graphics) {
		graphics.pose().popMatrix();
	}

	/** Draws the parry arm above HUD and screens (death screen included), below toasts. */
	@Inject(method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;toastManager()Lnet/minecraft/client/gui/components/toasts/ToastManager;", ordinal = 0))
	private void ultraparry$drawArm(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded,
			CallbackInfo ci, @Local GuiGraphicsExtractor graphics) {
		ParryOverlay.render(graphics, graphics.guiWidth(), graphics.guiHeight());
		float[] shake = ParryOverlay.shakeOffset();
		GlassBreak.render(graphics, shake[0], shake[1]);
	}
}
