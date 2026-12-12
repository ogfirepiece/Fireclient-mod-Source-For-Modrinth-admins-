package com.fireclient.mod.client.hud;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class PotionIcons {
	private static final int ROW = 20;
	private static final String[] ROMAN = {"", "", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

	private PotionIcons() {
	}

	private static List<MobEffectInstance> effects(Minecraft mc) {
		List<MobEffectInstance> list = new ArrayList<>();
		if (mc.player != null) {
			list.addAll(mc.player.getActiveEffects());
		}
		return list;
	}

	private static String time(MobEffectInstance e) {
		if (e.isInfiniteDuration()) {
			return "inf";
		}
		int sec = e.getDuration() / 20;
		return sec / 60 + ":" + String.format(Locale.ROOT, "%02d", sec % 60);
	}

	static HudLayout.Size size(Minecraft mc) {
		List<MobEffectInstance> list = effects(mc);
		if (list.isEmpty()) {
			return new HudLayout.Size(60, 20);
		}
		int w = 0;
		for (MobEffectInstance e : list) {
			w = Math.max(w, mc.font.width(time(e)));
		}
		return new HudLayout.Size(2 + 18 + 4 + w + 4, list.size() * ROW + 2);
	}

	static void draw(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg) {
		Font font = mc.font;
		List<MobEffectInstance> list = effects(mc);
		HudLayout.Size s = size(mc);
		if (list.isEmpty()) {
			if (cfg.hudBackground) {
				g.fill(0, 0, s.w(), s.h(), FireUi.PANEL);
			}
			g.text(font, "Effects", 5, 6, FireUi.ACCENT_SOFT, cfg.hudShadow);
			return;
		}
		if (cfg.hudBackground) {
			g.fill(0, 0, s.w(), s.h(), FireUi.PANEL);
			g.fill(0, 0, 2, s.h(), FireUi.ACCENT);
		}
		int y = 2;
		for (MobEffectInstance e : list) {
			Identifier key = BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value());
			boolean drew = false;
			if (key != null) {
				try {
					Identifier sprite = Identifier.fromNamespaceAndPath(key.getNamespace(), "mob_effect/" + key.getPath());
					g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, 3, y, 18, 18);
					drew = true;
				} catch (RuntimeException ignored) {
				}
			}
			if (!drew) {
				g.fill(3, y, 21, y + 18, 0xFF000000 | e.getEffect().value().getColor());
			}
			int amp = e.getAmplifier() + 1;
			if (amp > 1) {
				String r = amp < ROMAN.length ? ROMAN[amp] : String.valueOf(amp);
				g.text(font, r, 21 - font.width(r), y + 10, 0xFFFFFFFF, true);
			}
			boolean low = !e.isInfiniteDuration() && e.getDuration() < 200;
			boolean blink = low && (System.currentTimeMillis() / 300L) % 2L == 0L;
			g.text(font, time(e), 25, y + 5, blink ? 0xFFFF5555 : low ? 0xFFFFAA55 : FireUi.TEXT, cfg.hudShadow);
			y += ROW;
		}
	}
}
