package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Module;
import com.fireclient.mod.client.module.Setting;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

public class ModSettingsScreen extends FireScreen {
	private static final int ROW_H = 36;
	private static final int TRACK_H = 6;

	private final Screen parent;
	private final Module module;
	private int active = -1;

	private final List<int[]> tracks = new ArrayList<>();

	public ModSettingsScreen(Screen parent, Module module) {
		super(module.name + " settings");
		this.parent = parent;
		this.module = module;
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		tracks.clear();
		int w = Math.min(280, this.width - 24);
		int rows = module.options.size();
		java.util.List<net.minecraft.util.FormattedCharSequence> desc = this.font.split(
				net.minecraft.network.chat.Component.literal(module.description()), w - 24);
		int descH = desc.size() * 10 + 6;
		boolean editor = module.id.equals("crosshair");
		int base = 46 + descH + (rows == 0 ? 20 : rows * ROW_H) + 34;

		cell = Math.max(4, Math.min(11, (this.height - 8 - base - 24) / com.fireclient.mod.client.features.CrosshairDesign.N));
		int editH = editor ? 24 + cell * com.fireclient.mod.client.features.CrosshairDesign.N : 0;
		int h = base + editH;
		int x = (this.width - w) / 2;
		int y = Math.max(4, (this.height - h) / 2);
		panel(g, x, y, w, h);

		FireUi.item(g, this.font, module.icon, x + 10, y + 10);
		g.text(this.font, module.name, x + 32, y + 10, FireUi.TEXT, true);
		g.text(this.font, "Settings", x + 32, y + 22, 0xFF8A8F99, false);
		boolean on = module.enabled();
		int bw = 62;
		int bx = x + w - bw - 10;
		boolean over = hover(bx, y + 11, bw, 18);
		g.fill(bx, y + 11, bx + bw, y + 29, on ? (over ? 0xFF5A8E26 : GREEN) : (over ? 0xFF2A2F3A : CARD_HOVER));
		String label = on ? "Enabled" : "Disabled";
		g.text(this.font, label, bx + (bw - this.font.width(label)) / 2, y + 16, on ? GREEN_TEXT : 0xFF8A8F99, false);
		hit(bx, y + 11, bw, 18, () -> {
			module.toggle();
			ModConfig.save();
		});
		g.fill(x + 10, y + 38, x + w - 10, y + 39, LINE);

		int dy = y + 44;
		for (net.minecraft.util.FormattedCharSequence line : desc) {
			g.text(this.font, line, x + 12, dy, 0xFFB8BEC9, false);
			dy += 10;
		}
		dy += 6;

		int sy = dy;
		for (int i = 0; i < rows; i++) {
			Setting s = module.options.get(i);
			int rowY = sy + i * ROW_H;
			g.text(this.font, fit(s.name, w - 90), x + 12, rowY, FireUi.TEXT, false);
			String value = s.text();
			g.text(this.font, value, x + w - 12 - this.font.width(value), rowY, FireUi.ACCENT_SOFT, false);

			int tx = x + 12;
			int tw = w - 24;
			int ty = rowY + 17;
			g.fill(tx, ty, tx + tw, ty + TRACK_H, 0xFF2A2F3A);
			int fillW = Math.round(tw * s.fraction());
			g.fill(tx, ty, tx + fillW, ty + TRACK_H, FireUi.ACCENT);
			boolean grab = active == i || hover(tx - 4, ty - 6, tw + 8, TRACK_H + 12);
			int hx = Math.max(tx, Math.min(tx + tw - 6, tx + fillW - 3));
			g.fill(hx, ty - 3, hx + 6, ty + TRACK_H + 3, grab ? 0xFFFFFFFF : 0xFFE0E0E0);
			tracks.add(new int[] {tx, ty, tw});
		}
		if (rows == 0) {
			g.text(this.font, "Nothing to adjust, just turn it on or off.", x + 12, sy + 2, 0xFF8A8F99, false);
		}
		if (editor) {
			editor(g, x + 12, sy + Math.max(rows, 0) * ROW_H + 4, w - 24);
		}

		btn(g, x + w / 2 - 40, y + h - 28, 80, 20, "Done", true, this::onClose);
	}

	private int cell = 11;
	private boolean[] pad;
	private int paintMode = -1;
	private int padX;
	private int padY;

	private void editor(GuiGraphicsExtractor g, int x, int y, int w) {
		if (pad == null) {
			pad = com.fireclient.mod.client.features.CrosshairDesign.cells();
		}
		int n = com.fireclient.mod.client.features.CrosshairDesign.N;
		g.text(this.font, "Draw your crosshair", x, y, FireUi.ACCENT_SOFT, false);
		padX = x;
		padY = y + 12;
		g.fill(padX - 1, padY - 1, padX + n * cell + 1, padY + n * cell + 1, LINE);
		for (int cy = 0; cy < n; cy++) {
			for (int cx = 0; cx < n; cx++) {
				int px = padX + cx * cell;
				int py = padY + cy * cell;
				boolean on = pad[cy * n + cx];
				int bg = ((cx + cy) & 1) == 0 ? 0xFF161A21 : 0xFF1B2029;
				g.fill(px, py, px + cell, py + cell, on ? com.fireclient.mod.client.features.CrosshairDesign.color() : bg);
			}
		}
		int rx = padX + n * cell + 12;
		int rw = x + w - rx;

		int pv = 0;
		int by = padY;
		if (n * cell >= 88) {
			g.text(this.font, "Preview", rx, padY, 0xFF8A8F99, false);
			pv = Math.min(rw, 50);
			g.fill(rx, padY + 11, rx + pv, padY + 11 + pv, 0xFF30363F);
			g.fill(rx + 1, padY + 12, rx + pv - 1, padY + 10 + pv, 0xFF3A4A3A);
			g.enableScissor(rx, padY + 11, rx + pv, padY + 11 + pv);
			com.fireclient.mod.client.features.CrosshairDesign.draw(g, pad, rx + pv / 2, padY + 11 + pv / 2,
					Math.max(1, Math.min(4, ModConfig.get().crosshairScale)), com.fireclient.mod.client.features.CrosshairDesign.color());
			g.disableScissor();
			by = padY + 11 + pv + 5;
		}
		String[] names = {"Clear", "Cross", "Dot", "Circle"};
		int bw = (rw - 4) / 2;
		for (int i = 0; i < names.length; i++) {
			int bx = rx + (i % 2) * (bw + 4);
			int yy = by + (i / 2) * 20;
			int kind = i == 0 ? 0 : i;
			btn(g, bx, yy, bw, 16, names[i], false, () -> {
				com.fireclient.mod.client.features.CrosshairDesign.preset(pad, kind);
				com.fireclient.mod.client.features.CrosshairDesign.save(pad);
				ModConfig.save();
			});
		}
	}

	private boolean paintAt(double mx, double my) {
		if (pad == null) {
			return false;
		}
		int n = com.fireclient.mod.client.features.CrosshairDesign.N;
		int cx = (int) Math.floor((mx - padX) / cell);
		int cy = (int) Math.floor((my - padY) / cell);
		if (cx < 0 || cy < 0 || cx >= n || cy >= n) {
			return false;
		}
		int i = cy * n + cx;
		if (paintMode < 0) {
			paintMode = pad[i] ? 0 : 1;
		}
		pad[i] = paintMode == 1;
		com.fireclient.mod.client.features.CrosshairDesign.save(pad);
		return true;
	}

	private void drag(double mouseX) {
		if (active < 0 || active >= tracks.size()) {
			return;
		}
		int[] t = tracks.get(active);
		float f = (float) ((mouseX - t[0]) / (double) Math.max(1, t[2]));
		module.options.get(active).setFraction(f);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == com.fireclient.mod.client.Keys.mouseLeft() && module.id.equals("crosshair")) {
			paintMode = -1;
			if (paintAt(event.x(), event.y())) {
				return true;
			}
		}
		if (event.button() == com.fireclient.mod.client.Keys.mouseLeft()) {
			for (int i = 0; i < tracks.size(); i++) {
				int[] t = tracks.get(i);
				if (event.x() >= t[0] - 4 && event.x() <= t[0] + t[2] + 4 && event.y() >= t[1] - 7 && event.y() <= t[1] + TRACK_H + 7) {
					active = i;
					drag(event.x());
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (paintMode >= 0) {
			paintAt(event.x(), event.y());
			return true;
		}
		if (active >= 0) {
			drag(event.x());
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (paintMode >= 0) {
			paintMode = -1;
			ModConfig.save();
			return true;
		}
		if (active >= 0) {
			active = -1;
			ModConfig.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		ModConfig.save();
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}
}
