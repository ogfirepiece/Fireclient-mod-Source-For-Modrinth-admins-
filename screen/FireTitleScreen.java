package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

import java.util.concurrent.atomic.AtomicBoolean;

public class FireTitleScreen extends FireScreen {
	private static final AtomicBoolean WELCOME_CHECKED = new AtomicBoolean();

	public FireTitleScreen() {
		super("FireClient");
	}

	@Override
	protected void init() {
		FireNet.start();
		com.fireclient.mod.client.ui.DefaultServers.ensure(this.minecraft);
		if (ModConfig.get().setupVersion < ModConfig.SETUP_VERSION && WELCOME_CHECKED.compareAndSet(false, true)) {
			Minecraft mc = this.minecraft;
			mc.execute(() -> com.fireclient.mod.client.ScreenNav.set(mc, new WelcomeScreen(this)));
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void background(GuiGraphicsExtractor g) {
		com.fireclient.mod.client.ui.Theme.background(g, this.width, this.height, true);
		if (Modules.flag("menufx", true) && com.fireclient.mod.client.ui.Theme.id() == com.fireclient.mod.client.ui.Theme.DEFAULT) {
			FireUi.embers(g, this.width, this.height, 60, 200);
		}
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		int cx = this.width / 2;
		Minecraft mc = this.minecraft;

		boolean small = this.height < 250;
		int px = small ? 2 : 3;
		int bw = 200;
		int bh = small ? 20 : 22;
		int step = bh + 4;
		int logoH = FireUi.flameHeight(px) + 8 + 24 + 4 + 10;
		int blockH = logoH + 14 + step * 3 + 8 + 20;
		int top = Math.max(10, (this.height - blockH) / 2 - 8);

		float pulse = 0.5F + 0.5F * (float) Math.sin(System.currentTimeMillis() / 600.0);
		int fw = FireUi.flameWidth(px);
		for (int i = 6; i >= 1; i--) {
			int rr = fw / 2 + i * 4 + Math.round(pulse * 3.0F);
			FireUi.roundRect(g, cx - rr, top + fw / 2 - rr, rr * 2, rr * 2, rr, (FireUi.ACCENT & 0xFFFFFF) | 0x09000000);
		}
		FireUi.flame(g, cx - fw / 2, top, px);
		FireUi.logoText(g, this.font, cx, top + FireUi.flameHeight(px) + 6, small ? 2.5F : 3.0F);
		String sub = "POWERED BY FIRENET";
		g.text(this.font, sub, cx - this.font.width(sub) / 2, top + logoH - 6, 0xFF8A8F99, false);

		int y = top + logoH + 14;

		int cardX = cx - bw / 2 - 12;
		int cardY = y - 10;
		int cardW = bw + 24;
		int cardH = step * 3 + 8 + 20 + 20;
		if (!com.fireclient.mod.client.ui.Theme.glass()) {
			for (int i = 5; i >= 1; i--) {
				FireUi.roundRect(g, cardX - i, cardY - i + 4, cardW + 2 * i, cardH + 2 * i, 12 + i, 0x12000000);
			}
			FireUi.roundRect(g, cardX, cardY, cardW, cardH, 12, 0x90080A0E);
			FireUi.roundOutline(g, cardX, cardY, cardW, cardH, 12, 0x38FFFFFF);
			g.fillGradient(cardX + 16, cardY, cardX + cardW - 16, cardY + 1, FireUi.ACCENT, FireUi.ACCENT_SOFT);
		}
		menuButton(g, cx - bw / 2, y, bw, bh, "Singleplayer", false, () -> com.fireclient.mod.client.ScreenNav.set(mc, new SelectWorldScreen(this)));
		menuButton(g, cx - bw / 2, y + step, bw, bh, "Multiplayer", false, () -> com.fireclient.mod.client.ScreenNav.set(mc, new JoinMultiplayerScreen(this)));
		int half = (bw - 4) / 2;
		boolean net = FireNet.online();
		menuButton(g, cx - bw / 2, y + step * 2, net ? half : bw, bh, "Cosmetics", false, () -> com.fireclient.mod.client.ScreenNav.set(mc, new StoreScreen(this, true)));
		if (net) menuButton(g, cx + 2, y + step * 2, half, bh, "Store", true, () -> com.fireclient.mod.client.ScreenNav.set(mc, new StoreScreen(this, false)));
		int y2 = y + step * 3 + 8;
		int third = (bw - 8) / 3;
		btn(g, cx - bw / 2, y2, third, 20, "Options", false, () -> com.fireclient.mod.client.ScreenNav.set(mc, new OptionsScreen(this, mc.options, false)));
		btn(g, cx - bw / 2 + third + 4, y2, third, 20, "Mods", false, () -> com.fireclient.mod.client.ScreenNav.set(mc, new FireClientScreen(this)));
		btn(g, cx - bw / 2 + (third + 4) * 2, y2, bw - (third + 4) * 2, 20, "Quit", false, mc::stop);

		int ty = 8;
		int chipLeft = net ? coinChip(g, this.width - 8, ty) : this.width - 4;
		String name = mc.getUser().getName();
		int nameW = this.font.width(name) + 14;
		FireUi.roundRect(g, chipLeft - nameW - 4, ty, nameW, 20, 5, CARD);
		FireUi.roundOutline(g, chipLeft - nameW - 4, ty, nameW, 20, 5, LINE);
		g.text(this.font, name, chipLeft - nameW + 3, ty + 6, FireUi.TEXT, false);
		claimButton(g, this.width - 8 - 90, ty + 24, 90, 18);
		wheelButton(g, this.width - 8 - 90, ty + 46, 90, 18);

		int unread = FireNet.UNREAD.values().stream().mapToInt(Integer::intValue).sum() + FireNet.incoming.size();
		int online = (int) FireNet.friends.stream().filter(FireNet.Profile::online).count();
		String friendsLabel = unread > 0 ? "Friends (" + unread + ")" : "Friends";
		if (net) toolButton(g, 8, ty, friendsLabel, online, () -> com.fireclient.mod.client.ScreenNav.set(mc, new FriendsScreen(this)));

		int sq = 20;
		int sx = this.width - sq - 8;
		int sy = this.height - sq - 8;
		boolean sover = hover(sx, sy, sq, sq);
		FireUi.roundRect(g, sx, sy, sq, sq, 5, sover ? CARD_HOVER : CARD);
		FireUi.roundOutline(g, sx, sy, sq, sq, 5, sover ? FireUi.ACCENT : LINE);
		FireUi.roundOutline(g, sx + 6, sy + 6, 8, 8, 2, sover ? FireUi.ACCENT : 0xFF5A6070);
		if (sover) {
			tip("Change back to Mojang screen");
		}
		hit(sx, sy, sq, sq, () -> {
			ModConfig.get().customTitle = false;
			ModConfig.save();
			com.fireclient.mod.client.ScreenNav.set(mc, new TitleScreen());
		});

		String themeText = "Theme = " + com.fireclient.mod.client.ui.Theme.name();
		FireUi.textScaled(g, this.font, themeText, 8, this.height - 14, 0.8F, FireUi.ACCENT_SOFT, false);
		hit(8, this.height - 16, Math.round(this.font.width(themeText) * 0.8F), 12, com.fireclient.mod.client.ui.Theme::cycle);
		if (hover(8, this.height - 16, Math.round(this.font.width(themeText) * 0.8F), 12)) {
			tip("Click to change the theme");
		}
		FireUi.textScaled(g, this.font, "FireClient 1.5.52  |  FireNet: " + FireNet.status, 12 + Math.round(this.font.width(themeText) * 0.8F), this.height - 14, 0.8F, 0xFF8A8F99, false);
	}

	private void menuButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean primary, Runnable action) {
		boolean over = hover(x, y, w, h);
		float t = FireUi.hoverAnim(x, y, w, h, over);
		int r = 8;
		if (t > 0.02F) {
			FireUi.glow(g, x, y, w, h, r, primary ? 0xFF8A3D : FireUi.ACCENT, t);
		}
		if (primary) {
			if (com.fireclient.mod.client.ui.Theme.sakura()) {
				FireUi.roundGradient(g, x, y, w, h, r, FireUi.lerp(0xFFFF7EB6, 0xFFFF9CC4, t), FireUi.lerp(0xFFB8467E, 0xFFD05C94, t));
			} else if (com.fireclient.mod.client.ui.Theme.glass()) {
				FireUi.roundRect(g, x, y, w, h, r, FireUi.lerp(0x6090DFFF, 0x88BFEFFF, t));
				FireUi.roundOutline(g, x, y, w, h, r, 0xB0FFFFFF);
			} else {
				FireUi.roundGradient(g, x, y, w, h, r, FireUi.lerp(0xFFE8541A, 0xFFFF8A3D, t), FireUi.lerp(0xFF8A2A10, 0xFFD5461A, t));

				FireUi.roundOutline(g, x, y, w, h, r, FireUi.lerp(0x40FFFFFF, 0x70FFFFFF, t));
			}
		} else if (com.fireclient.mod.client.ui.Theme.sakura()) {
			FireUi.roundRect(g, x, y, w, h, r, FireUi.lerp(0xE0B8467E, 0xF0D05C94, t));
			FireUi.roundOutline(g, x, y, w, h, r, FireUi.lerp(0xFFFF9CC4, 0xFFFFE0EE, t));
		} else if (com.fireclient.mod.client.ui.Theme.glass()) {
			FireUi.roundRect(g, x, y, w, h, r, FireUi.lerp(0x30FFFFFF, 0x58FFFFFF, t));
			FireUi.roundOutline(g, x, y, w, h, r, FireUi.lerp(0x90FFFFFF, 0xFFFFFFFF, t));
		} else {
			FireUi.roundGradient(g, x, y, w, h, r, FireUi.lerp(0xE0181D26, 0xF02A3140, t), FireUi.lerp(0xE00E1218, 0xF01A2030, t));
			FireUi.roundOutline(g, x, y, w, h, r, FireUi.lerp(0xFF2A303B, FireUi.ACCENT, t));
		}
		com.fireclient.mod.client.ui.Theme.buttonPetals(g, x, y, w, h);
		g.text(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - this.font.lineHeight) / 2 + 1, FireUi.TEXT, true);
		if (t > 0.05F) {
			int a = (int) (t * 255.0F) << 24;
			int shift = Math.round(t * 4.0F);
			g.text(this.font, ">", x + 6 + shift, y + (h - this.font.lineHeight) / 2 + 1, a | (FireUi.ACCENT_SOFT & 0xFFFFFF), false);
		}
		hit(x, y, w, h, action);
	}

	private int toolButton(GuiGraphicsExtractor g, int x, int y, String label, int online, Runnable action) {
		String badge = online > 0 ? String.valueOf(online) : null;
		int w = this.font.width(label) + 16 + (badge != null ? this.font.width(badge) + 14 : 0);
		boolean over = hover(x, y, w, 20);
		float t = FireUi.hoverAnim(x, y, w, 20, over);
		FireUi.roundRect(g, x, y, w, 20, 5, FireUi.lerp(CARD, CARD_HOVER, t));
		FireUi.roundOutline(g, x, y, w, 20, 5, FireUi.lerp(LINE, FireUi.ACCENT, t));
		g.text(this.font, label, x + 8, y + 6, FireUi.TEXT, false);
		if (badge != null) {
			int bx = x + 8 + this.font.width(label) + 6;
			FireUi.roundRect(g, bx, y + 6, 8, 8, 4, 0xFF3DDC4A);
			g.text(this.font, badge, bx + 12, y + 6, 0xFF7DEB86, false);
		}
		hit(x, y, w, 20, action);
		return x + w;
	}
}
