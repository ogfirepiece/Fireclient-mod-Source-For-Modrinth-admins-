package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.cosmetics.Cosmetics;
import com.fireclient.mod.client.cosmetics.NameFx;
import com.fireclient.mod.client.net.FireNet;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public class StoreScreen extends FireScreen {
	private static final int CARD_W = 104;
	private static final int CARD_H = 112;

	private final Screen parent;
	private boolean ownedOnly;
	private String type = "cape";
	private int scroll;

	public StoreScreen(Screen parent, boolean ownedOnly) {
		super("Store");
		this.parent = parent;
		this.ownedOnly = ownedOnly;
	}

	@Override
	protected void init() {
		FireNet.start();
		try {
			new Thread(() -> {
				try {
					FireNet.refreshStore();
				} catch (Exception ignored) {
				}
			}, "FireNet-store").start();
		} catch (RuntimeException ignored) {
		}
	}

	private List<FireNet.StoreItem> items() {
		List<FireNet.StoreItem> out = new ArrayList<>();
		for (FireNet.StoreItem i : FireNet.store) {
			if (i.type().equals(type) && (!ownedOnly || i.owned())) {
				out.add(i);
			}
		}
		return out;
	}

	@Override
	protected void panels(GuiGraphicsExtractor g) {
		panel(g, 20, 40, this.width - 40, this.height - 60);
	}

	@Override
	protected void content(GuiGraphicsExtractor g, int mx, int my) {
		g.text(this.font, ownedOnly ? "COSMETICS" : "STORE", 22, 14, FireUi.TEXT, true);
		g.text(this.font, "Cosmetics only. Earn Firecoins by playing, never pay-to-win.", 22, 26, 0xFF8A8F99, false);
		coinChip(g, this.width - 22, 10);
		claimButton(g, this.width - 22 - 130, 10, 120, 20);
		wheelButton(g, this.width - 22 - 130, 34, 120, 20);
		btn(g, 22, this.height - 18, 60, 14, "< Back", false, () -> com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent));

		int x = 30;
		String[] types = {"cape", "shield", "hat", "wings", "emote", "namefx"};
		String[] names = {"CAPES", "SHIELDS", "HATS", "WINGS", "EMOTES", "NAME FX"};
		for (int i = 0; i < types.length; i++) {
			final String t = types[i];
			boolean sel = type.equals(t);
			int w = this.font.width(names[i]) + 20;
			g.fill(x, 48, x + w, 66, sel ? FireUi.ACCENT : CARD);
			g.text(this.font, names[i], x + 10, 53, FireUi.TEXT, false);
			hit(x, 48, w, 18, () -> {
				type = t;
				scroll = 0;
			});
			x += w + 4;
		}
		int w = this.font.width(ownedOnly ? "SHOWING: OWNED" : "SHOWING: ALL") + 16;
		btn(g, this.width - 30 - w, 48, w, 18, ownedOnly ? "SHOWING: OWNED" : "SHOWING: ALL", false, () -> {
			ownedOnly = !ownedOnly;
			scroll = 0;
		});

		btn(g, this.width - 30 - w - 82 - 62, 48, 56, 18, "Pets", false,
				() -> com.fireclient.mod.client.ScreenNav.set(this.minecraft, new PetsScreen(this)));
		btn(g, this.width - 30 - w - 82, 48, 76, 18, "Colors", false,
				() -> com.fireclient.mod.client.ScreenNav.set(this.minecraft, new FxScreen(this)));

		List<FireNet.StoreItem> list = items();
		int gridX = 30;
		int gridY = 74;
		int cols = Math.max(1, (this.width - 60) / (CARD_W + 8));
		int rows = Math.max(1, (this.height - 20 - gridY - 8) / (CARD_H + 8));
		int perPage = cols * rows;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, (list.size() - 1) / perPage)));
		if (list.isEmpty()) {
			String msg = !FireNet.signedIn ? "FireNet is offline: " + FireNet.status : ownedOnly ? "You don't own any yet. Open STORE to buy some." : "Nothing here.";
			g.text(this.font, msg, gridX, gridY + 20, 0xFF8A8F99, false);
		}
		int start = scroll * perPage;
		for (int i = 0; i < perPage && start + i < list.size(); i++) {
			card(g, list.get(start + i), gridX + (i % cols) * (CARD_W + 8), gridY + (i / cols) * (CARD_H + 8));
		}
		int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
		if (pages > 1) {
			String p = (scroll + 1) + " / " + pages;
			g.text(this.font, p, this.width / 2 - this.font.width(p) / 2, this.height - 16, 0xFF8A8F99, false);
			btn(g, this.width / 2 - 60, this.height - 20, 20, 14, "<", false, () -> scroll = Math.max(0, scroll - 1));
			btn(g, this.width / 2 + 40, this.height - 20, 20, 14, ">", false, () -> scroll = Math.min(pages - 1, scroll + 1));
		}
	}

	private void card(GuiGraphicsExtractor g, FireNet.StoreItem item, int x, int y) {
		boolean over = hover(x, y, CARD_W, CARD_H);
		g.fill(x, y, x + CARD_W, y + CARD_H, over ? CARD_HOVER : CARD);
		g.outline(x, y, CARD_W, CARD_H, LINE);
		g.text(this.font, fit(item.name(), CARD_W - 12), x + 6, y + 6, FireUi.TEXT, false);

		if (item.type().equals("wings") || item.type().equals("emote") || item.type().equals("namefx")
				|| (item.type().equals("hat") && item.id().startsWith(com.fireclient.mod.client.cosmetics.Hats3d.PREFIX))) {
			fxCard(g, item, x, y);
			return;
		}

		Identifier tex = Cosmetics.texture(item.id());
		int pw = 40;
		int ph = item.type().equals("cape") ? 64 : 72;
		int px = x + (CARD_W - pw) / 2;
		int py = y + 20;
		if (tex != null) {
			if (item.type().equals("hat")) {
				g.blit(RenderPipelines.GUI_TEXTURED, tex, px, py + 4, 0.0F, 0.0F, 40, 40, 1, 1, 1, 1);
			} else if (item.type().equals("cape")) {
				g.blit(RenderPipelines.GUI_TEXTURED, tex, px, py, 1.0F, 1.0F, pw, ph, 10, 16, 64, 32);
			} else {
				pw = 40;
				ph = 72;
				g.blit(RenderPipelines.GUI_TEXTURED, tex, px, py, 1.0F, 1.0F, 40, 72, 12, 22, 64, 64);
			}
		} else {
			g.fill(px, py, px + pw, py + ph, 0xFF20242C);
		}

		boolean equipped = item.id().equals(item.type().equals("cape") ? FireNet.myCape : item.type().equals("hat") ? FireNet.myHat : FireNet.myShield);
		int by = y + CARD_H - 22;
		if (!item.owned()) {
			btn(g, x + 6, by, CARD_W - 12, 16, "Buy  " + item.price(), true, () -> FireNet.buy(item.id(), (ok, msg) -> this.minecraft.execute(() -> showToast(ok ? "Bought " + item.name() : msg))));
		} else if (equipped) {
			btn(g, x + 6, by, CARD_W - 12, 16, "Equipped (remove)", false, () -> FireNet.equip(item.type(), null, (ok, msg) -> this.minecraft.execute(() -> showToast(ok ? "Removed" : msg))));
		} else {
			btn(g, x + 6, by, CARD_W - 12, 16, "Equip", false, () -> FireNet.equip(item.type(), item.id(), (ok, msg) -> this.minecraft.execute(() -> showToast(ok ? "Equipped " + item.name() : msg))));
		}
	}

	private static final java.util.Map<String, Identifier> PREVIEWS = new java.util.HashMap<>();

	private void fxCard(GuiGraphicsExtractor g, FireNet.StoreItem item, int x, int y) {
		boolean hat = item.type().equals("hat");
		boolean wings = item.type().equals("wings") || hat;
		boolean nameFx = item.type().equals("namefx");
		String asset = item.id().substring(item.id().indexOf('_') + 1);
		int px = x + (CARD_W - 64) / 2;
		int py = y + 16;
		if (wings) {
			Identifier tex = PREVIEWS.computeIfAbsent((hat ? "h:" : "w:") + asset, k -> {
				String a = asset;
				Identifier t = com.fireclient.mod.client.cosmetics.CosmeticAssets.texture((hat ? "hats3d/" : "wings/") + a + "/preview.png", (hat ? "hatprev_" : "wingprev_") + a);
				return t;
			});
			if (tex != null) {
				g.blit(RenderPipelines.GUI_TEXTURED, tex, px, py, 0.0F, 0.0F, 64, 64, 1, 1, 1, 1);
			}
		} else if (nameFx) {
			g.fill(x + 6, py + 8, x + CARD_W - 6, py + 56, 0xFF20242C);
			String who = this.minecraft.getUser().getName();
			com.fireclient.mod.client.config.ModConfig cfg = com.fireclient.mod.client.config.ModConfig.get();
			int tw = this.font.width(who);
			NameFx.draw(g, this.font, who, x + (CARD_W - tw) / 2, py + 28, new NameFx.Look(asset.toUpperCase(java.util.Locale.ROOT), cfg.fxNameC1, cfg.fxNameC2));
		} else {
			g.fill(px, py + 8, px + 64, py + 56, 0xFF20242C);
			drawEmotePreview(g, asset, px + 32, py + 8);
		}
		text(g, fit(item.desc() == null ? "" : item.desc(), CARD_W - 12), x + 6, y + CARD_H - 32, 0xFF8A8F99);

		int by = y + CARD_H - 22;
		if (!item.owned()) {
			String label = item.price() == 0 ? "Get (free)" : "Buy  " + item.price();
			btn(g, x + 6, by, CARD_W - 12, 16, label, true, () -> FireNet.buy(item.id(), (ok, msg) -> this.minecraft.execute(() -> showToast(ok ? "Bought " + item.name() : msg))));
		} else if (nameFx) {
			com.fireclient.mod.client.config.ModConfig cfg = com.fireclient.mod.client.config.ModConfig.get();
			String effect = asset.toUpperCase(java.util.Locale.ROOT);
			if (effect.equals(cfg.fxNameEffect)) {
				btn(g, x + 6, by, CARD_W - 12, 16, "Equipped (remove)", false, () -> {
					cfg.fxNameEffect = "";
					com.fireclient.mod.client.config.ModConfig.save();
					FireNet.pushFx();
				});
			} else {
				btn(g, x + 6, by, CARD_W - 12, 16, "Equip", false, () -> {
					cfg.fxNameEffect = effect;
					com.fireclient.mod.client.config.ModConfig.save();
					FireNet.pushFx();
					showToast("Equipped " + item.name());
				});
			}
		} else if (wings) {
			boolean equipped = item.id().equals(hat ? FireNet.myHat : FireNet.myWings);
			String eqType = hat ? "hat" : "wings";
			if (equipped) {
				btn(g, x + 6, by, CARD_W - 12, 16, "Equipped (remove)", false, () -> FireNet.equip(eqType, null, (ok, msg) -> this.minecraft.execute(() -> showToast(ok ? "Removed" : msg))));
			} else {
				btn(g, x + 6, by, CARD_W - 12, 16, "Equip", false, () -> FireNet.equip(eqType, item.id(), (ok, msg) -> this.minecraft.execute(() -> showToast(ok ? "Equipped " + item.name() : msg))));
			}
		} else {
			btn(g, x + 6, by, CARD_W - 12, 16, "Play", false, () -> {
				if (this.minecraft.player == null) {
					showToast("Join a world to play emotes (hold G there)");
				} else {
					com.fireclient.mod.client.cosmetics.Emotes.play(asset);
					showToast("Playing " + item.name() + " (close the menu)");
				}
			});
		}
	}

	private static void seg(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int color) {
		int n = Math.max(1, (int) Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
		for (int i = 0; i <= n; i++) {
			int x = Math.round(x0 + (x1 - x0) * i / n);
			int y = Math.round(y0 + (y1 - y0) * i / n);
			g.fill(x - 1, y - 1, x + 1, y + 1, color);
		}
	}

	private static float[] limb(float x, float y, float len, float[] s) {
		float rx = 0, ry = 0, rz = 0;
		if (s != null) {
			float k = (float) (Math.PI / 180.0);
			rx = s[0] * com.fireclient.mod.client.cosmetics.geo.GeoModel.ROT_X * k;
			ry = s[1] * com.fireclient.mod.client.cosmetics.geo.GeoModel.ROT_Y * k;
			rz = s[2] * com.fireclient.mod.client.cosmetics.geo.GeoModel.ROT_Z * k;
		}

		float vx = 0, vy = len, vz = 0;
		float y1 = vy * (float) Math.cos(rx) - vz * (float) Math.sin(rx);
		float z1 = vy * (float) Math.sin(rx) + vz * (float) Math.cos(rx);
		vy = y1;
		vz = z1;
		float x2 = vx * (float) Math.cos(ry) + vz * (float) Math.sin(ry);
		vx = x2;
		float x3 = vx * (float) Math.cos(rz) - vy * (float) Math.sin(rz);
		float y3 = vx * (float) Math.sin(rz) + vy * (float) Math.cos(rz);
		return new float[] {x + x3, y + y3};
	}

	private static void part(GuiGraphicsExtractor g, Identifier skin, int dx, int dy, int dw, int dh, int u, int v, int w, int h) {
		g.blit(RenderPipelines.GUI_TEXTURED, skin, dx, dy, (float) u, (float) v, dw, dh, w, h, 64, 64);
	}

	private static void limbSkin(GuiGraphicsExtractor g, Identifier skin, float sx, float sy, float[] e, int u, int v, int w, float k) {
		for (int i = 0; i < 12; i++) {
			float t = (i + 0.5F) / 12F;
			float cx = sx + (e[0] - sx) * t;
			float cy = sy + (e[1] - sy) * t;
			int dw = Math.round(w * k);
			part(g, skin, Math.round(cx - dw / 2F), Math.round(cy - k / 2F), dw, Math.max(2, Math.round(k) + 1), u, v + i, w, 1);
		}
	}

	private void drawEmotePreview(GuiGraphicsExtractor g, String id, int cx, int top) {
		g.fill(cx - 32, top, cx + 32, top + 48, 0xFF20242C);
		Identifier skin = null;
		boolean slim = false;
		try {
			net.minecraft.world.entity.player.PlayerSkin ps = this.minecraft.player != null
					? this.minecraft.player.getSkin()
					: net.minecraft.client.resources.DefaultPlayerSkin.get(this.minecraft.getUser().getProfileId());
			skin = ps.body().texturePath();
			slim = String.valueOf(ps.model()).toLowerCase(java.util.Locale.ROOT).contains("slim");
		} catch (RuntimeException ignored) {
		}
		if (skin == null) {
			return;
		}
		float k = 1.4F;
		float[] body = com.fireclient.mod.client.cosmetics.Emotes.previewSample(id, "body");
		float ox = body == null ? 0 : body[3] * k * com.fireclient.mod.client.cosmetics.geo.GeoModel.POS_X;
		float oy = body == null ? 0 : body[4] * k * com.fireclient.mod.client.cosmetics.geo.GeoModel.POS_Y;
		float bx = cx + ox;
		float by = top + 10 * k + oy;
		int aw = slim ? 3 : 4;

		for (int i = 0; i < 2; i++) {
			float sgn = i == 0 ? -1 : 1;
			float sx = bx + sgn * 2 * k;
			float sy = by + 12 * k;
			float[] e = limb(sx, sy, 12 * k, com.fireclient.mod.client.cosmetics.Emotes.previewSample(id, i == 0 ? "rightleg" : "leftleg"));
			limbSkin(g, skin, sx, sy, new float[] {e[0], Math.min(e[1], top + 47)}, i == 0 ? 4 : 20, i == 0 ? 20 : 52, 4, k);
		}

		part(g, skin, Math.round(bx - 4 * k), Math.round(by), Math.round(8 * k), Math.round(12 * k), 20, 20, 8, 12);

		for (int i = 0; i < 2; i++) {
			float sgn = i == 0 ? -1 : 1;
			float sx = bx + sgn * (4 + aw / 2F) * k;
			float sy = by;
			float[] e = limb(sx, sy, 12 * k, com.fireclient.mod.client.cosmetics.Emotes.previewSample(id, i == 0 ? "rightarm" : "leftarm"));
			limbSkin(g, skin, sx, sy, e, i == 0 ? 44 : 36, i == 0 ? 20 : 52, aw, k);
		}

		float[] head = com.fireclient.mod.client.cosmetics.Emotes.previewSample(id, "head");
		float hx = bx + (head == null ? 0 : head[2] * 0.1F);
		int hs = Math.round(8 * k);
		part(g, skin, Math.round(hx - 4 * k), Math.round(by - 8 * k), hs, hs, 8, 8, 8, 8);
		part(g, skin, Math.round(hx - 4 * k), Math.round(by - 8 * k), hs, hs, 40, 8, 8, 8);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.max(0, scroll + (scrollY < 0 ? 1 : -1));
		return true;
	}

	@Override
	public void onClose() {
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, parent);
	}
}
