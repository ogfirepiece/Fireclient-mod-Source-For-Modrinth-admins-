package com.fireclient.mod.client.inventory;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

public final class InventoryMod {
	private static String query = "";

	private InventoryMod() {
	}

	public static boolean enabled() {
		return ModConfig.get().inventoryMod;
	}

	public static void onInit(Screen screen, int leftPos, int topPos) {
		if (!enabled()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		EditBox box = new EditBox(mc.font, leftPos, Math.max(2, topPos - 20), 120, 16, Component.literal("Search"));
		box.setMaxLength(30);
		box.setHint(Component.literal("Search items..."));
		box.setValue(query);
		box.setResponder(s -> query = s.toLowerCase(Locale.ROOT));
		FireUi.addWidget(screen, box);
	}

	public static boolean lockable(Slot slot) {
		return slot != null && slot.container instanceof Inventory;
	}

	public static boolean locked(Slot slot) {
		return enabled() && lockable(slot) && ModConfig.get().lockedSlots.contains(slot.getContainerSlot());
	}

	public static void toggle(Slot slot) {
		ModConfig cfg = ModConfig.get();
		Integer index = slot.getContainerSlot();
		if (!cfg.lockedSlots.remove(index)) {
			cfg.lockedSlots.add(index);
		}
		ModConfig.save();
	}

	public static void drawSlot(GuiGraphicsExtractor g, Slot slot) {
		if (!enabled()) {
			return;
		}
		int x = slot.x;
		int y = slot.y;
		if (locked(slot)) {
			g.fill(x, y, x + 16, y + 16, 0x70FF3030);
			g.outline(x, y, 16, 16, 0xFFFF5555);
		}
		if (!query.isEmpty() && slot.hasItem()
				&& !slot.getItem().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)) {
			g.fill(x, y, x + 16, y + 16, 0xB0000000);
		}
	}

	public static boolean blocksKey(Slot hovered, KeyEvent event) {
		if (!locked(hovered)) {
			return false;
		}
		var options = Minecraft.getInstance().options;
		if (options.keyDrop.matches(event) || options.keySwapOffhand.matches(event)) {
			return true;
		}
		for (KeyMapping hotbar : options.keyHotbarSlots) {
			if (hotbar.matches(event)) {
				return true;
			}
		}
		return false;
	}
}
