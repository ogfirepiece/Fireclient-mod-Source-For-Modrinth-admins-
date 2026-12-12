package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.hud.HudLayout;
import com.fireclient.mod.client.ui.FireUi;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public class HudEditorScreen extends Screen {
	private static boolean open;
	private static final int SNAP = 4;

	private final Screen parent;
	private static final int HANDLE = 8;

	private HudElementType dragging;
	private HudElementType resizing;
	private double offX;
	private double offY;
	private int guideX = -1;
	private int guideY = -1;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("FireClient HUD Editor"));
		this.parent = parent;
	}

	public static boolean isOpen() {
		return open;
	}

	@Override
	protected void init() {
		open = true;
		int cx = this.width / 2;
		this.addRenderableWidget(Button.builder(Component.literal("Reset layout"), b -> {
			ModConfig cfg = ModConfig.get();
			for (HudElementType t : HudElementType.values()) {
				cfg.el(t).reset(t);
			}
			ModConfig.save();
		}).bounds(cx - 104, this.height - 28, 100, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
				.bounds(cx + 4, this.height - 28, 100, 20).build());
	}

	@Override
	public void removed() {
		open = false;
		ModConfig.save();
		super.removed();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x55000000);
		g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x18FFFFFF);
		g.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x18FFFFFF);
	}

	private boolean onHandle(HudLayout.Rect r, double mx, double my) {
		return mx >= r.x() + r.w() - HANDLE + 2 && mx <= r.x() + r.w() + 4 && my >= r.y() + r.h() - HANDLE + 2 && my <= r.y() + r.h() + 4;
	}

	private HudElementType handleAt(double mx, double my) {
		ModConfig cfg = ModConfig.get();
		List<HudElementType> act = HudLayout.active(cfg);
		for (int i = act.size() - 1; i >= 0; i--) {
			if (onHandle(HudLayout.bounds(act.get(i), this.minecraft, cfg), mx, my)) {
				return act.get(i);
			}
		}
		return null;
	}

	private HudElementType topAt(double mx, double my) {
		ModConfig cfg = ModConfig.get();
		List<HudElementType> act = HudLayout.active(cfg);
		for (int i = act.size() - 1; i >= 0; i--) {
			if (HudLayout.bounds(act.get(i), this.minecraft, cfg).contains(mx, my)) {
				return act.get(i);
			}
		}
		return null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		ModConfig cfg = ModConfig.get();
		HudLayout.update(this.minecraft);

		HudElementType hover = resizing != null ? resizing : dragging != null ? dragging : topAt(mouseX, mouseY);
		for (HudElementType t : HudLayout.active(cfg)) {
			HudLayout.draw(g, this.minecraft, cfg, t, true);
			HudLayout.Rect r = HudLayout.bounds(t, this.minecraft, cfg);
			g.outline(r.x() - 1, r.y() - 1, r.w() + 2, r.h() + 2, t == hover ? FireUi.ACCENT : 0x80FFFFFF);

			g.fill(r.x() + r.w() - HANDLE + 4, r.y() + r.h() - HANDLE + 4, r.x() + r.w() + 3, r.y() + r.h() + 3,
					t == resizing || onHandle(r, mouseX, mouseY) ? 0xFFFFFFFF : FireUi.ACCENT);
			if (t == hover) {
				String label = t.displayName + "  " + Math.round(cfg.el(t).scale * 100) + "%";
				int ly = r.y() - 11 < 0 ? r.y() + r.h() + 3 : r.y() - 11;
				g.fill(r.x() - 1, ly - 1, r.x() + this.font.width(label) + 3, ly + 10, 0xC0000000);
				g.text(this.font, label, r.x() + 1, ly, FireUi.TEXT, false);
			}
		}

		if (dragging != null) {
			if (guideX >= 0) {
				g.fill(guideX, 0, guideX + 1, this.height, 0xAAFF6A1A);
			}
			if (guideY >= 0) {
				g.fill(0, guideY, this.width, guideY + 1, 0xAAFF6A1A);
			}
		}

		String hint = "Drag to move  |  Drag the orange corner or scroll to resize  |  Left Shift / Esc to go back";
		int hw = this.font.width(hint);
		g.fill((this.width - hw) / 2 - 6, 6, (this.width + hw) / 2 + 6, 20, 0xA0000000);
		g.fill((this.width - hw) / 2 - 6, 6, (this.width - hw) / 2 - 4, 20, FireUi.ACCENT);
		g.text(this.font, hint, (this.width - hw) / 2, 10, FireUi.TEXT, false);

		if (HudLayout.active(cfg).isEmpty()) {
			String none = "No HUD elements are on. Turn some on in the settings.";
			g.text(this.font, none, (this.width - this.font.width(none)) / 2, this.height / 2, FireUi.MUTED, false);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		HudElementType corner = handleAt(event.x(), event.y());
		if (corner != null) {
			resizing = corner;
			return true;
		}
		HudElementType hit = topAt(event.x(), event.y());
		if (hit != null) {
			HudLayout.Rect r = HudLayout.bounds(hit, this.minecraft, ModConfig.get());
			dragging = hit;
			offX = event.x() - r.x();
			offY = event.y() - r.y();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (resizing != null) {
			ModConfig cfg = ModConfig.get();
			HudLayout.Rect r = HudLayout.bounds(resizing, this.minecraft, cfg);
			int baseW = Math.max(1, HudLayout.size(resizing, this.minecraft).w());
			float scale = (float) ((event.x() - r.x()) / baseW);
			cfg.el(resizing).scale = Math.max(0.5F, Math.min(2.5F, Math.round(scale * 20.0F) / 20.0F));
			return true;
		}
		if (dragging == null) {
			return super.mouseDragged(event, dragX, dragY);
		}
		ModConfig cfg = ModConfig.get();
		HudLayout.Rect r = HudLayout.bounds(dragging, this.minecraft, cfg);
		int maxX = Math.max(0, this.width - r.w());
		int maxY = Math.max(0, this.height - r.h());
		int nx = (int) Math.max(0, Math.min(maxX, Math.round(event.x() - offX)));
		int ny = (int) Math.max(0, Math.min(maxY, Math.round(event.y() - offY)));

		guideX = -1;
		guideY = -1;
		int[] xs = {0, maxX / 2, maxX};
		int[] gx = {0, this.width / 2, this.width - 1};
		for (int i = 0; i < xs.length; i++) {
			if (Math.abs(nx - xs[i]) <= SNAP) {
				nx = xs[i];
				guideX = gx[i];
				break;
			}
		}
		int[] ys = {0, maxY / 2, maxY};
		int[] gy = {0, this.height / 2, this.height - 1};
		for (int i = 0; i < ys.length; i++) {
			if (Math.abs(ny - ys[i]) <= SNAP) {
				ny = ys[i];
				guideY = gy[i];
				break;
			}
		}

		ModConfig.ElementCfg e = cfg.el(dragging);
		e.x = nx / (float) this.width;
		e.y = ny / (float) this.height;
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (resizing != null) {
			resizing = null;
			ModConfig.save();
			return true;
		}
		if (dragging != null) {
			dragging = null;
			guideX = -1;
			guideY = -1;
			ModConfig.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		HudElementType hit = dragging != null ? dragging : topAt(mouseX, mouseY);
		if (hit != null) {
			ModConfig.ElementCfg e = ModConfig.get().el(hit);
			e.scale = Math.max(0.5F, Math.min(2.5F, e.scale + (float) scrollY * 0.1F));
			ModConfig.save();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == com.fireclient.mod.client.Keys.leftShift()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		ModConfig.save();
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, this.parent);
	}
}
