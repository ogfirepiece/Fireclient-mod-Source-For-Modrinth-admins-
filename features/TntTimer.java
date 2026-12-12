package com.fireclient.mod.client.features;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.PrimedTnt;

import java.util.Locale;

public final class TntTimer {
	private TntTimer() {
	}

	public static Component label(PrimedTnt tnt) {
		int fuse = Math.max(0, tnt.getFuse());
		ChatFormatting color = fuse > 40 ? ChatFormatting.GREEN : fuse > 20 ? ChatFormatting.YELLOW : ChatFormatting.RED;
		return Component.literal(String.format(Locale.ROOT, "%.1fs", fuse / 20.0)).withStyle(color).withStyle(ChatFormatting.BOLD);
	}
}
