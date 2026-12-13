package dev.ultraparry;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

/**
 * The screen as a pane of glass that the fist hits.
 *
 *   crack()    on contact: cracks run from the fist across the whole screen,
 *              plus rings of short cracks around the impact (spider web);
 *              they stay for the whole parry stop
 *   shatter()  when time resumes: cracks are gone, the glass breaks into shards
 *              that fly straight out from the impact toward every edge,
 *              spinning, no gravity
 */
public final class GlassBreak {
	private record Segment(float x0, float y0, float x1, float y1, float width) {}

	private static final class Shard {
		float x, y, vx, vy, angle, spin, w, h;
		int tint;
	}

	private static final int CRACK = 0xEEFFFFFF;
	private static final int CRACK_SHADOW = 0x66000000;
	private static final long CRACK_GROW_MS = 60;   // cracks run out almost instantly
	private static final long SHARD_LIFE_MS = 750;

	private static final List<Segment> cracks = new ArrayList<>();
	private static final List<Shard> shards = new ArrayList<>();
	private static long crackedAt = -1, shatteredAt = -1;
	private static float cx, cy;

	private GlassBreak() {}

	public static void crack(int x, int y, int width, int height) {
		cracks.clear();
		shards.clear();
		shatteredAt = -1;
		crackedAt = Util.getMillis();
		cx = x;
		cy = y;
		Random r = new Random();
		float reach = (float) Math.hypot(width, height); // long enough to leave the screen

		// main cracks: jagged polylines from the fist outward
		int mains = 14 + r.nextInt(5);
		float[] dirs = new float[mains];
		for (int i = 0; i < mains; i++) {
			float a = (float) (i * Math.PI * 2 / mains + (r.nextFloat() - 0.5F) * 0.35F);
			dirs[i] = a;
			float px = cx, py = cy, len = 0;
			float w = 1.6F;
			while (len < reach) {
				float step = 14 + r.nextFloat() * 40;
				a += (r.nextFloat() - 0.5F) * 0.5F;
				float nx = px + Mth.cos(a) * step, ny = py + Mth.sin(a) * step;
				cracks.add(new Segment(px, py, nx, ny, w));
				// side branches now and then
				if (r.nextFloat() < 0.18F) branch(r, nx, ny, a + (r.nextBoolean() ? 0.7F : -0.7F), 3 + r.nextInt(4));
				px = nx;
				py = ny;
				len += step;
				w = Math.max(0.8F, w * 0.93F);
			}
		}
		// rings around the impact: short cracks joining neighbouring main cracks
		for (float radius : new float[] {18 + r.nextFloat() * 8, 42 + r.nextFloat() * 14, 80 + r.nextFloat() * 25}) {
			for (int i = 0; i < mains; i++) {
				if (r.nextFloat() < 0.25F) continue; // leave gaps, real glass is messy
				float a0 = dirs[i], a1 = dirs[(i + 1) % mains] + (i + 1 == mains ? (float) Math.PI * 2 : 0);
				float r0 = radius * (0.85F + r.nextFloat() * 0.3F), r1 = radius * (0.85F + r.nextFloat() * 0.3F);
				cracks.add(new Segment(cx + Mth.cos(a0) * r0, cy + Mth.sin(a0) * r0,
					cx + Mth.cos(a1) * r1, cy + Mth.sin(a1) * r1, 1.0F));
			}
		}
	}

	private static void branch(Random r, float x, float y, float a, int steps) {
		float w = 1.0F;
		for (int i = 0; i < steps; i++) {
			float step = 8 + r.nextFloat() * 22;
			a += (r.nextFloat() - 0.5F) * 0.6F;
			float nx = x + Mth.cos(a) * step, ny = y + Mth.sin(a) * step;
			cracks.add(new Segment(x, y, nx, ny, w));
			x = nx;
			y = ny;
			w = Math.max(0.7F, w * 0.9F);
		}
	}

	public static void shatter(int width, int height) {
		if (crackedAt < 0) return;
		shatteredAt = Util.getMillis();
		Random r = new Random();
		float reach = (float) Math.hypot(width, height);
		int n = 70;
		for (int i = 0; i < n; i++) {
			Shard s = new Shard();
			float a = r.nextFloat() * (float) Math.PI * 2;
			float d = (float) Math.sqrt(r.nextFloat()) * reach * 0.45F; // spread over the pane
			s.x = cx + Mth.cos(a) * d;
			s.y = cy + Mth.sin(a) * d;
			// straight away from the fist; the closer to it, the faster
			float speed = reach * (0.9F + r.nextFloat() * 1.1F) * (1.2F - d / reach);
			float spread = (r.nextFloat() - 0.5F) * 0.4F;
			s.vx = Mth.cos(a + spread) * speed;
			s.vy = Mth.sin(a + spread) * speed;
			s.angle = r.nextFloat() * 360;
			s.spin = (r.nextFloat() - 0.5F) * 900;
			s.w = 6 + r.nextFloat() * 26;
			s.h = 4 + r.nextFloat() * 18;
			s.tint = r.nextInt(3);
			shards.add(s);
		}
		cracks.clear();
	}

	public static void clear() {
		cracks.clear();
		shards.clear();
		crackedAt = shatteredAt = -1;
	}

	public static void render(GuiGraphicsExtractor g, float shakeX, float shakeY) {
		long now = Util.getMillis();
		Matrix3x2fStack pose = g.pose();

		if (!cracks.isEmpty() && shatteredAt < 0) {
			float grow = Math.min(1.0F, (now - crackedAt) / (float) CRACK_GROW_MS);
			int visible = Math.max(1, Math.round(cracks.size() * grow));
			pose.pushMatrix();
			pose.translate(shakeX, shakeY);
			for (int i = 0; i < visible; i++) line(g, cracks.get(i), 0.8F, CRACK_SHADOW);
			for (int i = 0; i < visible; i++) line(g, cracks.get(i), 0.0F, CRACK);
			pose.popMatrix();
		}

		if (shatteredAt >= 0) {
			float t = (now - shatteredAt) / 1000.0F;
			if (t * 1000 > SHARD_LIFE_MS) {
				clear();
				return;
			}
			float fade = 1.0F - Mth.clamp((t * 1000 - SHARD_LIFE_MS * 0.6F) / (SHARD_LIFE_MS * 0.4F), 0.0F, 1.0F);
			for (Shard s : shards) {
				float x = s.x + s.vx * t, y = s.y + s.vy * t;
				pose.pushMatrix();
				pose.translate(x, y);
				pose.rotate((s.angle + s.spin * t) * Mth.DEG_TO_RAD);
				int hw = Math.round(s.w / 2), hh = Math.round(s.h / 2);
				int glass = switch (s.tint) {
					case 0 -> 0xD0FFFF;
					case 1 -> 0xE8F4FF;
					default -> 0xBFD8E8;
				};
				g.fill(-hw, -hh, hw, hh, ((int) (0x70 * fade) << 24) | glass);
				int edge = ((int) (0xE0 * fade) << 24) | 0xFFFFFF;
				g.fill(-hw, -hh, hw, -hh + 1, edge);   // bright edges, like cut glass
				g.fill(-hw, hh - 1, hw, hh, edge);
				g.fill(-hw, -hh, -hw + 1, hh, edge);
				g.fill(hw - 1, -hh, hw, hh, edge);
				pose.popMatrix();
			}
		}
	}

	/** A thin rotated rectangle from (x0,y0) to (x1,y1). */
	private static void line(GuiGraphicsExtractor g, Segment s, float offset, int color) {
		float dx = s.x1() - s.x0(), dy = s.y1() - s.y0();
		float len = (float) Math.sqrt(dx * dx + dy * dy);
		if (len < 0.5F) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(s.x0() + offset, s.y0() + offset);
		pose.rotate((float) Math.atan2(dy, dx));
		pose.scale(len, s.width());
		g.fill(0, 0, 1, 1, color);
		pose.popMatrix();
	}
}
