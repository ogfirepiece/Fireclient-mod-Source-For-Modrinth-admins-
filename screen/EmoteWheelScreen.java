package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.HoldKey;
import com.fireclient.mod.client.ScreenNav;
import com.fireclient.mod.client.cosmetics.CosmeticAssets;
import com.fireclient.mod.client.cosmetics.Emotes;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

public final class EmoteWheelScreen extends FireScreen {
	private static final int CARD_W = 70;
	private static final int CARD_H = 24;

	private final int keyCode;
	private final List<CosmeticAssets.Entry> emotes = Emotes.ownedList();
	private boolean sawDown;
	private long openedAt = System.currentTimeMillis();
	private int hovered = -1;

	@Override
	protected long openAnimationMs() {
		return 0L;
	}

	public EmoteWheelScreen(KeyMapping key) {
		super("Emotes");
		this.keyCode = HoldKey.code(key, 71);
	}

	@Override
	protected void background(GuiGraphicsExtractor g) {
		g.fill(0, 0, this.width, this.height, 0x99000000);
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
	}

	private double angle(int i, int n) {
		return -Math.PI / 2.0 + i * (2.0 * Math.PI / n);
	}

	@Override
	public void tick() {
		super.tick();
		Boolean down = HoldKey.down(keyCode);
		if (down == null) {
			return;
		}
		if (down) {
			sawDown = true;
		} else if (sawDown && System.currentTimeMillis() - openedAt > 120L) {
			if (hovered >= 0 && hovered < emotes.size()) {
				Emotes.play(emotes.get(hovered).id());
			}
			close();
		}
	}

	private void close() {
		ScreenNav.set(this.minecraft, null);
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		int cx = this.width / 2;
		int cy = this.height / 2;
		int n = emotes.size();
		if (n == 0) {
			String msg = "No emotes yet - buy some in the Store";
			g.text(this.font, msg, cx - this.font.width(msg) / 2, cy - 4, FireUi.TEXT, true);
			return;
		}
		double radius = Math.max(60, Math.min(Math.min(this.width, this.height) / 2.0 - 34, 60 + n * 5.5));

		double dx = mx - cx;
		double dy = my - cy;
		hovered = -1;
		if (dx * dx + dy * dy > 22 * 22) {
			double a = Math.atan2(dy, dx) + Math.PI / 2.0;
			double step = 2.0 * Math.PI / n;
			a = ((a % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
			hovered = (int) Math.round(a / step) % n;
		}

		for (int s = 0; s < 72; s++) {
			double a = s * (2 * Math.PI / 72);
			int rx = cx + (int) Math.round(Math.cos(a) * radius * 0.62);
			int ry = cy + (int) Math.round(Math.sin(a) * radius * 0.62);
			g.fill(rx, ry, rx + 2, ry + 2, 0x66FFFFFF);
		}
		if (hovered >= 0) {
			double a = angle(hovered, n);
			for (int s = 1; s <= 12; s++) {
				int rx = cx + (int) Math.round(Math.cos(a) * radius * 0.62 * s / 12.0);
				int ry = cy + (int) Math.round(Math.sin(a) * radius * 0.62 * s / 12.0);
				g.fill(rx - 1, ry - 1, rx + 1, ry + 1, FireUi.ACCENT);
			}
		}

		for (int i = 0; i < n; i++) {
			double a = angle(i, n);
			int x = cx + (int) Math.round(Math.cos(a) * radius) - CARD_W / 2;
			int y = cy + (int) Math.round(Math.sin(a) * radius * 0.8) - CARD_H / 2;
			boolean sel = i == hovered;
			g.fill(x, y, x + CARD_W, y + CARD_H, sel ? FireUi.ACCENT : 0xE0151820);
			g.outline(x, y, CARD_W, CARD_H, sel ? 0xFFFFFFFF : LINE);
			String name = fit(emotes.get(i).name(), CARD_W - 8);
			g.text(this.font, name, x + (CARD_W - this.font.width(name)) / 2, y + (CARD_H - this.font.lineHeight) / 2 + 1, FireUi.TEXT, false);
			final int idx = i;
			hit(x, y, CARD_W, CARD_H, () -> {
				Emotes.play(emotes.get(idx).id());
				close();
			});
		}

		String label = hovered >= 0 ? emotes.get(hovered).name() : "EMOTES";
		g.text(this.font, label, cx - this.font.width(label) / 2, cy - 4, FireUi.TEXT, true);
		String hint = "Let go of the key (or click) to play";
		g.text(this.font, hint, cx - this.font.width(hint) / 2, this.height - 18, 0xFF8A8F99, false);
	}
}
