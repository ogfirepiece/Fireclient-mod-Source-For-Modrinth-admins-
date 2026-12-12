package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.ui.CoinFx;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public abstract class FireScreen extends Screen {
	public static int BG = 0xF00C0E13;
	public static int CARD = 0xFF12151B;
	public static int CARD_HOVER = 0xFF1A1E26;
	public static int LINE = 0xFF262A33;
	public static int GREEN = 0xFF4C7A1E;
	public static int GREEN_TEXT = 0xFFA5E84A;

	private record Hit(int x, int y, int w, int h, Runnable action) {
	}

	private List<Hit> hits = new ArrayList<>();
	private List<Hit> building = new ArrayList<>();
	protected int mouseX;
	protected int mouseY;
	protected String toast = "";
	private long toastUntil;
	private boolean failed;
	private String tooltip;
	private long openedAt;

	protected long openAnimationMs() {
		return 220L;
	}

	private float openProgress() {
		long total = openAnimationMs();
		if (total <= 0L || openedAt == 0L) {
			return 1.0F;
		}
		float t = Math.min(1.0F, (System.currentTimeMillis() - openedAt) / (float) total);
		float u = 1.0F - t;
		return 1.0F - u * u * u;
	}

	protected void tip(String text) {
		this.tooltip = text;
	}

	private boolean pushOpen(GuiGraphicsExtractor g) {
		float p = openProgress();
		if (p >= 1.0F) {
			return false;
		}
		float scale = 0.94F + 0.06F * p;
		g.pose().pushMatrix();
		g.pose().translate(this.width / 2.0F * (1.0F - scale), this.height / 2.0F * (1.0F - scale) + (1.0F - p) * 10.0F);
		g.pose().scale(scale, scale);
		return true;
	}

	private void popOpen(GuiGraphicsExtractor g, boolean pushed) {
		if (pushed) {
			g.pose().popMatrix();
		}
	}

	protected FireScreen(String title) {
		super(Component.literal(title));
	}

	protected abstract void panels(GuiGraphicsExtractor g);

	protected abstract void content(GuiGraphicsExtractor g, int mx, int my);

	protected void background(GuiGraphicsExtractor g) {
		com.fireclient.mod.client.ui.Theme.background(g, this.width, this.height, false);
		if (!com.fireclient.mod.client.ui.Theme.glass() && !com.fireclient.mod.client.ui.Theme.sakura()) {
			FireUi.embers(g, this.width, this.height, 36, 130);
		}
	}

	public void showToast(String text) {
		this.toast = text;
		this.toastUntil = System.currentTimeMillis() + 3500L;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
		background(g);
		boolean pushed = pushOpen(g);
		panels(g);
		popOpen(g, pushed);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		this.mouseX = mx;
		this.mouseY = my;
		if (openedAt == 0L) {
			openedAt = System.currentTimeMillis();
		}
		building = new ArrayList<>();
		tooltip = null;
		boolean pushed = pushOpen(g);
		super.extractRenderState(g, mx, my, delta);
		try {
			content(g, mx, my);
		} catch (RuntimeException e) {
			if (!failed) {
				failed = true;
				com.fireclient.mod.FireClientMod.LOGGER.error("FireClient screen {} failed to draw", this.getClass().getSimpleName(), e);
			}
			g.text(this.font, "FireClient UI error: " + e, 8, this.height - 14, 0xFFFF5555, false);
		}
		popOpen(g, pushed);
		float open = openProgress();
		if (open < 1.0F) {
			g.fill(0, 0, this.width, this.height, ((int) ((1.0F - open) * 200.0F) << 24));
		}
		if (!toast.isEmpty() && System.currentTimeMillis() < toastUntil) {
			int w = this.font.width(toast) + 16;
			int x = (this.width - w) / 2;
			FireUi.glow(g, x, 8, w, 18, 6, FireUi.ACCENT, 0.8F);
			FireUi.roundRect(g, x, 8, w, 18, 6, 0xF0101218);
			FireUi.roundOutline(g, x, 8, w, 18, 6, FireUi.ACCENT);
			g.text(this.font, toast, x + 8, 14, FireUi.TEXT, false);
		}
		hits = building;
		com.fireclient.mod.client.phone.PhoneUi.render(g, this.font, this.width, this.height, mx, my, true);
		CoinFx.render(g);
		if (tooltip != null) {
			int tw = this.font.width(tooltip) + 10;
			int tx = Math.min(mx + 10, this.width - tw - 2);
			int ty = Math.min(my + 12, this.height - 18);
			g.fill(tx, ty, tx + tw, ty + 16, 0xF0100010);
			g.outline(tx, ty, tw, 16, 0xFF5028A0);
			g.text(this.font, tooltip, tx + 5, ty + 4, FireUi.TEXT, false);
		}
	}

	protected boolean hover(int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	protected void hit(int x, int y, int w, int h, Runnable action) {
		building.add(new Hit(x, y, w, h, action));
	}

	protected void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		for (int i = 4; i >= 1; i--) {
			FireUi.roundRect(g, x - i, y - i + 3, w + 2 * i, h + 2 * i, 9 + i, 0x14000000);
		}
		FireUi.roundRect(g, x, y, w, h, 9, BG);
		FireUi.roundGradient(g, x + 1, y + 1, w - 2, Math.min(46, h - 2), 8, (FireUi.ACCENT & 0xFFFFFF) | 0x26000000, FireUi.ACCENT & 0xFFFFFF);
		FireUi.roundOutline(g, x, y, w, h, 9, LINE);
		g.fillGradient(x + 12, y, x + w - 12, y + 1, FireUi.ACCENT, FireUi.ACCENT_SOFT);
	}

	private static int btnBg(boolean primary, boolean over) {
		int bg = primary ? (over ? 0xFFFF8238 : FireUi.ACCENT) : (over ? 0xFF2A2F3A : 0xFF1A1E26);
		if (com.fireclient.mod.client.ui.Theme.sakura() && !primary) {
			bg = over ? 0xFFD05C94 : 0xFFB8467E;
		} else if (com.fireclient.mod.client.ui.Theme.glass() && !primary) {
			bg = over ? 0x55FFFFFF : 0x30FFFFFF;
		}
		return bg;
	}

	protected void btn(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean primary, Runnable action) {
		boolean over = hover(x, y, w, h);
		float t = FireUi.hoverAnim(x, y, w, h, over);
		int bg = FireUi.lerp(btnBg(primary, false), btnBg(primary, true), t);
		int r = h >= 16 ? 6 : 3;
		if (t > 0.02F) {
			FireUi.glow(g, x, y, w, h, r, FireUi.ACCENT, t);
		}
		if (primary) {
			FireUi.roundGradient(g, x, y, w, h, r, FireUi.lerp(bg, 0xFFFFFFFF, 0.12F), FireUi.lerp(bg, 0xFF000000, 0.14F));
		} else {
			FireUi.roundRect(g, x, y, w, h, r, bg);
			FireUi.roundOutline(g, x, y, w, h, r, FireUi.lerp(LINE, FireUi.ACCENT, t));
		}
		com.fireclient.mod.client.ui.Theme.buttonPetals(g, x, y, w, h);
		Font f = this.font;
		g.text(f, label, x + (w - f.width(label)) / 2, y + (h - f.lineHeight) / 2 + 1, FireUi.TEXT, false);
		hit(x, y, w, h, action);
	}

	protected void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
		g.text(this.font, s, x, y, color, false);
	}

	protected String fit(String text, int maxW) {
		if (this.font.width(text) <= maxW) {
			return text;
		}
		String t = text;
		while (t.length() > 1 && this.font.width(t + "..") > maxW) {
			t = t.substring(0, t.length() - 1);
		}
		return t + "..";
	}

	protected int coinChip(GuiGraphicsExtractor g, int rightX, int y) {
		String s = com.fireclient.mod.client.net.FireNet.signedIn ? String.valueOf(CoinFx.display(com.fireclient.mod.client.net.FireNet.coins)) : "--";
		int w = this.font.width(s) + 26;
		int x = rightX - w;
		FireUi.roundRect(g, x, y, w, 20, 5, CARD);
		FireUi.roundOutline(g, x, y, w, 20, 5, LINE);
		float flash = CoinFx.flash();
		if (flash > 0.0F) {
			FireUi.roundOutline(g, x, y, w, 20, 5, ((int) (flash * 255.0F) << 24) | 0xFFD34D);
		}
		FireUi.flame(g, x + 6, y + 5, 1);
		g.text(this.font, s, x + 18, y + 6, 0xFFFFD34D, false);
		CoinFx.setTarget(x + 11.0F, y + 10.0F);
		return x;
	}

	protected static boolean claimedToday() {
		String id = claimKey();
		return id != null && java.time.LocalDate.now().toString().equals(ModConfig.get().claimDays.get(id));
	}

	private static String claimKey() {
		try {
			return com.fireclient.mod.client.net.FireNet.myUuid();
		} catch (RuntimeException e) {
			return null;
		}
	}

	private boolean claiming;

	protected void claimButton(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		if (!com.fireclient.mod.client.net.FireNet.online() || claiming || claimedToday()) {
			return;
		}
		String label = (w >= 110 ? "Claim +5 Firecoins" : "Claim +5");
		btn(g, x, y, w, h, label, true, () -> {
			if (!com.fireclient.mod.client.net.FireNet.signedIn) {
				showToast("FireNet: " + com.fireclient.mod.client.net.FireNet.status);
				return;
			}
			if (claiming || claimedToday()) {
				return;
			}
			claiming = true;
			final float fromX = x + w / 2.0F;
			final float fromY = y + h / 2.0F;
			final int before = com.fireclient.mod.client.net.FireNet.coins;
			CoinFx.begin(before);
			com.fireclient.mod.client.net.FireNet.claimCoins((ok, msg) -> this.minecraft.execute(() -> {
				claiming = false;
				showToast(msg);
				if (ok) {
					String id = claimKey();
					if (id != null) {
						ModConfig.get().claimDays.put(id, java.time.LocalDate.now().toString());
						ModConfig.save();
					}
					int gain = Math.max(1, com.fireclient.mod.client.net.FireNet.coins - before);
					CoinFx.launch(fromX, fromY, Math.min(gain, 8), gain);
				} else {
					CoinFx.cancel();
				}
			}));
		});
	}

	protected static boolean spunThisWeek() {
		String id = claimKey();
		return id != null && currentWeekKey().equals(ModConfig.get().wheelWeeks.get(id));
	}

	protected static String currentWeekKey() {
		java.time.LocalDate d = java.time.LocalDate.now();
		return d.get(java.time.temporal.WeekFields.ISO.weekBasedYear()) + "-W" + d.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear());
	}

	protected void wheelButton(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		if (!com.fireclient.mod.client.net.FireNet.online() || spunThisWeek()) {
			return;
		}
		btn(g, x, y, w, h, w >= 90 ? "Weekly Wheel" : "Wheel", true,
				() -> com.fireclient.mod.client.ScreenNav.set(this.minecraft, new WheelScreen(this)));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (openProgress() < 1.0F) {
			return true;
		}
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (event.button() != com.fireclient.mod.client.Keys.mouseLeft()) {
			return false;
		}
		if (com.fireclient.mod.client.phone.PhoneUi.click(event.x(), event.y())) {
			return true;
		}
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
				com.fireclient.mod.client.ui.MenuSounds.click();
				h.action.run();
				return true;
			}
		}
		return false;
	}
}
