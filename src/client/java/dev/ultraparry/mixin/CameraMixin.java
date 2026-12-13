package dev.ultraparry.mixin;

import dev.ultraparry.ParryConfig;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On death the first-person camera tips over to the ground along one plain arc,
 * like in ULTRAKILL: the eye swings around the feet in a random direction
 * (face down, backwards, left or right) by a random angle, turning with it.
 * No gravity, no bounce: one smooth swing.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow @Final private static Vector3fc FORWARDS;
	@Shadow @Final private static Vector3fc UP;
	@Shadow @Final private static Vector3fc LEFT;
	@Shadow @Final private Vector3f forwards;
	@Shadow @Final private Vector3f up;
	@Shadow @Final private Vector3f left;
	@Shadow @Final private Quaternionf rotation;
	@Shadow private int matrixPropertiesDirty;
	@Shadow private boolean detached;
	@Shadow private float xRot;
	@Shadow private float yRot;
	@Shadow private Vec3 position;

	@Shadow protected abstract void setRotation(float yRot, float xRot);
	@Shadow protected abstract void setPosition(Vec3 position);

	@Unique private static boolean ultraparry$falling;
	@Unique private static int ultraparry$dir;      // 0 face down, 1 backwards, 2 left, 3 right
	@Unique private static float ultraparry$angle;  // how far it tips, degrees
	@Unique private static float ultraparry$yawDrift;

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void ultraparry$fall(float partialTicks, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		ParryConfig cfg = ParryConfig.get();
		if (!cfg.cameraFall || this.detached
				|| !(mc.getCameraEntity() instanceof LocalPlayer player) || !player.isDeadOrDying()) {
			ultraparry$falling = false;
			return;
		}
		if (!ultraparry$falling) { // pick how we fall, once per death
			ultraparry$falling = true;
			ThreadLocalRandom r = ThreadLocalRandom.current();
			ultraparry$dir = r.nextInt(4);
			ultraparry$angle = 55.0F + r.nextFloat() * 30.0F;      // 55..85
			ultraparry$yawDrift = (r.nextFloat() * 2 - 1) * 15.0F;  // ±15
		}

		float ticks = Math.max(1.0F, cfg.fallDurationMs / 50.0F);
		float t = Mth.clamp((player.deathTime + partialTicks) / ticks, 0.0F, 1.0F);
		float e = 0.5F - 0.5F * Mth.cos(t * Mth.PI); // smooth in and out, no physics

		float theta = ultraparry$angle * e;           // how far along the arc, degrees
		float rad = theta * Mth.DEG_TO_RAD;
		float yaw = this.yRot + ultraparry$yawDrift * e;
		float pitch = this.xRot;
		float roll = 0.0F;
		switch (ultraparry$dir) {
			case 0 -> pitch = Math.min(90.0F, pitch + theta);  // face down
			case 1 -> pitch = Math.max(-90.0F, pitch - theta); // backwards
			case 2 -> roll = -theta;                           // left
			default -> roll = theta;                           // right
		}

		// the eye swings around the feet: height cos, sideways sin (arc squashed a bit
		// sideways so the camera does not poke through nearby walls)
		float eye = player.getEyeHeight();
		double down = eye * (1.0 - Mth.cos(rad));
		double side = eye * 0.55 * Mth.sin(rad);
		float yawRad = yaw * Mth.DEG_TO_RAD;
		double fx = -Mth.sin(yawRad), fz = Mth.cos(yawRad); // facing direction
		double rx = -fz, rz = fx;                            // to the right
		double ox, oz;
		switch (ultraparry$dir) {
			case 0 -> { ox = fx * side; oz = fz * side; }
			case 1 -> { ox = -fx * side; oz = -fz * side; }
			case 2 -> { ox = -rx * side; oz = -rz * side; }
			default -> { ox = rx * side; oz = rz * side; }
		}

		this.setRotation(yaw, pitch);
		if (roll != 0.0F) {
			this.rotation.rotateZ(roll * Mth.DEG_TO_RAD);
			FORWARDS.rotate(this.rotation, this.forwards);
			UP.rotate(this.rotation, this.up);
			LEFT.rotate(this.rotation, this.left);
			this.matrixPropertiesDirty |= 3;
		}
		this.setPosition(this.position.add(ox, -Math.min(down, eye - 0.2), oz));
	}
}
