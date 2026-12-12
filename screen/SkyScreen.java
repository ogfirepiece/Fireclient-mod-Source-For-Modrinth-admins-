package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.features.SkyPresets;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public class SkyScreen extends FireScreen {
	private static final int ROW_H = 20;
	private final Screen parent;
		private int px;
	private int py;
	private int pw;
	private int ph;

	public SkyScreen(Screen parent) {
		super("Custom Sky");
		this.parent = parent;
	}

	@Override
	protected void init() {
		pw = Math.min(360, this.width - 16);
		ph = Math.min(this.height - 12, 270);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		panel(g, px, py, pw, ph);
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		ModConfig cfg = ModConfig.get();
		g.text(this.font, "Custom Sky", px + 12, py + 10, FireUi.TEXT, true);
		g.text(this.font, "Free skies built into FireClient. They really recolor your sky.", px + 12, py + 24, 0xFF8A8F99, false);
		btn(g, px + 12, py + 40, 70, 18, Modules.flag("customsky", false) ? "Sky: ON" : "Sky: OFF", Modules.flag("customsky", false),
				() -> Modules.setFlag("customsky", !Modules.flag("customsky", false)));
		btn(g, px + 90, py + 40, 60, 18, "Weaker", false, () -> cfg.skyOpacity = Math.max(10, cfg.skyOpacity - 10));
		btn(g, px + 154, py + 40, 60, 18, "Stronger", false, () -> cfg.skyOpacity = Math.min(100, cfg.skyOpacity + 10));
		g.text(this.font, "Strength " + cfg.skyOpacity + "%", px + 222, py + 45, FireUi.ACCENT_SOFT, false);

		int listY = py + 70;
		g.fill(px + 10, listY - 4, px + pw - 10, listY - 3, LINE);
		int colW = (pw - 24) / 2;
		double t = System.currentTimeMillis() / 1000.0;
		for (int i = 0; i < SkyPresets.ALL.length; i++) {
			SkyPresets.Preset s = SkyPresets.ALL[i];
			int cx = px + 10 + (i % 2) * (colW + 4);
			int cy = listY + (i / 2) * (ROW_H + 2);
			boolean sel = s.id().equals(cfg.skyId);
			g.fill(cx, cy, cx + colW, cy + ROW_H, sel ? 0xFF2A2F3A : CARD);
			g.outline(cx, cy, colW, ROW_H, sel ? FireUi.ACCENT : LINE);
			int sw = 0xFF000000 | SkyPresets.color(s.id(), t);
			int sw2 = 0xFF000000 | SkyPresets.color(s.id(), t + 4.0);
			g.fill(cx + 3, cy + 3, cx + 17, cy + ROW_H - 3, sw);
			g.fill(cx + 17, cy + 3, cx + 31, cy + ROW_H - 3, sw2);
			g.text(this.font, fit(s.name(), colW - 100), cx + 38, cy + 6, sel ? FireUi.ACCENT_SOFT : FireUi.TEXT, false);
			btn(g, cx + colW - 62, cy + 2, 58, ROW_H - 4, sel ? "Selected" : "Use", !sel, () -> {
				cfg.skyId = s.id();
				Modules.setFlag("customsky", true);
			});
		}
		int by = py + ph - 26;
		btn(g, px + 12, by, 70, 18, "Default sky", false, () -> {
			cfg.skyId = "";
			Modules.setFlag("customsky", false);
		});
		btn(g, px + pw - 12 - 70, by, 70, 18, "Done", true, this::onClose);
	}

	@Override
	public void onClose() {
		ModConfig.save();
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}
}
