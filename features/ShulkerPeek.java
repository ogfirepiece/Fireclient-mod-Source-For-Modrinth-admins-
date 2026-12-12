package com.fireclient.mod.client.features;

import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

public final class ShulkerPeek {
	public static Slot hovered;
	public static int slotX;
	public static int slotY;

	private static long openedAt;
	private static long lastSeen;
	private static Object lastKey;

	private ShulkerPeek() {
	}

	public static List<ItemStack> contentsOf(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return null;
		}
		try {
			ItemContainerContents c = stack.get(DataComponents.CONTAINER);
			if (c != null) {
				NonNullList<ItemStack> items = NonNullList.withSize(256, ItemStack.EMPTY);
				c.copyInto(items);
				return new ArrayList<>(items.subList(0, 27));
			}
			Object bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
			if (bundle != null) {
				return bundleItems(bundle);
			}
			if (stack.is(Items.ENDER_CHEST)) {
				return ContainerPeek.ender();
			}
		} catch (RuntimeException ignored) {
		}
		return null;
	}

	private static List<ItemStack> bundleItems(Object bundle) {
		return Refl.items(bundle, ItemStack.class, "itemCopyStream", "items");
	}

	public static boolean peeking(ItemStack stack) {
		return Modules.flag("shulkertooltips", false) && Minecraft.getInstance().hasShiftDown() && contentsOf(stack) != null;
	}

	public static void render(GuiGraphicsExtractor g, int screenW, int screenH) {
		if (hovered == null || !hovered.hasItem()) {
			return;
		}
		ItemStack stack = hovered.getItem();
		if (!peeking(stack)) {
			return;
		}
		try {
			List<ItemStack> items = contentsOf(stack);
			int[] size = gridSize(items);
			int x = slotX + 22;
			if (x + size[0] > screenW - 2) {
				x = slotX - size[0] - 6;
			}
			x = Math.max(2, x);
			int y = Math.max(2, Math.min(slotY - 6, screenH - size[1] - 2));
			grid(g, stack.getHoverName().getString(), items, x, y, stack);
		} catch (RuntimeException ignored) {
		}
	}

	public static int[] gridSize(List<ItemStack> items) {
		int cols = Math.max(1, Math.min(9, items.size()));
		int rows = Math.max(1, Math.min(6, (items.size() + 8) / 9));
		return new int[] {cols * 18 + 12, 16 + rows * 18 + 8};
	}

	public static void grid(GuiGraphicsExtractor g, String title, List<ItemStack> items, int x, int y, Object key) {
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		long now = System.currentTimeMillis();
		if (now - lastSeen > 120L || lastKey == null || !lastKey.equals(key) && lastKey != key) {
			openedAt = now;
		}
		lastSeen = now;
		lastKey = key;

		int cols = Math.max(1, Math.min(9, items.size()));
		int rows = Math.max(1, Math.min(6, (items.size() + 8) / 9));
		int cell = 18;
		int w = cols * cell + 12;
		int top = 16;
		int h = top + rows * cell + 8;

		float t = Math.min(1.0F, (now - openedAt) / 170.0F);
		float e = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
		int vis = Math.max(2, Math.round(h * e));

		g.enableScissor(x - 2, y - 2, x + w + 2, y + vis);
		g.fill(x, y, x + w, y + h, 0xF0120A02);
		g.fill(x, y, x + w, y + 2, FireUi.ACCENT);
		g.outline(x, y, w, h, 0xFF5A2E10);
		g.text(font, title, x + 6, y + 5, FireUi.ACCENT_SOFT, true);
		for (int r = 0; r < rows; r++) {
			for (int c = 0; c < cols; c++) {
				int sx = x + 6 + c * cell;
				int sy = y + top + r * cell;
				g.fill(sx, sy, sx + 17, sy + 17, 0xFF2A2018);
				g.fill(sx + 1, sy + 1, sx + 16, sy + 16, 0xFF1A130C);
				int index = r * cols + c;
				ItemStack s = index < items.size() ? items.get(index) : ItemStack.EMPTY;
				if (!s.isEmpty()) {
					FireUi.item(g, font, s, sx + 1, sy + 1);
					g.itemDecorations(font, s, sx + 1, sy + 1);
				}
			}
		}
		g.disableScissor();
	}
}
