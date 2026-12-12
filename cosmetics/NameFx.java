package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.net.FireNet;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class NameFx {
	public record Look(String effect, int c1, int c2) {
		public boolean active() {
			return effect != null && !effect.isEmpty();
		}
	}

	public record Glyph(int rgb, boolean bold, boolean obf) {
	}

	public static final String[] EFFECTS = {"", "RAINBOW", "RAINBOW_WAVE", "GRADIENT", "PULSE", "NEON", "SPARKS", "GLITCH", "FIRE",
			"OCEAN", "SUNSET", "TOXIC", "ICE", "GOLD", "CANDY", "MATRIX", "STORM", "BLOOD", "GALAXY", "POLICE", "AURORA"};
	public static final int[] PALETTE = {0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x00F0FF, 0x5555FF, 0xFF55FF, 0xFFFFFF, 0xAAAAAA};

	private NameFx() {
	}

	public static Look own() {
		ModConfig c = ModConfig.get();
		return new Look(c.fxNameEffect, c.fxNameC1, c.fxNameC2);
	}

	public static String itemId(String effect) {
		return "namefx_" + effect.toLowerCase(Locale.ROOT);
	}

	public static boolean owns(String effect) {
		return effect == null || effect.isEmpty() || !FireNet.signedIn || FireNet.owned.contains(itemId(effect));
	}

	public static Look lookFor(UUID uuid, boolean self) {
		if (!Modules.flag("nametagfx", true)) {
			return null;
		}
		Look l;
		if (self) {
			l = own();
			if (!owns(l.effect())) {
				return null;
			}
		} else {
			FireNet.Fx fx = FireNet.fireFx.get(uuid.toString().replace("-", ""));
			l = fx == null ? null : fx.look();
		}
		return l != null && l.active() ? l : null;
	}

	private static int mix(int a, int b, float t) {
		t = Math.max(0.0F, Math.min(1.0F, t));
		int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bl;
	}

	private static int hsv(float h) {
		float h6 = (h - (float) Math.floor(h)) * 6.0F;
		int i = (int) h6;
		float f = h6 - i;
		float p = 0.25F;
		float q = 1.0F - 0.75F * f;
		float t = 1.0F - 0.75F * (1.0F - f);
		float r;
		float g;
		float b;
		switch (i % 6) {
			case 0 -> { r = 1; g = t; b = p; }
			case 1 -> { r = q; g = 1; b = p; }
			case 2 -> { r = p; g = 1; b = t; }
			case 3 -> { r = p; g = q; b = 1; }
			case 4 -> { r = t; g = p; b = 1; }
			default -> { r = 1; g = p; b = q; }
		}
		return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
	}

	public static double now() {
		return (System.currentTimeMillis() % 100_000L) / 1000.0;
	}

	public static Glyph glyph(Look look, int i, int n, double t) {
		float pos = n <= 1 ? 0.0F : i / (float) (n - 1);
		int rgb;
		boolean bold = false;
		boolean obf = false;
		switch (look.effect() == null ? "" : look.effect()) {
			case "RAINBOW" -> rgb = hsv((float) (t * 0.25));
			case "RAINBOW_WAVE" -> rgb = hsv((float) (t * 0.35 - i * 0.08));
			case "GRADIENT" -> rgb = mix(look.c1(), look.c2(), (float) (0.5 + 0.5 * Math.sin(t * 2.0 - pos * 3.0)));
			case "PULSE" -> rgb = mix(look.c1(), look.c2(), (float) (0.5 + 0.5 * Math.sin(t * 4.0)));
			case "NEON" -> {
				double flicker = Math.sin(t * 9.0 + i) * Math.sin(t * 5.3);
				rgb = mix(look.c1(), 0xFFFFFF, (float) (flicker > 0.82 ? 0.9 : 0.15));
				bold = true;
			}
			case "SPARKS" -> {
				double s = Math.sin(t * 6.0 + i * 12.9898) * 43758.5453;
				rgb = (s - Math.floor(s)) > 0.9 ? 0xFFFFFF : look.c1();
			}
			case "GLITCH" -> {
				double s = Math.sin(Math.floor(t * 12.0) * 78.233 + i * 12.9898) * 43758.5453;
				boolean hit = (s - Math.floor(s)) > 0.93;
				rgb = hit ? look.c2() : look.c1();
				obf = hit;
			}
			case "FIRE" -> rgb = mix(0xFF3000, 0xFFD030, (float) (0.5 + 0.5 * Math.sin(t * 7.0 - i * 0.9)));
			case "OCEAN" -> rgb = mix(0x0066FF, 0x00FFD0, (float) (0.5 + 0.5 * Math.sin(t * 2.2 - pos * 4.0)));
			case "SUNSET" -> rgb = mix(0xFF3E6C, 0xFFD23F, (float) (0.5 + 0.5 * Math.sin(t * 1.6 - pos * 3.0)));
			case "TOXIC" -> {
				rgb = mix(0x39FF14, 0xD4FF00, (float) (0.5 + 0.5 * Math.sin(t * 5.0 - i * 0.7)));
				bold = true;
			}
			case "ICE" -> {
				double s = Math.sin(t * 5.0 + i * 9.1) * 43758.5453;
				rgb = (s - Math.floor(s)) > 0.93 ? 0xFFFFFF : mix(0x7FD8FF, 0xC8F4FF, (float) (0.5 + 0.5 * Math.sin(t * 2.0 - pos * 3.0)));
			}
			case "GOLD" -> {
				double shine = ((t * 6.0) % (n + 6)) - 3;
				float k = (float) Math.max(0.0, 1.0 - Math.abs(shine - i) / 2.0);
				rgb = mix(0xE8A300, 0xFFFFFF, k);
				bold = true;
			}
			case "CANDY" -> rgb = ((int) Math.floor(t * 2.0) + i) % 2 == 0 ? 0xFF6EC7 : 0x6EE7FF;
			case "MATRIX" -> {
				double s = Math.sin(Math.floor(t * 10.0) * 37.719 + i * 12.9898) * 43758.5453;
				boolean hit = (s - Math.floor(s)) > 0.9;
				rgb = hit ? 0xCCFFCC : 0x00FF41;
				obf = hit;
			}
			case "STORM" -> {
				double s = Math.sin(Math.floor(t * 8.0) * 91.3 + 5.0) * 43758.5453;
				boolean flash = (s - Math.floor(s)) > 0.88;
				rgb = flash ? mix(0xFFFFFF, 0xFFF59A, (float) (0.5 + 0.5 * Math.sin(i * 1.3))) : mix(0x5A6475, 0x8D98AD, (float) (0.5 + 0.5 * Math.sin(t * 2.0 - pos * 3.0)));
			}
			case "BLOOD" -> {
				rgb = mix(0x7A0000, 0xFF1A1A, (float) (0.5 + 0.5 * Math.sin(t * 3.0 - pos * 2.0)));
				bold = true;
			}
			case "GALAXY" -> rgb = hsv(0.72F + 0.2F * (float) (0.5 + 0.5 * Math.sin(t * 1.5 - i * 0.45)));
			case "POLICE" -> rgb = (((int) Math.floor(t * 4.0) + (i * 2 >= n ? 1 : 0)) % 2 == 0) ? 0xFF2020 : 0x2060FF;
			case "AURORA" -> rgb = hsv(0.33F + 0.27F * (float) (0.5 + 0.5 * Math.sin(t * 1.2 - i * 0.35)));
			default -> rgb = look.c1();
		}
		return new Glyph(rgb, bold, obf);
	}

	public static int iconColor(Look look, int n) {
		return glyph(look, Math.max(0, n - 1), Math.max(1, n), now()).rgb();
	}

	private static boolean special(Style style, int cp) {
		if (cp == 0xE000) {
			return true;
		}
		net.minecraft.network.chat.FontDescription f = style.getFont();
		return f != null && !f.equals(net.minecraft.network.chat.FontDescription.DEFAULT);
	}

	public static Component apply(Component base, Look look) {
		int[] count = {0};
		base.visit((style, text) -> {
			text.codePoints().forEach(cp -> {
				if (!special(style, cp)) {
					count[0]++;
				}
			});
			return Optional.empty();
		}, Style.EMPTY);
		int n = count[0];
		if (n == 0) {
			return base;
		}
		double t = now();
		MutableComponent out = Component.empty();
		int[] idx = {0};
		base.visit((style, text) -> {
			text.codePoints().forEach(cp -> {
				String ch = new String(Character.toChars(cp));
				if (special(style, cp)) {
					out.append(Component.literal(ch).withStyle(style));
					return;
				}
				Glyph gl = glyph(look, idx[0]++, n, t);
				Style st = style.withColor(gl.rgb());
				if (gl.bold()) {
					st = st.withBold(true);
				}
				if (gl.obf()) {
					st = st.withObfuscated(true);
				}
				out.append(Component.literal(ch).withStyle(st));
			});
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}

	public static Component decorate(UUID uuid, boolean self, Component base) {
		Look look = lookFor(uuid, self);
		Component result = base;
		int iconRgb = -1;
		if (look != null) {
			iconRgb = iconColor(look, base.getString().length());
			result = apply(base, look);
		}
		if (Cosmetics.usesFireClient(uuid)) {
			result = iconRgb >= 0 ? com.fireclient.mod.client.ui.FireIcon.append(result, iconRgb) : com.fireclient.mod.client.ui.FireIcon.append(result);
		}
		return result;
	}

	public static int draw(GuiGraphicsExtractor g, Font font, String text, int x, int y, Look look) {
		double t = now();
		int n = text.length();
		int cx = x;
		for (int i = 0; i < n; i++) {
			Glyph gl = glyph(look, i, n, t);
			char c = text.charAt(i);
			if (gl.obf()) {
				c = "#%&$@?".charAt((int) ((t * 40 + i * 7) % 6));
			}
			String s = String.valueOf(c);
			g.text(font, s, cx, y, 0xFF000000 | gl.rgb(), true);
			if (gl.bold()) {
				g.text(font, s, cx + 1, y, 0xFF000000 | gl.rgb(), false);
			}
			cx += font.width(s) + (gl.bold() ? 1 : 0);
		}
		return cx - x;
	}
}
