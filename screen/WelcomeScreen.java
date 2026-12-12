package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Set;

public class WelcomeScreen extends FireScreen {
	private static final String[] NAMES = {"Casual", "Default", "FPS / Competitive"};
	private static final String[] DESCS = {
			"Relaxed everyday setup, useful HUD modules on.",
			"Balanced set of modules for general use, classic FireClient out-of-box config.",
			"Minimal HUD focused on performance and competitive info."};

	private static final Item[][] ICONS = {
			{Items.WHEAT_SEEDS, Items.CLOCK, Items.MAP},
			{Items.DIAMOND_SWORD, Items.CLOCK, Items.IRON_CHESTPLATE},
			{Items.REDSTONE, Items.GOLDEN_SWORD, Items.ENDER_PEARL}};

	private final Screen parent;
	private int step;
	private int preset = 1;
	private long stepStart = FireUi.now();

	public WelcomeScreen(Screen parent) {
		super("Welcome to FireClient Have fun!");
		this.parent = parent;
	}

	@Override
	protected void init() {
		FireNet.start();
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	private void goTo(int s) {
		step = s;
		stepStart = FireUi.now();
	}

	private void apply(int p) {
		ModConfig cfg = ModConfig.get();
		cfg.hudEnabled = true;
		Set<HudElementType> on = switch (p) {
			case 0 -> Set.of(HudElementType.FPS, HudElementType.COORDS, HudElementType.CLOCK, HudElementType.DIRECTION);
			case 1 -> Set.of(HudElementType.FPS, HudElementType.CPS, HudElementType.PING, HudElementType.ARMOR, HudElementType.KEYSTROKES);
			default -> Set.of(HudElementType.FPS, HudElementType.CPS, HudElementType.PING, HudElementType.COMBO, HudElementType.REACH,
					HudElementType.KEYSTROKES, HudElementType.ARMOR, HudElementType.POTIONS);
		};
		for (HudElementType t : HudElementType.values()) {
			if (t != HudElementType.INFO) {
				cfg.el(t).enabled = on.contains(t);
			}
		}
		cfg.combineInfo = false;
	}

	private boolean presetChosen;

	private void finish() {
		ModConfig cfg = ModConfig.get();
		if (presetChosen) {
			apply(preset);
		}
		cfg.setupVersion = ModConfig.SETUP_VERSION;
		ModConfig.save();
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
	}

	@Override
	protected void background(GuiGraphicsExtractor g) {
		FireUi.gradient(g, 0, 0, this.width, this.height, 0xFF06070A, 0xFF220C05);
		FireUi.gradient(g, 0, this.height * 2 / 3, this.width, this.height - this.height * 2 / 3, 0x00FF5A00, 0x48FF5A00);
		FireUi.embers(g, this.width, this.height, 80, 220);
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		int cx = this.width / 2;
		if (step == 0) {
			hero(g, cx, mx, my);
		} else if (step == 1) {
			collections(g, cx);
		} else {
			account(g, cx);
		}
		for (int i = 0; i < 3; i++) {
			int dx = cx - 16 + i * 12;
			g.fill(dx, this.height - 16, dx + 8, this.height - 13, i == step ? FireUi.ACCENT : 0x60FFFFFF);
		}
		long elapsed = FireUi.now() - stepStart;
		if (elapsed < 350L) {
			g.fill(0, 0, this.width, this.height, Math.round(255.0F * (1.0F - elapsed / 350.0F)) << 24);
		}
	}

	private void hero(GuiGraphicsExtractor g, int cx, int mx, int my) {
		int px = this.height < 250 ? 3 : 5;
		int logoScale = this.height < 250 ? 2 : 3;
		int flameH = FireUi.flameHeight(px);

		int total = flameH + 10 + 8 * logoScale + 14 + 12 + 14 + 22 + 6 + 16;
		int fy = Math.max(8, (this.height - 24 - total) / 2);
		float bob = (float) Math.sin(System.currentTimeMillis() / 400.0) * 2.0F;
		FireUi.flame(g, cx - FireUi.flameWidth(px) / 2, fy + Math.round(bob), px);
		int ty = fy + flameH + 10;
		FireUi.logoText(g, this.font, cx, ty, logoScale);
		int y = ty + 8 * logoScale + 10;
		FireUi.bigText(g, this.font, "Your HUD. Your friends. Your cosmetics.", cx, y, 1.0F, FireUi.ACCENT_SOFT, true);
		y += 16;
		FireUi.bigText(g, this.font, "60+ modules  |  Friends & chat  |  Cosmetic store", cx, y, 0.85F, 0xFFB0B4BC, false);
		y += 22;
		btn(g, cx - 80, y, 160, 22, "Get started", true, () -> goTo(1));
		btn(g, cx - 30, y + 28, 60, 16, "Skip", false, this::finish);
	}

	private void collections(GuiGraphicsExtractor g, int cx) {
		FireUi.bigText(g, this.font, "Choose a Module Collection", cx, 16, 1.6F, FireUi.TEXT, true);
		FireUi.bigText(g, this.font, "Select a module preset to configure your game settings.", cx, 38, 0.9F, 0xFFAAAAAA, false);
		int cw = Math.min(150, (this.width - 60) / 3);
		int ch = 130;
		int x0 = cx - (cw * 3 + 20) / 2;
		int y = Math.max(56, this.height / 2 - ch / 2 - 10);
		for (int i = 0; i < 3; i++) {
			final int idx = i;
			int x = x0 + i * (cw + 10);
			boolean sel = preset == i;
			boolean over = hover(x, y, cw, ch);
			g.fill(x, y, x + cw, y + ch, over ? 0xE0161A22 : 0xE00E1116);
			g.outline(x, y, cw, ch, sel ? FireUi.ACCENT : LINE);
			if (sel) {
				g.outline(x + 1, y + 1, cw - 2, ch - 2, 0x80FF6A1A);
			}
			for (int k = 0; k < 3; k++) {
				FireUi.item(g, this.font, ICONS[i][k], x + cw / 2 - 28 + k * 20, y + 12);
			}
			FireUi.bigText(g, this.font, NAMES[i], x + cw / 2, y + 44, 1.1F, sel ? FireUi.ACCENT : FireUi.TEXT, true);
			var lines = this.font.split(net.minecraft.network.chat.Component.literal(DESCS[i]), cw - 16);
			int ly = y + 62;
			for (var seq : lines) {
				g.text(this.font, seq, x + 8, ly, 0xFF9AA0AA, false);
				ly += 10;
			}
			hit(x, y, cw, ch, () -> preset = idx);
		}
		FireUi.bigText(g, this.font, "This can be adjusted from the mod menu at any time (Right Shift).", cx, y + ch + 10, 0.8F, 0xFF8A8F99, false);
		btn(g, cx - 60, y + ch + 26, 120, 22, "Next", true, () -> {
			apply(preset);
			goTo(2);
		});
		btn(g, cx - 30, y + ch + 52, 60, 14, "Back", false, () -> goTo(0));
	}

	private void account(GuiGraphicsExtractor g, int cx) {
		int y = Math.max(20, this.height / 2 - 80);
		FireUi.bigText(g, this.font, "FireNet", cx, y, 1.8F, FireUi.TEXT, true);
		FireUi.bigText(g, this.font, "Friends, chat and cosmetics are shared with the FireClient launcher.", cx, y + 22, 0.9F, 0xFFAAAAAA, false);
		int w = 260;
		g.fill(cx - w / 2, y + 40, cx + w / 2, y + 100, 0xE00E1116);
		g.outline(cx - w / 2, y + 40, w, 60, LINE);
		String st = FireNet.signedIn ? "Connected as " + this.minecraft.getUser().getName() : "Status: " + FireNet.status;
		g.text(this.font, st, cx - w / 2 + 10, y + 50, FireNet.signedIn ? 0xFF55FF55 : 0xFFFFB347, false);
		g.text(this.font, "Press Claim on the title screen to get 5 Firecoins every day.", cx - w / 2 + 10, y + 64, 0xFFAAAAAA, false);
		g.text(this.font, "Spend them on capes and shields in the Store.", cx - w / 2 + 10, y + 76, 0xFFAAAAAA, false);
		g.text(this.font, "A white fire icon marks every FireClient player.", cx - w / 2 + 10, y + 88, 0xFFFFFFFF, false);
		btn(g, cx - 70, y + 112, 140, 22, "Finish setup", true, this::finish);
		btn(g, cx - 30, y + 140, 60, 14, "Back", false, () -> goTo(1));
	}

	@Override
	public void onClose() {
		finish();
	}
}
