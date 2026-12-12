package com.fireclient.mod.client.ui;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.screen.FireScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Theme {
	public static final int DEFAULT = 0;
	public static final int GLASS = 1;
	public static final int SAKURA = 2;
	public static final String[] NAMES = {"Default", "Glass", "Pink"};

	private Theme() {
	}

	public static int id() {
		return Math.max(0, Math.min(NAMES.length - 1, ModConfig.get().theme));
	}

	public static String name() {
		return NAMES[id()];
	}

	public static boolean glass() {
		return id() == GLASS;
	}

	public static boolean sakura() {
		return id() == SAKURA;
	}

	public static void cycle() {
		ModConfig.get().theme = (id() + 1) % NAMES.length;
		apply();
		ModConfig.save();
	}

	public static void apply() {
		switch (id()) {
			case GLASS -> {
				FireUi.ACCENT = 0xFF7FD6FF;
				FireUi.ACCENT_SOFT = 0xFFCFEFFF;
				FireUi.PANEL = 0x55101820;
				FireScreen.BG = 0x40101820;
				FireScreen.CARD = 0x30FFFFFF;
				FireScreen.CARD_HOVER = 0x4CFFFFFF;
				FireScreen.LINE = 0x70FFFFFF;
				FireScreen.GREEN = 0x9040C8D8;
				FireScreen.GREEN_TEXT = 0xFFE8FDFF;
			}
			case SAKURA -> {
				FireUi.ACCENT = 0xFFFF7EB6;
				FireUi.ACCENT_SOFT = 0xFFFFB7D5;
				FireUi.PANEL = 0x90C0558F;
				FireScreen.BG = 0xD0C0558F;
				FireScreen.CARD = 0xE8D4649F;
				FireScreen.CARD_HOVER = 0xF0E27AB1;
				FireScreen.LINE = 0xFFFFB3D3;
				FireScreen.GREEN = 0xFFB8467E;
				FireScreen.GREEN_TEXT = 0xFFFFD0E6;
			}
			default -> {
				FireUi.ACCENT = 0xFFFF6A1A;
				FireUi.ACCENT_SOFT = 0xFFFFA14A;
				FireUi.PANEL = 0x80000000;
				FireScreen.BG = 0xF00C0E13;
				FireScreen.CARD = 0xFF12151B;
				FireScreen.CARD_HOVER = 0xFF1A1E26;
				FireScreen.LINE = 0xFF262A33;
				FireScreen.GREEN = 0xFF4C7A1E;
				FireScreen.GREEN_TEXT = 0xFFA5E84A;
			}
		}
	}

	public static void background(GuiGraphicsExtractor g, int w, int h, boolean title) {
		switch (id()) {
			case GLASS -> {
				if (title) {
					FireUi.gradient(g, 0, 0, w, h, 0xFF0B1B33, 0xFF1D5C6B);
					aurora(g, w, h);
				} else {
					g.fill(0, 0, w, h, 0x28000000);
				}
			}
			case SAKURA -> {
				FireUi.gradient(g, 0, 0, w, h, 0xFFFFD3E6, 0xFFFF8FBF);
			}
			default -> {
				if (title) {
					FireUi.gradient(g, 0, 0, w, h, 0xFF06070A, 0xFF1D0C05);
					FireUi.gradient(g, 0, h / 2, w, h - h / 2, 0x00FF5A00, 0x38FF5A00);
				} else {
					FireUi.gradient(g, 0, 0, w, h, 0xFF07080B, 0xFF1B0B05);
				}
			}
		}
	}

	public static void menuOverlay(GuiGraphicsExtractor g, int w, int h) {
		switch (id()) {
			case GLASS -> {
			}
			case SAKURA -> {
				FireUi.gradient(g, 0, h / 2, w, h - h / 2, 0x00FF7EB6, 0x40FF7EB6);
			}
			default -> {
				FireUi.gradient(g, 0, h / 2, w, h - h / 2, 0x00FF5A00, 0x30FF5A00);
				FireUi.embers(g, w, h, 28, 150);
			}
		}
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	private static void aurora(GuiGraphicsExtractor g, int w, int h) {
		float t = System.currentTimeMillis() / 4000.0F;
		for (int i = 0; i < 3; i++) {
			int cx = (int) (w * (0.2F + 0.3F * i) + Math.sin(t + i * 2.0F) * w * 0.08F);
			int cy = (int) (h * (0.35F + 0.15F * Math.sin(t * 0.7F + i)));
			int r = Math.max(30, h / 3);
			int[] col = {0x2840C8D8, 0x287F6BFF, 0x2840E0A0};
			for (int k = 4; k >= 1; k--) {
				int rr = r * k / 4;
				g.fill(cx - rr, cy - rr / 2, cx + rr, cy + rr / 2, (col[i] & 0x00FFFFFF) | (((col[i] >>> 24) / 2) << 24));
			}
		}
	}

	public static void petals(GuiGraphicsExtractor g, int w, int h, int count) {
		float time = System.currentTimeMillis() / 1000.0F;
		int[] cols = {0xFFFFC2DC, 0xFFFFA6CB, 0xFFFFD9EA, 0xFFF58DB8};
		for (int i = 0; i < count; i++) {
			float speed = 14.0F + (i * 29 % 17);
			float life = frac(time * speed / h + frac(i * 0.37F));
			float x = frac(i * 0.61803F) * w + (float) Math.sin(time * 0.9F + i * 1.7F) * 14.0F + life * 30.0F;
			x = ((x % w) + w) % w;
			float y = life * (h + 8) - 4;
			int size = i % 4 == 0 ? 3 : 2;
			int px = (int) x;
			int py = (int) y;
			boolean flip = ((int) (time * 2.0F + i)) % 2 == 0;
			int c = cols[i % cols.length];
			g.fill(px, py, px + size + (flip ? 1 : 0), py + size - (flip ? 0 : 0), c);
			g.fill(px + 1, py + size, px + size + 1, py + size + 1, (c & 0x00FFFFFF) | 0xA0000000);
		}
	}

	private static int hash(int a, int b) {
		int h = a * 374761393 + b * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return h ^ (h >>> 16);
	}

	private static ItemStack logStack;
	private static ItemStack leavesStack;
	private static ItemStack grassStack;

	private static void block(GuiGraphicsExtractor g, ItemStack stack, int x, int y, float f) {
		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) y);
		g.pose().scale(f, f);
		g.item(stack, 0, 0);
		g.pose().popMatrix();
	}

	public static void trees(GuiGraphicsExtractor g, int w, int h) {
		if (logStack == null) {
			logStack = new ItemStack(Items.CHERRY_LOG);
			leavesStack = new ItemStack(Items.CHERRY_LEAVES);
			grassStack = new ItemStack(Items.GRASS_BLOCK);
		}
		int b = Math.max(14, h / 15);
		float f = b / 16.0F;
		int step = Math.round(b * 0.88F);
		int groundY = h - b;

		g.fillGradient(0, h / 2, w, groundY + b / 2, 0x00FFB7D8, 0x40FFB7D8);
		for (int x = -b; x < w + b; x += step) {
			block(g, grassStack, x, groundY + step, f);
		}
		float[] xs = {0.08F, 0.30F, 0.52F, 0.74F, 0.93F};
		int[] trunks = {4, 3, 5, 4, 3};
		for (int t = 0; t < xs.length; t++) {
			int cx = (int) (xs[t] * w) - b / 2;
			int trunk = trunks[t];

			int[] rowW = {5, 7, 5, 3};
			for (int r = 0; r < rowW.length; r++) {
				int rw = rowW[r];
				int y0 = groundY - (trunk - 2 + r) * step;
				for (int c = 0; c < rw; c++) {
					int dx = c - rw / 2;
					if (dx == 0 && r < 2) {
						continue;
					}
					if ((hash(t * 17 + r, c) & 7) == 0 && Math.abs(dx) == rw / 2) {
						continue;
					}
					block(g, leavesStack, cx + dx * step, y0, f);
				}
			}
			for (int k = 0; k < trunk; k++) {
				block(g, logStack, cx, groundY - (k + 1) * step + step, f);
			}
		}
		for (int p = 0; p < 24; p++) {
			int px = (hash(p, 3) & 0xFFFF) * w / 65536;
			g.fill(px, h - 3 - (hash(p, 9) & 3), px + 2, h - 1 - (hash(p, 9) & 3), 0xFFFFC2DC);
		}
	}

	public static void buttonPetals(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		if (!sakura() || w < 24) {
			return;
		}
		g.fill(x + 3, y + 2, x + 6, y + 4, 0xFFFFC2DC);
		g.fill(x + 4, y + 4, x + 7, y + 5, 0xFFFF9CC4);
		g.fill(x + w - 8, y + h - 5, x + w - 5, y + h - 3, 0xFFFFD9EA);
		g.fill(x + w - 7, y + h - 3, x + w - 4, y + h - 2, 0xFFFF9CC4);
		if (w > 70) {
			g.fill(x + w - 14, y + 2, x + w - 11, y + 4, 0xFFFFC2DC);
		}
	}
}
