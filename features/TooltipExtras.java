package com.fireclient.mod.client.features;

import com.fireclient.mod.client.module.Modules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TooltipExtras {
	private static final int MAX_LINES = 14;

	private TooltipExtras() {
	}

	public static void apply(ItemStack stack, boolean advanced, List<Component> lines) {
		if (stack == null || stack.isEmpty() || lines == null) {
			return;
		}
		try {
			if (Modules.flag("tooltips", false) && !advanced) {
				if (stack.isDamageableItem()) {
					int max = stack.getMaxDamage();
					lines.add(Component.literal("Durability: " + (max - stack.getDamageValue()) + " / " + max).withStyle(ChatFormatting.GRAY));
				}
				lines.add(Component.literal(String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()))).withStyle(ChatFormatting.DARK_GRAY));
			}
			if (Modules.flag("shulkertooltips", false)) {
				java.util.List<ItemStack> peek = ShulkerPeek.contentsOf(stack);
				if (peek != null) {
					if (ShulkerPeek.peeking(stack)) {
						return;
					}
					boolean any = false;
					for (ItemStack s : peek) {
						if (!s.isEmpty()) {
							any = true;
							break;
						}
					}
					if (any) {
						lines.add(Component.literal("Hold Shift to open").withStyle(ChatFormatting.GOLD));
					}
				}
			}
		} catch (RuntimeException ignored) {
		}
	}

	private static boolean hasAny(ItemContainerContents contents) {
		NonNullList<ItemStack> items = NonNullList.withSize(256, ItemStack.EMPTY);
		try {
			contents.copyInto(items);
		} catch (RuntimeException e) {
			return false;
		}
		for (ItemStack s : items) {
			if (!s.isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static void contents(ItemContainerContents contents, List<Component> lines) {
		NonNullList<ItemStack> items = NonNullList.withSize(256, ItemStack.EMPTY);
		try {
			contents.copyInto(items);
		} catch (RuntimeException e) {
			return;
		}
		Map<String, Integer> totals = new LinkedHashMap<>();
		int slots = 0;
		for (ItemStack s : items) {
			if (s.isEmpty()) {
				continue;
			}
			slots++;
			totals.merge(s.getHoverName().getString(), s.getCount(), Integer::sum);
		}
		if (slots == 0) {
			return;
		}
		lines.add(Component.literal("Contents (" + slots + "/27 slots):").withStyle(ChatFormatting.GOLD));
		int shown = 0;
		for (Map.Entry<String, Integer> e : totals.entrySet()) {
			if (shown++ >= MAX_LINES) {
				lines.add(Component.literal("  ... and " + (totals.size() - MAX_LINES) + " more").withStyle(ChatFormatting.GRAY));
				break;
			}
			lines.add(Component.literal("  " + e.getValue() + "x " + e.getKey()).withStyle(ChatFormatting.GRAY));
		}
	}
}
