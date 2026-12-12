package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Module;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class FireClientScreen extends FireScreen {
	private static final String[] TABS = {"MOD MENU", "GENERAL", "PERFORMANCE", "COSMETIC", "GRAPHICS"};
	private static final String[] FILTERS = {"All", "HUD", "PvP"};

	private static final int BAR_Y = 8;
	private static final int BAR_H = 20;
	private static final int TAB_Y = 33;
	private static final int TAB_H = 22;
	private static final int PANEL_Y = 61;

	private static final int CARD_H = 62;
	private static final int CARD_MIN_W = 92;
	private static final int GAP = 6;
	private static final int SCROLLBAR = 8;
	private static final float WHEEL_PIXELS = 30.0F;

	private static int tab;
	private static int filter;
	private static boolean favOnly;
	private static String query = "";
	private static float scrollTarget;
	private static float scrollNow;

	private record Row(String name, Supplier<String> value, BooleanSupplier on, Runnable click) {
	}

	private final Screen parent;
	private EditBox search;
	private int px;
	private int py;
	private int pw;
	private int ph;
	private long lastFrameNanos = System.nanoTime();

	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private float maxScroll;

	public FireClientScreen(Screen parent) {
		super("FireClient");
		this.parent = parent;
		com.fireclient.mod.client.ui.MenuSounds.open();
	}

	@Override
	protected long openAnimationMs() {
		return 280L;
	}

	@Override
	protected void init() {
		pw = Math.min(this.width - 16, 760);
		ph = Math.max(80, this.height - PANEL_Y - 8);
		px = (this.width - pw) / 2;
		py = PANEL_Y;

		int chipsW = 0;
		for (String f : FILTERS) {
			chipsW += this.font.width(f) + 24 + 4;
		}
		int heartW = 22;
		int sx = px + 8 + chipsW + 6;
		int sRight = px + pw - 8 - heartW - 6;
		int sw = Math.max(50, Math.min(170, sRight - sx));
		search = new EditBox(this.font, sRight - sw, py + 8, sw, 18, Component.literal("Search"));
		search.setMaxLength(24);
		search.setHint(Component.literal("Search"));
		search.setValue(query);
		search.setResponder(s -> {
			query = s.toLowerCase(Locale.ROOT);
			scrollTarget = 0;
		});
		search.visible = tab == 0;
		search.active = tab == 0;
		this.addRenderableWidget(search);
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		panel(g, px, py, pw, ph);
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		topBar(g);
		tabs(g);
		if (tab == 0) {
			modGrid(g);
		} else {
			settings(g);
		}
	}

	private void topBar(GuiGraphicsExtractor g) {
		int logoX = 10;
		FireUi.flame(g, logoX, BAR_Y + 1, 2);
		int textW = this.font.width("FIRECLIENT");
		FireUi.logoText(g, this.font, logoX + FireUi.flameWidth(2) + 6 + textW / 2, BAR_Y + 6, 1.0F);

		int right = this.width - 10;
		int w = 64;
		boolean net = com.fireclient.mod.client.net.FireNet.online();
		claimButton(g, right - w, BAR_Y, w, BAR_H);
		int left = net ? coinChip(g, right - w - 4, BAR_Y) : right + 6;
		left = quick(g, left - 6, "LAYOUT", () -> {
			ModConfig.save();
			com.fireclient.mod.client.ScreenNav.set(this.minecraft, new HudEditorScreen(this));
		});
		if (net) {
			left = quick(g, left - 4, "STORE", () -> com.fireclient.mod.client.ScreenNav.set(this.minecraft, new StoreScreen(this, false)));
			quick(g, left - 4, "FRIENDS", () -> com.fireclient.mod.client.ScreenNav.set(this.minecraft, new FriendsScreen(this)));
		}
	}

	private void tabs(GuiGraphicsExtractor g) {
		int x = px;
		for (int i = 0; i < TABS.length; i++) {
			final int idx = i;
			int w = this.font.width(TABS[i]) + 18;
			boolean sel = tab == i;
			boolean over = hover(x, TAB_Y, w, TAB_H);
			FireUi.roundRect(g, x, TAB_Y, w, TAB_H, 7, sel ? FireUi.ACCENT : over ? CARD_HOVER : CARD);
			g.text(this.font, TABS[i], x + 9, TAB_Y + 7, FireUi.TEXT, false);
			hit(x, TAB_Y, w, TAB_H, () -> {
				tab = idx;
				scrollTarget = 0;
				this.rebuildWidgets();
			});
			x += w + 3;
		}
	}

	private int quick(GuiGraphicsExtractor g, int right, String label, Runnable action) {
		int w = this.font.width(label) + 14;
		int x = right - w;
		boolean over = hover(x, BAR_Y, w, BAR_H);
		FireUi.roundRect(g, x, BAR_Y, w, BAR_H, 6, over ? CARD_HOVER : CARD);
		FireUi.roundOutline(g, x, BAR_Y, w, BAR_H, 6, over ? FireUi.ACCENT : LINE);
		g.text(this.font, label, x + 7, BAR_Y + 6, FireUi.TEXT, false);
		hit(x, BAR_Y, w, BAR_H, action);
		return x;
	}

	private List<Module> visible() {
		List<Module> out = new ArrayList<>();
		for (Module m : Modules.all()) {
			if (filter > 0 && !m.tags.contains(FILTERS[filter])) {
				continue;
			}
			if (favOnly && !Modules.isFavorite(m.id)) {
				continue;
			}
			if (!query.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(query)) {
				continue;
			}
			out.add(m);
		}
		return out;
	}

	private boolean inGrid(int x, int y) {
		return x >= gridX && x < gridX + gridW && y >= gridY && y < gridY + gridH;
	}

	private void gridHit(int x, int y, int w, int h, Runnable action) {
		int x0 = Math.max(x, gridX);
		int y0 = Math.max(y, gridY);
		int x1 = Math.min(x + w, gridX + gridW);
		int y1 = Math.min(y + h, gridY + gridH);
		if (x1 > x0 && y1 > y0) {
			hit(x0, y0, x1 - x0, y1 - y0, action);
		}
	}

	private boolean gridHover(int x, int y, int w, int h) {
		return inGrid(mouseX, mouseY) && hover(x, y, w, h);
	}

	private void modGrid(GuiGraphicsExtractor g) {
		int x = px + 8;
		for (int i = 0; i < FILTERS.length; i++) {
			final int idx = i;
			int w = this.font.width(FILTERS[i]) + 24;
			boolean sel = filter == idx;
			boolean over = hover(x, py + 8, w, 18);
			FireUi.roundRect(g, x, py + 8, w, 18, 6, sel ? FireUi.ACCENT : over ? CARD_HOVER : CARD);
			g.text(this.font, FILTERS[i], x + 12, py + 13, FireUi.TEXT, false);
			hit(x, py + 8, w, 18, () -> {
				filter = idx;
				scrollTarget = 0;
			});
			x += w + 4;
		}

		int fx = px + pw - 8 - 22;
		boolean favOver = hover(fx, py + 8, 22, 18);
		g.fill(fx, py + 8, fx + 22, py + 26, favOnly ? FireUi.ACCENT : favOver ? CARD_HOVER : CARD);
		g.text(this.font, "♥", fx + 8, py + 13, FireUi.TEXT, false);
		hit(fx, py + 8, 22, 18, () -> {
			favOnly = !favOnly;
			scrollTarget = 0;
		});

		gridX = px + 8;
		gridY = py + 34;
		gridW = pw - 16;
		gridH = ph - 34 - 6;

		int usableW = gridW - SCROLLBAR;
		int cols = Math.max(2, (usableW + GAP) / (CARD_MIN_W + GAP));
		int cardW = (usableW - GAP * (cols - 1)) / cols;
		int rowH = CARD_H + GAP;
		List<Module> mods = visible();
		int totalRows = (mods.size() + cols - 1) / cols;
		float contentH = Math.max(0, totalRows * rowH - GAP);
		maxScroll = Math.max(0.0F, contentH - gridH);

		long now = System.nanoTime();
		float dt = Math.min(0.05F, (now - lastFrameNanos) / 1.0e9F);
		lastFrameNanos = now;
		scrollTarget = Math.max(0.0F, Math.min(scrollTarget, maxScroll));
		scrollNow = Math.max(0.0F, Math.min(scrollNow, maxScroll));
		float ease = 1.0F - (float) Math.exp(-dt * 16.0F);
		scrollNow += (scrollTarget - scrollNow) * ease;
		if (Math.abs(scrollTarget - scrollNow) < 0.05F) {
			scrollNow = scrollTarget;
		}

		g.enableScissor(gridX, gridY, gridX + gridW, gridY + gridH);
		int firstRow = Math.max(0, (int) (scrollNow / rowH));
		int lastRow = Math.min(totalRows - 1, (int) ((scrollNow + gridH) / rowH));
		for (int r = firstRow; r <= lastRow; r++) {
			int cy = gridY + Math.round(r * rowH - scrollNow);
			for (int c = 0; c < cols; c++) {
				int idx = r * cols + c;
				if (idx >= mods.size()) {
					break;
				}
				card(g, mods.get(idx), gridX + c * (cardW + GAP), cy, cardW);
			}
		}
		g.disableScissor();

		if (mods.isEmpty()) {
			g.text(this.font, "No modules match.", gridX + 6, gridY + 12, 0xFF8A8F99, false);
		}

		if (maxScroll > 0.0F) {
			int trackX = px + pw - 8 - 4;
			g.fill(trackX, gridY, trackX + 4, gridY + gridH, 0x30FFFFFF);
			int thumbH = Math.max(18, Math.round(gridH * (gridH / contentH)));
			int thumbY = gridY + Math.round((gridH - thumbH) * (scrollNow / maxScroll));
			g.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, FireUi.ACCENT);

			hit(trackX - 3, gridY, 10, gridH, () -> {
				float t = (this.mouseY - gridY - 9) / (float) Math.max(1, gridH - 18);
				scrollTarget = Math.max(0.0F, Math.min(maxScroll, t * maxScroll));
			});
		}
	}

	private void card(GuiGraphicsExtractor g, Module m, int x, int y, int w) {
		if (y + CARD_H < gridY || y > gridY + gridH) {
			return;
		}
		boolean on = m.enabled();
		boolean over = gridHover(x, y, w, CARD_H);
		float t = FireUi.hoverAnim(x, y, w, CARD_H, over);
		FireUi.roundRect(g, x, y, w, CARD_H, 7, FireUi.lerp(CARD, CARD_HOVER, t));
		if (on) {
			FireUi.roundGradient(g, x + 1, y + 1, w - 2, 26, 6, 0x30A5E84A, 0x00A5E84A);
		}
		FireUi.roundOutline(g, x, y, w, CARD_H, 7, FireUi.lerp(on ? 0xFF5A8E26 : LINE, FireUi.ACCENT, t));

		FireUi.item(g, this.font, m.icon, x + 7, y + 5);
		boolean fav = Modules.isFavorite(m.id);
		boolean heartOver = gridHover(x + w - 20, y + 3, 18, 18);
		g.text(this.font, "♥", x + w - 15, y + 8, fav ? FireUi.ACCENT : heartOver ? 0xFF8A8F99 : 0xFF555A63, false);
		gridHit(x + w - 20, y + 3, 18, 18, () -> Modules.toggleFavorite(m.id));

		int nameColor = m.implemented ? FireUi.TEXT : 0xFF8A8F99;
		g.text(this.font, fit(m.name, w - 12), x + 6, y + 26, nameColor, false);

		int by = y + CARD_H - 23;
		int gear = 18;
		boolean hasOptions = m.implemented;
		boolean gOver = hasOptions && gridHover(x + 6, by, gear, 18);
		g.fill(x + 6, by, x + 6 + gear, by + 18, gOver ? 0xFF2A2F3A : CARD_HOVER);
		g.text(this.font, "⚙", x + 11, by + 5, hasOptions ? FireUi.TEXT : 0xFF444851, false);
		if (hasOptions) {
			gridHit(x + 6, by, gear, 18, () -> {
				ModConfig.save();
				com.fireclient.mod.client.ScreenNav.set(this.minecraft, m.id.equals("waypoints") ? new WaypointScreen(this) : m.id.equals("hud_spotify") || m.id.equals("hud_lyrics") ? new SpotifyScreen(this) : m.id.equals("customsky") ? new SkyScreen(this) : new ModSettingsScreen(this, m));
			});
		}
		int sx = x + 6 + gear + 4;
		int sw = w - 12 - gear - 4;
		boolean sOver = m.implemented && gridHover(sx, by, sw, 18);
		String label = !m.implemented ? "Coming soon" : on ? "Enabled" : "Disabled";
		int bg = !m.implemented ? CARD : on ? (sOver ? 0xFF5A8E26 : GREEN) : (sOver ? 0xFF2A2F3A : CARD_HOVER);
		FireUi.roundRect(g, sx, by, sw, 18, 6, bg);
		g.text(this.font, fit(label, sw - 4), sx + (sw - Math.min(sw - 4, this.font.width(label))) / 2, by + 5,
				on ? GREEN_TEXT : 0xFF8A8F99, false);
		if (m.implemented) {
			gridHit(sx, by, sw, 18, () -> {
				m.toggle();
				ModConfig.save();
			});
		}
	}

	private List<Row> rows() {
		ModConfig c = ModConfig.get();
		List<Row> r = new ArrayList<>();
		switch (tab) {
			case 1 -> {
				r.add(toggle("Confirm Disconnect", () -> c.confirmDisconnect, v -> c.confirmDisconnect = v));
				r.add(toggle("Menu Sounds", () -> c.menuSounds, v -> c.menuSounds = v));
				r.add(toggle("Chat Timestamps", () -> c.chatTimestamps, v -> c.chatTimestamps = v));
				r.add(toggle("Custom Title Screen", () -> c.customTitle, v -> c.customTitle = v));
				r.add(toggle("HUD Overlay", () -> c.hudEnabled, v -> c.hudEnabled = v));
				r.add(toggle("Combine Info Panel", () -> c.combineInfo, v -> c.combineInfo = v));
				r.add(new Row("Reset HUD Layout", () -> "Reset", null, () -> {
					for (HudElementType t : HudElementType.values()) {
						c.el(t).reset(t);
					}
					showToast("HUD layout reset");
				}));
			}
			case 2 -> {
				r.add(toggle("Panel Background", () -> c.hudBackground, v -> c.hudBackground = v));
				r.add(toggle("Text Shadow", () -> c.hudShadow, v -> c.hudShadow = v));
				r.add(toggle("Menu Effects (embers)", () -> Modules.flag("menufx", true), v -> Modules.setFlag("menufx", v)));
				r.add(toggle("Animated Tab", () -> c.animateTab, v -> c.animateTab = v));
			}
			case 3 -> {
				r.add(toggle("Show Fire Icon Next To Names", () -> Modules.flag("nametags", true), v -> Modules.setFlag("nametags", v)));
				r.add(toggle("Show Others' Capes", () -> Modules.flag("showcapes", true), v -> Modules.setFlag("showcapes", v)));
				r.add(toggle("Show Others' Shields", () -> Modules.flag("showshields", true), v -> Modules.setFlag("showshields", v)));
				r.add(toggle("Only Show Own Cosmetics", () -> Modules.flag("owncosmetics", false), v -> Modules.setFlag("owncosmetics", v)));
			}
			default -> {
				r.add(toggle("Minimal View Bobbing", () -> !this.minecraft.options.bobView().get(), v -> this.minecraft.options.bobView().set(!v)));
				r.add(new Row("Theme", () -> com.fireclient.mod.client.ui.Theme.name(), null, com.fireclient.mod.client.ui.Theme::cycle));
				r.add(new Row("Crosshair Pixel Size", () -> String.valueOf(c.crosshairScale), null,
						() -> c.crosshairScale = c.crosshairScale >= 4 ? 1 : c.crosshairScale + 1));
				r.add(new Row("Zoom FOV", () -> String.valueOf(c.zoomFov), null,
						() -> c.zoomFov = c.zoomFov >= 60 ? 30 : c.zoomFov + 10));
				r.add(new Row("FOV Changer value", () -> String.valueOf(c.fovValue), null,
						() -> c.fovValue = c.fovValue >= 110 ? 70 : c.fovValue + 10));
			}
		}
		return r;
	}

	private static Row toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
		return new Row(name, null, get, () -> set.accept(!get.getAsBoolean()));
	}

	private void settings(GuiGraphicsExtractor g) {
		g.text(this.font, TABS[tab] + " SETTINGS", px + 10, py + 12, FireUi.TEXT, true);
		List<Row> rows = rows();
		int cols = pw >= 420 ? 2 : 1;
		int colW = (pw - 20 - (cols - 1) * 10) / cols;
		for (int i = 0; i < rows.size(); i++) {
			Row r = rows.get(i);
			int x = px + 10 + (i % cols) * (colW + 10);
			int y = py + 34 + (i / cols) * 26;
			boolean over = hover(x, y, colW, 22);
			FireUi.roundRect(g, x, y, colW, 22, 6, over ? CARD_HOVER : CARD);
			FireUi.roundOutline(g, x, y, colW, 22, 6, over ? FireUi.ACCENT : LINE);
			g.text(this.font, fit(r.name, colW - 60), x + 8, y + 7, FireUi.TEXT, false);
			if (r.on != null) {
				boolean on = r.on.getAsBoolean();
				int sx = x + colW - 34;
				FireUi.roundRect(g, sx, y + 5, 26, 12, 6, on ? GREEN : 0xFF2A2F3A);
				FireUi.roundRect(g, on ? sx + 15 : sx + 1, y + 6, 10, 10, 5, on ? GREEN_TEXT : 0xFF8A8F99);
			} else {
				String v = r.value.get();
				g.text(this.font, v, x + colW - 8 - this.font.width(v), y + 7, FireUi.ACCENT_SOFT, false);
			}
			hit(x, y, colW, 22, () -> {
				r.click.run();
				ModConfig.save();
			});
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (tab == 0) {
			scrollTarget = Math.max(0.0F, Math.min(maxScroll, scrollTarget - (float) scrollY * WHEEL_PIXELS));
		}
		return true;
	}

	@Override
	public void onClose() {
		ModConfig.save();
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}
}
