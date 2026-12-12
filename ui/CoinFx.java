package com.fireclient.mod.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public final class CoinFx {
	private static final long FLIGHT_MS = 750L;
	private static final long STAGGER_MS = 90L;
	private static final long FLASH_MS = 260L;

	private static final class Coin {
		final float x0;
		final float y0;
		final long start;
		boolean landed;

		Coin(float x0, float y0, long start) {
			this.x0 = x0;
			this.y0 = y0;
			this.start = start;
		}
	}

	private static final List<Coin> COINS = new ArrayList<>();
	private static boolean active;
	private static int base;
	private static int gained;
	private static int arrived;
	private static long flashUntil;

	private static float targetX = -1.0F;
	private static float targetY = -1.0F;

	private CoinFx() {
	}

	public static void setTarget(float x, float y) {
		targetX = x;
		targetY = y;
	}

	public static void begin(int currentCoins) {
		synchronized (COINS) {
			active = true;
			base = currentCoins;
			gained = 0;
			arrived = 0;
			COINS.clear();
		}
	}

	public static void cancel() {
		synchronized (COINS) {
			active = false;
			COINS.clear();
		}
	}

	public static void launch(float fromX, float fromY, int count, int total) {
		synchronized (COINS) {
			active = true;
			gained = Math.max(0, total);
			arrived = 0;
			long now = System.currentTimeMillis();
			COINS.clear();
			for (int i = 0; i < count; i++) {
				COINS.add(new Coin(fromX, fromY, now + i * STAGGER_MS));
			}
			if (count <= 0 || targetX < 0.0F) {
				finish();
			}
		}
	}

	private static void finish() {
		active = false;
		COINS.clear();
	}

	public static int display(int real) {
		synchronized (COINS) {
			if (!active) {
				return real;
			}
			return Math.min(real, base + arrived);
		}
	}

	private static float ease(float t) {
		return t * t * (3.0F - 2.0F * t);
	}

	public static void render(GuiGraphicsExtractor g) {
		synchronized (COINS) {
			if (!active && COINS.isEmpty()) {
				return;
			}
			long now = System.currentTimeMillis();
			int total = COINS.size();
			boolean allLanded = !COINS.isEmpty();
			for (int i = 0; i < total; i++) {
				Coin c = COINS.get(i);
				if (c.landed) {
					continue;
				}
				allLanded = false;
				if (now < c.start) {
					continue;
				}
				float t = Math.min(1.0F, (now - c.start) / (float) FLIGHT_MS);
				if (t >= 1.0F) {
					c.landed = true;
					arrived = Math.min(gained, Math.round(gained * landedCount() / (float) total));
					flashUntil = now + FLASH_MS;
					continue;
				}
				draw(g, c, t);
			}
			if (allLanded || (!COINS.isEmpty() && landedCount() == total)) {
				arrived = gained;
				finish();
			}
		}
	}

	private static int landedCount() {
		int n = 0;
		for (Coin c : COINS) {
			if (c.landed) {
				n++;
			}
		}
		return n;
	}

	private static void draw(GuiGraphicsExtractor g, Coin c, float t) {
		float e = ease(t);

		float cx = (c.x0 + targetX) / 2.0F - 40.0F;
		float cy = Math.min(c.y0, targetY) - 30.0F;
		for (int k = 3; k >= 0; k--) {
			float te = Math.max(0.0F, e - k * 0.035F);
			float uu = 1.0F - te;
			float x = uu * uu * c.x0 + 2 * uu * te * cx + te * te * targetX;
			float y = uu * uu * c.y0 + 2 * uu * te * cy + te * te * targetY;
			int size = k == 0 ? 6 : 4 - Math.min(2, k - 1);
			int alpha = k == 0 ? 0xFF : 0x90 - k * 0x20;
			int color = (alpha << 24) | (k == 0 ? 0xFFD34D : 0xFF9A1A);
			int ix = Math.round(x) - size / 2;
			int iy = Math.round(y) - size / 2;
			g.fill(ix - (k == 0 ? 1 : 0), iy - (k == 0 ? 1 : 0), ix + size + (k == 0 ? 1 : 0), iy + size + (k == 0 ? 1 : 0), k == 0 ? 0xFFB8741A : color);
			if (k == 0) {
				g.fill(ix, iy, ix + size, iy + size, color);
				g.fill(ix + 1, iy + 1, ix + 3, iy + 3, 0xFFFFF2B0);
			}
		}
	}

	public static float flash() {
		long left = flashUntil - System.currentTimeMillis();
		return left <= 0 ? 0.0F : left / (float) FLASH_MS;
	}
}
