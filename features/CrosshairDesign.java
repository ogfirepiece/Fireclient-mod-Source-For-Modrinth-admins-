package com.fireclient.mod.client.features;

import com.fireclient.mod.client.config.ModConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class CrosshairDesign {
	public static final int N = 11;
	public static final int[] COLORS = {0xFFFF6A1A, 0xFFFFFFFF, 0xFFFF4040, 0xFF55FF55, 0xFF40E0FF, 0xFFFF70D0, 0xFFFFE04A};
	public static final String[] COLOR_NAMES = {"Fire", "White", "Red", "Green", "Cyan", "Pink", "Yellow"};

	private CrosshairDesign() {
	}

	public static boolean[] cells() {
		String s = ModConfig.get().crosshairGrid;
		boolean[] c = new boolean[N * N];
		if (s == null || s.length() != N * N) {
			preset(c, 1);
			return c;
		}
		for (int i = 0; i < c.length; i++) {
			c[i] = s.charAt(i) == '1';
		}
		return c;
	}

	public static void save(boolean[] c) {
		StringBuilder b = new StringBuilder();
		for (boolean v : c) {
			b.append(v ? '1' : '0');
		}
		ModConfig.get().crosshairGrid = b.toString();
	}

	public static void preset(boolean[] c, int kind) {
		java.util.Arrays.fill(c, false);
		int m = N / 2;
		switch (kind) {
			case 1 -> {
				for (int i = 1; i < N - 1; i++) {
					if (Math.abs(i - m) >= 2) {
						c[m * N + i] = true;
						c[i * N + m] = true;
					}
				}
			}
			case 2 -> {
				c[m * N + m] = true;
			}
			case 3 -> {
				for (int y = 0; y < N; y++) {
					for (int x = 0; x < N; x++) {
						double d = Math.hypot(x - m, y - m);
						c[y * N + x] = d >= 3.6 && d <= 4.6;
					}
				}
			}
			case 4 -> {
				for (int i = 0; i < N; i++) {
					if (Math.abs(i - m) >= 1) {
						c[m * N + i] = true;
						c[i * N + m] = true;
					}
				}
			}
			default -> {
			}
		}
	}

	public static int color() {
		int i = ModConfig.get().crosshairColor;
		return COLORS[Math.max(0, Math.min(COLORS.length - 1, i))];
	}

	public static void draw(GuiGraphicsExtractor g, boolean[] c, int cx, int cy, int scale, int color) {
		int x0 = cx - N * scale / 2;
		int y0 = cy - N * scale / 2;
		for (int y = 0; y < N; y++) {
			for (int x = 0; x < N; x++) {
				if (c[y * N + x]) {
					g.fill(x0 + x * scale - 1, y0 + y * scale - 1, x0 + (x + 1) * scale + 1, y0 + (y + 1) * scale + 1, 0xC0000000);
				}
			}
		}
		for (int y = 0; y < N; y++) {
			for (int x = 0; x < N; x++) {
				if (c[y * N + x]) {
					g.fill(x0 + x * scale, y0 + y * scale, x0 + (x + 1) * scale, y0 + (y + 1) * scale, color);
				}
			}
		}
	}

	private static boolean[] cache;
	private static String cacheKey;

	public static void drawHud(GuiGraphicsExtractor g, int cx, int cy) {
		ModConfig cfg = ModConfig.get();
		if (cache == null || cacheKey != cfg.crosshairGrid) {
			cache = cells();
			cacheKey = cfg.crosshairGrid;
		}
		draw(g, cache, cx, cy, Math.max(1, Math.min(4, cfg.crosshairScale)), color());
	}
}
