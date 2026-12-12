package com.fireclient.mod.client.screen;

import com.fireclient.mod.client.ui.PartnerServers;
import com.fireclient.mod.client.ui.PartnerServers.Partner;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class PartnerServersScreen extends Screen {
	private static final int ROW_H = 40;

	private final Screen parent;
	private int selected = 0;
	private String status = "";
	private Button joinButton;

	public PartnerServersScreen(Screen parent) {
		super(Component.literal("Partner Servers"));
		this.parent = parent;
	}

	private int listW() {
		return Math.min(this.width - 24, 320);
	}

	private int listLeft() {
		return (this.width - listW()) / 2;
	}

	private int listTop() {
		return 62;
	}

	private int listBottom() {
		return this.height - 54;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int by = this.height - 44;
		joinButton = Button.builder(Component.literal("Join Server"), b -> joinSelected())
				.bounds(cx - 154, by, 100, 20).build();
		this.addRenderableWidget(joinButton);
		this.addRenderableWidget(Button.builder(Component.literal("Copy IP"), b -> copySelected())
				.bounds(cx - 50, by, 100, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> this.onClose())
				.bounds(cx + 54, by, 100, 20).build());
	}

	private Partner current() {
		return selected >= 0 && selected < PartnerServers.LIST.size() ? PartnerServers.LIST.get(selected) : null;
	}

	private void copySelected() {
		Partner p = current();
		if (p != null) {
			this.minecraft.keyboardHandler.setClipboard(p.ip());
			status = "Copied " + p.ip();
		}
	}

	private void joinSelected() {
		Partner p = current();
		if (p == null) {
			return;
		}
		if (!PartnerServers.join(this, p)) {
			this.minecraft.keyboardHandler.setClipboard(p.ip());
			status = "Could not join automatically. IP copied: use Direct Connection.";
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		int left = listLeft();
		for (int i = 0; i < PartnerServers.LIST.size(); i++) {
			int top = listTop() + 6 + i * (ROW_H + 4);
			if (event.x() >= left + 4 && event.x() < left + listW() - 4 && event.y() >= top && event.y() < top + ROW_H) {
				selected = i;
				if (doubleClick) {
					joinSelected();
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		int cx = this.width / 2;
		String title = "Partner Servers";
		g.text(this.font, title, cx - this.font.width(title) / 2, 24, 0xFFFFFFFF, true);

		int left = listLeft();
		int w = listW();
		g.fill(left, listTop(), left + w, listBottom(), 0x80000000);
		g.outline(left, listTop(), w, listBottom() - listTop(), 0xFF000000);

		for (int i = 0; i < PartnerServers.LIST.size(); i++) {
			Partner p = PartnerServers.LIST.get(i);
			int top = listTop() + 6 + i * (ROW_H + 4);
			boolean sel = i == selected;
			boolean hover = mouseX >= left + 4 && mouseX < left + w - 4 && mouseY >= top && mouseY < top + ROW_H;
			if (sel || hover) {
				g.fill(left + 4, top, left + w - 4, top + ROW_H, sel ? 0x60FFFFFF : 0x30FFFFFF);
			}
			if (sel) {
				g.outline(left + 4, top, w - 8, ROW_H, 0xFFFFFFFF);
			}
			g.text(this.font, p.name(), left + 12, top + 7, 0xFFFFFFFF, false);
			g.text(this.font, p.ip(), left + 12, top + 19, 0xFFAAAAAA, false);
			g.text(this.font, p.description(), left + 12, top + 29, 0xFF808080, false);
		}

		if (!status.isEmpty()) {
			g.text(this.font, status, cx - this.font.width(status) / 2, listBottom() + 6, 0xFFAAAAAA, false);
		}
	}

	@Override
	public void onClose() {
		com.fireclient.mod.client.ScreenNav.set(this.minecraft, this.parent);
	}
}
