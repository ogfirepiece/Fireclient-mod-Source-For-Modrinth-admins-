package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.ScreenNav;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.cosmetics.NameFx;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class FxScreen extends FireScreen {
	private static final int ROW_H = 20;
	private final Screen parent;

	public FxScreen(Screen parent) {
		super("Name Effects");
		this.parent = parent;
	}

	private int panelW() {
		return Math.min(this.width - 20, 360);
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		panel(g, (this.width - panelW()) / 2, 14, panelW(), 52 + ((NameFx.EFFECTS.length + 1) / 2) * (ROW_H + 2) + 58);
	}

	private void changed() {
		ModConfig.save();
		FireNet.pushFx();
	}

	private String myName() {
		return this.minecraft.getUser().getName();
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		int x = (this.width - panelW()) / 2 + 10;
		int w = panelW() - 20;
		int y = 22;
		ModConfig c = ModConfig.get();
		text(g, "NAME EFFECTS", x, y, FireUi.TEXT);
		text(g, "Buy more in the Store (NAME FX tab)", x + w - this.font.width("Buy more in the Store (NAME FX tab)"), y, 0xFF8A8F99);
		y += 14;
		String name = myName();
		int colW = (w - 4) / 2;
		int idx = 0;
		for (String effect : NameFx.EFFECTS) {
			int cx = x + (idx % 2) * (colW + 4);
			int cy = y + (idx / 2) * (ROW_H + 2);
			idx++;
			boolean owned = NameFx.owns(effect);
			boolean sel = effect.equals(c.fxNameEffect == null ? "" : c.fxNameEffect);
			g.fill(cx, cy, cx + colW, cy + ROW_H, sel ? 0xFF2A2F3A : CARD);
			g.outline(cx, cy, colW, ROW_H, sel ? FireUi.ACCENT : LINE);
			text(g, fit(effect.isEmpty() ? "None" : effect.replace('_', ' '), 62), cx + 5, cy + 6, owned ? FireUi.TEXT : 0xFF6A6F79);
			int nx = cx + 70;
			if (effect.isEmpty()) {
				text(g, name, nx, cy + 6, 0xFFFFFFFF);
			} else {
				NameFx.draw(g, this.font, name, nx, cy + 6, new NameFx.Look(effect, c.fxNameC1, c.fxNameC2));
				if (!owned) {
					g.fill(nx - 4, cy + 1, cx + colW - 1, cy + ROW_H - 1, 0x99000000);
					text(g, "Locked", cx + colW - 38, cy + 6, 0xFFAAAAAA);
				}
			}
			final String chosen = effect;
			if (owned) {
				hit(cx, cy, colW, ROW_H, () -> {
					c.fxNameEffect = chosen;
					changed();
				});
			}
		}
		y += ((NameFx.EFFECTS.length + 1) / 2) * (ROW_H + 2);
		y += 4;
		int half = (w - 4) / 2;
		btn(g, x, y, half, 18, "Color 1", false, () -> {
			c.fxNameC1 = next(c.fxNameC1);
			changed();
		});
		btn(g, x + half + 4, y, half, 18, "Color 2", false, () -> {
			c.fxNameC2 = next(c.fxNameC2);
			changed();
		});
		g.fill(x + 2, y + 15, x + half - 2, y + 17, 0xFF000000 | c.fxNameC1);
		g.fill(x + half + 6, y + 15, x + w - 2, y + 17, 0xFF000000 | c.fxNameC2);
		y += 24;
		btn(g, x, y, 70, 18, "< Back", false, this::onClose);
	}

	@Override
	public void onClose() {
		ScreenNav.set(this.minecraft, parent);
	}

	private static int next(int color) {
		int[] p = NameFx.PALETTE;
		for (int i = 0; i < p.length; i++) {
			if (p[i] == color) {
				return p[(i + 1) % p.length];
			}
		}
		return p[0];
	}
}
