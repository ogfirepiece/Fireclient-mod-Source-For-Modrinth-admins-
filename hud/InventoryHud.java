package com.fireclient.mod.client.hud;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

final class InventoryHud {
	private static final int CELL = 18;

	private InventoryHud() {
	}

	static HudLayout.Size size() {
		return new HudLayout.Size(9 * CELL + 4, 4 * CELL + 4 + 4);
	}

	static void draw(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg) {
		HudLayout.Size s = size();
		if (cfg.hudBackground) {
			g.fill(0, 0, s.w(), s.h(), FireUi.PANEL);
			g.fill(0, 0, s.w(), 2, FireUi.ACCENT);
		}
		if (mc.player == null) {
			return;
		}
		var inv = mc.player.getInventory();
		for (int row = 0; row < 4; row++) {
			for (int col = 0; col < 9; col++) {
				int slot = row < 3 ? 9 + row * 9 + col : col;
				int x = 2 + col * CELL;
				int y = 2 + row * CELL + (row == 3 ? 4 : 0);
				g.fill(x, y, x + CELL - 1, y + CELL - 1, 0x40000000);
				ItemStack stack = inv.getItem(slot);
				if (!stack.isEmpty()) {
					g.item(stack, x + 1, y + 1);
					g.itemDecorations(mc.font, stack, x + 1, y + 1);
				}
			}
		}
	}
}
