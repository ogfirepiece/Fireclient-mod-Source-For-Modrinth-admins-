package com.fireclient.mod.client.ui;

import com.fireclient.mod.FireClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class FireUi {
	public static int ACCENT = 0xFFFF6A1A;
	public static int ACCENT_SOFT = 0xFFFFA14A;
	public static int PANEL = 0x80000000;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int MUTED = 0xFFAAAAAA;

	private static final Identifier FLAME_COLOR = FireClientMod.id("textures/gui/flame_color.png");

	private static final Identifier FLAME_MONO = FireClientMod.id("textures/gui/flame_mono.png");
	private static final int FLAME_TEX_W = 128;
	private static final int FLAME_TEX_H = 122;

	private static final int FLAME_UNITS = 9;

	private FireUi() {
	}

	private static final java.util.Map<Long, double[]> HOVER = new java.util.HashMap<>();

	public static float hoverAnim(int x, int y, int w, int h, boolean over) {
		if (HOVER.size() > 600) {
			HOVER.clear();
		}
		long k = ((long) x * 73856093L) ^ ((long) y * 19349663L) ^ ((long) w * 83492791L) ^ ((long) h * 2654435761L);
		double[] a = HOVER.computeIfAbsent(k, key -> new double[] {0.0, System.nanoTime()});
		long now = System.nanoTime();
		double dt = Math.min(0.1, (now - a[1]) / 1.0E9);
		a[1] = now;
		a[0] += ((over ? 1.0 : 0.0) - a[0]) * (1.0 - Math.exp(-dt * 14.0));
		return (float) a[0];
	}

	public static int lerp(int a, int b, float t) {
		int out = 0;
		for (int shift = 24; shift >= 0; shift -= 8) {
			int ca = (a >> shift) & 0xFF;
			int cb = (b >> shift) & 0xFF;
			out |= (Math.round(ca + (cb - ca) * t) & 0xFF) << shift;
		}
		return out;
	}

	public static void gradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
		int step = 2;
		for (int i = 0; i < h; i += step) {
			float t = h <= 1 ? 0.0F : (float) i / (float) (h - 1);
			g.fill(x, y + i, x + w, Math.min(y + i + step, y + h), lerp(top, bottom, t));
		}
	}

	private static int cornerInset(int r, int i) {
		if (i >= r) {
			return 0;
		}
		double dy = r - i - 0.5;
		return (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy)));
	}

	private static int radius(int w, int h, int r) {
		return Math.max(0, Math.min(r, Math.min(w, h) / 2));
	}

	public static void roundRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		r = radius(w, h, r);
		if (r == 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		for (int i = 0; i < r; i++) {
			int in = cornerInset(r, i);
			g.fill(x + in, y + i, x + w - in, y + i + 1, color);
			g.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
		}
		g.fill(x, y + r, x + w, y + h - r, color);
	}

	public static void roundGradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int top, int bottom) {
		r = radius(w, h, r);
		for (int i = 0; i < h; i++) {
			int in = i < r ? cornerInset(r, i) : (h - 1 - i) < r ? cornerInset(r, h - 1 - i) : 0;
			float t = h <= 1 ? 0.0F : (float) i / (float) (h - 1);
			g.fill(x + in, y + i, x + w - in, y + i + 1, lerp(top, bottom, t));
		}
	}

	public static void roundOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		r = radius(w, h, r);
		if (r == 0) {
			g.outline(x, y, w, h, color);
			return;
		}
		for (int i = 0; i < r; i++) {
			int in = cornerInset(r, i);
			int prev = i == 0 ? in : cornerInset(r, i - 1);
			int run = i == 0 ? w - 2 * in : Math.max(1, prev - in);
			if (i == 0) {
				g.fill(x + in, y, x + in + run, y + 1, color);
				g.fill(x + in, y + h - 1, x + in + run, y + h, color);
			} else {
				g.fill(x + in, y + i, x + in + run, y + i + 1, color);
				g.fill(x + w - in - run, y + i, x + w - in, y + i + 1, color);
				g.fill(x + in, y + h - 1 - i, x + in + run, y + h - i, color);
				g.fill(x + w - in - run, y + h - 1 - i, x + w - in, y + h - i, color);
			}
		}
		g.fill(x, y + r, x + 1, y + h - r, color);
		g.fill(x + w - 1, y + r, x + w, y + h - r, color);
	}

	public static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int rgb, float strength) {
		for (int i = 3; i >= 1; i--) {
			int a = Math.round(40.0F * strength / i);
			if (a < 2) {
				continue;
			}
			roundOutline(g, x - i, y - i, w + 2 * i, h + 2 * i, r + i, (a << 24) | (rgb & 0xFFFFFF));
		}
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	public static void embers(GuiGraphicsExtractor g, int w, int h, int count, int maxAlpha) {
		float time = System.currentTimeMillis() / 1000.0F;
		for (int i = 0; i < count; i++) {
			float speed = 10.0F + (i * 37 % 23);
			float life = frac((time * speed) / h + frac(i * 0.37F));
			float x = frac(i * 0.61803F) * w + (float) Math.sin(time * 0.8F + i) * 6.0F;
			float y = h - life * h;
			float flicker = 0.5F + 0.5F * (float) Math.sin(time * 3.0F + i);
			int alpha = Math.round(maxAlpha * (1.0F - life) * flicker);
			if (alpha < 4) {
				continue;
			}
			int size = i % 3 == 0 ? 2 : 1;
			int rgb = i % 2 == 0 ? 0xFF6A1A : 0xFFB347;
			g.fill((int) x, (int) y, (int) x + size, (int) y + size, (alpha << 24) | rgb);
		}
	}

	public static void flame(GuiGraphicsExtractor g, int x, int y, int px) {
		flameTex(g, FLAME_COLOR, x, y, px * FLAME_UNITS);
	}

	private static void flameTex(GuiGraphicsExtractor g, Identifier tex, int x, int y, int size) {
		int h = Math.round(size * (float) FLAME_TEX_H / FLAME_TEX_W);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y + (size - h) / 2, 0.0F, 0.0F, size, h,
				FLAME_TEX_W, FLAME_TEX_H, FLAME_TEX_W, FLAME_TEX_H);
	}

	public static int flameWidth(int px) {
		return FLAME_UNITS * px;
	}

	public static int flameHeight(int px) {
		return FLAME_UNITS * px;
	}

	public static void bigText(GuiGraphicsExtractor g, Font font, String text, int cx, int y, float scale, int color, boolean shadow) {
		g.pose().pushMatrix();
		g.pose().translate((float) cx, (float) y);
		g.pose().scale(scale, scale);
		g.text(font, text, -font.width(text) / 2, 0, color, shadow);
		g.pose().popMatrix();
	}

	public static void textScaled(GuiGraphicsExtractor g, Font font, String text, int x, int y, float scale, int color, boolean shadow) {
		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) y);
		g.pose().scale(scale, scale);
		g.text(font, text, 0, 0, color, shadow);
		g.pose().popMatrix();
	}

	public static void logoText(GuiGraphicsExtractor g, Font font, int cx, int y, float scale) {
		String a = "FIRE";
		String b = "CLIENT";
		float total = (font.width(a) + font.width(b)) * scale;
		g.pose().pushMatrix();
		g.pose().translate(cx - total / 2.0F, (float) y);
		g.pose().scale(scale, scale);
		g.text(font, a, 0, 0, ACCENT, true);
		g.text(font, b, font.width(a), 0, TEXT, true);
		g.pose().popMatrix();
	}

	public static void watermark(GuiGraphicsExtractor g, Font font, int screenWidth, int screenHeight, int lift) {
		final float textScale = 1.5F;
		final int icon = 20;
		FormattedCharSequence label = Component.literal("Fireclient").withStyle(ChatFormatting.BOLD).getVisualOrderText();
		int textW = Math.round(font.width(label) * textScale);
		int w = icon + 6 + textW;
		int h = 28;
		int x = screenWidth - w - 8;
		int y = screenHeight - h - 6 - lift;
		flameTex(g, FLAME_MONO, x, y + (h - icon) / 2, icon);
		int tx = x + icon + 6;
		int ty = y + Math.round((h - 8 * textScale) / 2.0F);
		for (int[] o : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
			textScaled(g, font, label, tx + o[0], ty + o[1], textScale, 0xFFFFFFFF);
		}
		textScaled(g, font, label, tx, ty, textScale, 0xFF000000);
	}

	public static void textScaled(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) y);
		g.pose().scale(scale, scale);
		g.text(font, text, 0, 0, color, false);
		g.pose().popMatrix();
	}

	public static void menuFlair(GuiGraphicsExtractor g, int w, int h) {
		Theme.menuOverlay(g, w, h);
	}

	public static void addWidget(Screen screen, Object widget) {
		try {
			net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add((net.minecraft.client.gui.components.AbstractWidget) widget);
		} catch (RuntimeException e) {
			FireClientMod.LOGGER.warn("Could not add widget to {}", screen.getClass().getName(), e);
		}
	}

	private static boolean itemsFailed;

	public static void item(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
		Minecraft mc = mc();
		if (!itemsFailed && mc.level != null && mc.player != null) {
			try {
				g.item(stack, x, y);
				return;
			} catch (RuntimeException e) {
				itemsFailed = true;
				FireClientMod.LOGGER.warn("Item icons disabled, drawing failed", e);
			}
		}
		g.fill(x, y, x + 16, y + 16, 0xFF1A1E26);
		g.outline(x, y, 16, 16, 0xFF3C4350);
		String letter = "?";
		try {
			String n = stack.getHoverName().getString();
			if (!n.isEmpty()) {
				letter = n.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
			}
		} catch (RuntimeException ignored) {
		}
		g.text(font, letter, x + (16 - font.width(letter)) / 2, y + 4, ACCENT_SOFT, false);
	}

	public static void item(GuiGraphicsExtractor g, Font font, ItemLike item, int x, int y) {
		Minecraft mc = mc();
		if (!itemsFailed && mc.level != null && mc.player != null) {
			try {
				item(g, font, new ItemStack(item), x, y);
				return;
			} catch (RuntimeException ignored) {
			}
		}
		g.fill(x, y, x + 16, y + 16, 0xFF1A1E26);
		g.outline(x, y, 16, 16, 0xFF3C4350);
		String letter = "?";
		try {
			String n = BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
			if (!n.isEmpty()) {
				letter = n.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
			}
		} catch (RuntimeException ignored) {
		}
		g.text(font, letter, x + (16 - font.width(letter)) / 2, y + 4, ACCENT_SOFT, false);
	}

	public static long now() {
		return System.currentTimeMillis();
	}

	public static Minecraft mc() {
		return Minecraft.getInstance();
	}
}
