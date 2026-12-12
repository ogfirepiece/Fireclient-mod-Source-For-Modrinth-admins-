package com.fireclient.mod.client.shield;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.cosmetics.Cosmetics;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class ShieldStatus {
	public static final int GREEN = 0xFF55FF55;
	public static final int RED = 0xFFFF5555;

	public static final int OTHER_DISABLE_TICKS = 100;

	public static ItemOwner currentOwner;

	public static ItemDisplayContext currentContext;

	public static DataComponentMap lastComponents;

	private static final Map<Integer, Long> DISABLED_UNTIL = new HashMap<>();

	private ShieldStatus() {
	}

	public static DataComponentMap mark(DataComponentMap base, ItemStack stack) {
		Player player = holder(stack);
		if (player == null) {
			return base;
		}
		boolean status = ModConfig.get().shieldStatus;
		String skin = Cosmetics.shieldId(player);
		if (!status && skin == null) {
			return base;
		}
		DataComponentMap source = base != null ? base : DataComponentMap.EMPTY;
		DataComponentMap.Builder builder = DataComponentMap.builder().addAll(source);
		if (status) {
			builder.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, !isDisabled(player, stack));
		}
		if (skin != null) {
			builder.set(DataComponents.ITEM_NAME, Component.literal("fc:" + skin));
		}
		return builder.build();
	}

	private static Player holder(ItemStack stack) {
		if (currentContext != null) {
			String ctx = currentContext.name();
			if (ctx.equals("GUI") || ctx.equals("GROUND") || ctx.equals("FIXED") || ctx.equals("ON_SHELF")) {
				return null;
			}
		}
		if (currentOwner instanceof Player player) {
			return player;
		}
		if (currentOwner == null) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && currentContext != null && currentContext.name().startsWith("FIRST_PERSON")) {
				return mc.player;
			}
			if (mc.player != null && (stack == mc.player.getMainHandItem() || stack == mc.player.getOffhandItem())) {
				return mc.player;
			}
		}
		return null;
	}

	public static int color(int original) {
		if (!ModConfig.get().shieldStatus || lastComponents == null) {
			return original;
		}
		Boolean usable = lastComponents.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
		if (usable == null) {
			return original;
		}
		return usable ? GREEN : RED;
	}

	public static boolean isDisabled(Player player, ItemStack stack) {
		Minecraft mc = Minecraft.getInstance();
		if (player == mc.player) {
			return player.getCooldowns().isOnCooldown(stack);
		}
		Long until = DISABLED_UNTIL.get(player.getId());
		return until != null && mc.level != null && mc.level.getGameTime() < until;
	}

	public static void onShieldBreakSound(double x, double y, double z) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}
		Player best = null;
		double bestDistance = 4.0;
		for (Player player : mc.level.players()) {
			if (player == mc.player) {
				continue;
			}
			double distance = player.distanceToSqr(x, y, z);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = player;
			}
		}
		if (best != null) {
			DISABLED_UNTIL.put(best.getId(), mc.level.getGameTime() + OTHER_DISABLE_TICKS);
		}
	}
}
