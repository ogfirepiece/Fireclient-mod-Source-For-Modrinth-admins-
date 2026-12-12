package com.fireclient.mod.client.ui;

import com.fireclient.mod.FireClientMod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class FireIcon {
	private static final Style STYLE = Style.EMPTY
			.withFont(new FontDescription.Resource(FireClientMod.id("icons")))
			.withColor(0xFFFFFF);

	private FireIcon() {
	}

	public static MutableComponent glyph() {
		return Component.literal("\ue000").withStyle(STYLE);
	}

	public static Component append(Component name, int rgb) {
		if (!com.fireclient.mod.client.module.Modules.flag("nametags", true)) {
			return name;
		}
		Style tinted = Style.EMPTY.withFont(new FontDescription.Resource(FireClientMod.id("icons"))).withColor(rgb & 0xFFFFFF);
		return Component.empty().append(name).append(Component.literal(" ")).append(Component.literal("\ue000").withStyle(tinted));
	}

	public static Component append(Component name) {
		if (!com.fireclient.mod.client.module.Modules.flag("nametags", true)) {
			return name;
		}
		return Component.empty().append(name).append(Component.literal(" ")).append(glyph());
	}
}
