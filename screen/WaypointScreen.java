package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.ui.FireUi;
import com.fireclient.mod.client.waypoint.Waypoints;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

public class WaypointScreen extends FireScreen {
	private static final int ROW_H = 20;

	private final Screen parent;
	private EditBox name;
	private EditBox ex;
	private EditBox ey;
	private EditBox ez;
	private int colorIndex;
	private int page;
	private int px;
	private int py;
	private int pw;
	private int ph;

	public WaypointScreen(Screen parent) {
		super("Waypoints");
		this.parent = parent;
	}

	@Override
	protected void init() {
		pw = Math.min(380, this.width - 16);
		ph = Math.min(this.height - 12, 250);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		int fy = py + 50;
		int numW = 46;
		int nameW = pw - 24 - numW * 3 - 6 * 3 - 52;
		name = box(px + 12, fy, nameW, "Name");
		name.setMaxLength(24);
		ex = box(px + 12 + nameW + 6, fy, numW, "X");
		ey = box(px + 12 + nameW + 6 + numW + 6, fy, numW, "Y");
		ez = box(px + 12 + nameW + 6 + (numW + 6) * 2, fy, numW, "Z");
	}

	private EditBox box(int x, int y, int w, String hint) {
		EditBox b = new EditBox(this.font, x, y, w, 18, Component.literal(hint));
		b.setHint(Component.literal(hint));
		b.setMaxLength(w > 60 ? 24 : 9);
		this.addRenderableWidget(b);
		return b;
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		panel(g, px, py, pw, ph);
	}

	private static double num(String s) {
		String t = s.trim();
		if (t.isEmpty()) {
			return Double.NaN;
		}
		try {
			return Double.parseDouble(t.replace(',', '.'));
		} catch (NumberFormatException e) {
			return Double.NEGATIVE_INFINITY;
		}
	}

	private void add() {
		double x = num(ex.getValue());
		double y = num(ey.getValue());
		double z = num(ez.getValue());
		if (x == Double.NEGATIVE_INFINITY || y == Double.NEGATIVE_INFINITY || z == Double.NEGATIVE_INFINITY) {
			showToast("Coordinates must be numbers");
			return;
		}
		Waypoints.add(this.minecraft, name.getValue(), x, y, z, Waypoints.COLORS[colorIndex]);
		name.setValue("");
		ex.setValue("");
		ey.setValue("");
		ez.setValue("");
		showToast("Waypoint added");
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		g.text(this.font, "Waypoints", px + 12, py + 10, FireUi.TEXT, true);
		g.text(this.font, "Add a place. Leave X, Y, Z empty to use where you stand.", px + 12, py + 24, 0xFF8A8F99, false);
		g.text(this.font, "Name and coordinates", px + 12, py + 38, FireUi.ACCENT_SOFT, false);

		int fy = py + 50;
		int addX = px + pw - 12 - 52;
		btn(g, addX, fy, 52, 18, "Add", true, this::add);

		int cx = px + 12;
		int cy = fy + 24;
		g.text(this.font, "Color", cx, cy + 3, 0xFF8A8F99, false);
		cx += 34;
		for (int i = 0; i < Waypoints.COLORS.length; i++) {
			int x = cx + i * 16;
			g.fill(x, cy, x + 12, cy + 12, Waypoints.COLORS[i]);
			if (i == colorIndex) {
				g.outline(x - 2, cy - 2, 16, 16, 0xFFFFFFFF);
			}
			int idx = i;
			hit(x, cy, 12, 12, () -> colorIndex = idx);
		}

		int listY = cy + 22;
		g.fill(px + 10, listY - 4, px + pw - 10, listY - 3, LINE);
		List<ModConfig.Waypoint> all = Waypoints.all();
		int footer = 30;
		int fit = Math.max(1, (py + ph - footer - listY) / ROW_H);
		int pages = Math.max(1, (all.size() + fit - 1) / fit);
		page = Math.max(0, Math.min(pages - 1, page));
		if (all.isEmpty()) {
			g.text(this.font, "No waypoints yet.", px + 12, listY + 4, 0xFF8A8F99, false);
		}
		String dim = Waypoints.dimension(this.minecraft);
		for (int row = 0; row < fit; row++) {
			int i = page * fit + row;
			if (i >= all.size()) {
				break;
			}
			ModConfig.Waypoint w = all.get(i);
			int y = listY + row * ROW_H;
			g.fill(px + 12, y + 4, px + 20, y + 12, w.color | 0xFF000000);
			g.text(this.font, fit(w.name, 120), px + 26, y + 4, FireUi.TEXT, false);
			String where = String.format(Locale.ROOT, "%d %d %d", (int) w.x, (int) w.y, (int) w.z);
			g.text(this.font, where, px + 150, y + 4, 0xFFB8BEC9, false);
			String info;
			if (this.minecraft.player != null && (w.dim == null || w.dim.isEmpty() || w.dim.equals(dim))) {
				double d = Math.sqrt(Math.pow(w.x - this.minecraft.player.getX(), 2) + Math.pow(w.y - this.minecraft.player.getY(), 2) + Math.pow(w.z - this.minecraft.player.getZ(), 2));
				info = (int) d + "m";
			} else {
				info = w.dim == null ? "" : w.dim.replace("the_", "");
			}
			g.text(this.font, info, px + pw - 12 - 52 - 6 - this.font.width(info), y + 4, FireUi.ACCENT_SOFT, false);
			btn(g, px + pw - 12 - 52, y + 1, 52, 17, "Delete", false, () -> {
				Waypoints.all().remove(w);
				ModConfig.save();
			});
		}
		int by = py + ph - 26;
		btn(g, px + 12, by, 60, 18, "Prev", false, () -> page--);
		btn(g, px + 78, by, 60, 18, "Next", false, () -> page++);
		String pg = (page + 1) + " / " + pages;
		g.text(this.font, pg, px + 146, by + 5, 0xFF8A8F99, false);
		btn(g, px + pw - 12 - 70, by, 70, 18, "Done", true, this::onClose);
	}

	@Override
	public void onClose() {
		ModConfig.save();
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}
}
