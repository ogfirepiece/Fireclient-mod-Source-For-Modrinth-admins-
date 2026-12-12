package com.fireclient.mod.client.features;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;

public final class SkyPresets {
	public record Preset(String id, String name) {
	}

	public static final Preset[] ALL = {
			new Preset("sunset", "Sunset"), new Preset("aurora", "Aurora"), new Preset("galaxy", "Galaxy"),
			new Preset("candy", "Candy"), new Preset("toxic", "Toxic"), new Preset("blood", "Blood Moon"),
			new Preset("ocean", "Ocean"), new Preset("rainbow", "Rainbow"), new Preset("midnight", "Midnight"),
			new Preset("gold", "Golden Hour"), new Preset("sakura", "Sakura"),
			new Preset("inferno", "Inferno"), new Preset("emerald", "Emerald"), new Preset("vaporwave", "Vaporwave")
	};

	public static volatile long lastHit;

	private SkyPresets() {
	}

	public static boolean known(String id) {
		for (Preset p : ALL) {
			if (p.id().equals(id)) {
				return true;
			}
		}
		return false;
	}

	private static int mix(int a, int b, float k) {
		k = Math.max(0F, Math.min(1F, k));
		int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
		int g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
		int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
		return (r << 16) | (g << 8) | bl;
	}

	private static int hsv(float h, float s, float v) {
		return java.awt.Color.HSBtoRGB(h - (float) Math.floor(h), s, v) & 0xFFFFFF;
	}

	public static int color(String id, double t) {
		float w = (float) (0.5 + 0.5 * Math.sin(t * 0.35));
		return switch (id) {
			case "sunset" -> mix(0xFF5A36, 0xC2185B, w);
			case "aurora" -> hsv(0.36F + 0.2F * w, 0.75F, 0.8F);
			case "galaxy" -> mix(0x3A1C8C, 0xB02BA8, w);
			case "candy" -> mix(0xFF8AD0, 0x8AD8FF, w);
			case "toxic" -> mix(0x35E01B, 0xC9F000, w);
			case "blood" -> mix(0x6E0A0A, 0xD01818, w);
			case "ocean" -> mix(0x0A5BD0, 0x14D2C0, w);
			case "rainbow" -> hsv((float) (t * 0.04), 0.7F, 0.95F);
			case "midnight" -> mix(0x0A0F33, 0x1B2A6B, w);
			case "gold" -> mix(0xFFB300, 0xFF7A18, w);
			case "sakura" -> mix(0xFFB7D5, 0xFF7EB6, w);
			case "inferno" -> mix(0xFF3B00, 0xFF9A00, w);
			case "emerald" -> mix(0x046B45, 0x2EE59D, w);
			case "vaporwave" -> mix(0xFF4FD8, 0x35D0FF, w);
			default -> 0x78A7FF;
		};
	}

	public static String active() {
		if (!Modules.flag("customsky", false)) {
			return null;
		}
		String id = ModConfig.get().skyId;
		// module switched on without picking a sky: use the first one instead of doing nothing
		return id != null && known(id) ? id : ALL[0].id();
	}

	/** Tints a vanilla ARGB colour. Only called while a sky is active. */
	public static int apply(int vanilla, float whiten) {
		lastHit = System.currentTimeMillis();
		String id = active();
		if (id == null) {
			return vanilla;
		}
		int own = mix(color(id, System.currentTimeMillis() / 1000.0), 0xFFFFFF, whiten);
		float lum = (((vanilla >> 16) & 255) * 0.3F + ((vanilla >> 8) & 255) * 0.59F + (vanilla & 255) * 0.11F) / 255F;
		float dayK = Math.max(0.3F, Math.min(1F, lum / 0.55F));
		int dark = mix(0x000000, own, dayK);
		return (vanilla & 0xFF000000) | mix(vanilla & 0xFFFFFF, dark, ModConfig.get().skyOpacity / 100F);
	}
}
