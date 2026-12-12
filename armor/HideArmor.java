package com.fireclient.mod.client.armor;

import com.fireclient.mod.client.config.ModConfig;
import net.minecraft.world.entity.EquipmentSlot;

public final class HideArmor {
	private HideArmor() {
	}

	public static boolean hidden(EquipmentSlot slot) {
		ModConfig cfg = ModConfig.get();
		return switch (slot) {
			case HEAD -> cfg.hideHelmet;
			case CHEST -> cfg.hideChest;
			case LEGS -> cfg.hideLegs;
			case FEET -> cfg.hideBoots;
			default -> false;
		};
	}
}
