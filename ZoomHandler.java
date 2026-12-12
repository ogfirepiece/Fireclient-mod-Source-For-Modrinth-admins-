package com.fireclient.mod.client;

import com.fireclient.mod.client.config.ModConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class ZoomHandler {
	private static float factor = 1.0F;
	private static float target = 1.0F;
	private static float remembered = -1.0F;
	private static boolean held;
	private static int baseSlot = -1;
	private static long last = System.nanoTime();

	private ZoomHandler() {
	}

	public static volatile boolean bypass;

	public static boolean active() {
		return held || Math.abs(factor - 1.0F) > 0.002F || Math.abs(target - 1.0F) > 0.002F;
	}

	public static boolean zooming() {
		return held;
	}

	public static float factor() {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - last) / 1.0E9F);
		last = now;
		if (Math.abs(target - factor) > 0.0005F) {
			factor += (target - factor) * (1.0F - (float) Math.exp(-dt * 12.0F));
		} else {
			factor = target;
		}
		return factor;
	}

	public static void tick(Minecraft mc, KeyMapping zoomKey) {
		ModConfig cfg = ModConfig.get();
		boolean now = cfg.zoomEnabled && mc.player != null && zoomKey.isDown();
		if (now) {
			var inv = mc.player.getInventory();
			if (!held) {
				held = true;
				baseSlot = inv.getSelectedSlot();
				if (remembered <= 0.0F) {
					bypass = true;
					int baseFov;
					try {
						baseFov = mc.options.fov().get();
					} finally {
						bypass = false;
					}
					remembered = Mth.clamp(cfg.zoomFov / (float) Math.max(30, baseFov), 0.1F, 1.0F);
				}
				target = remembered;
			}
			int slot = inv.getSelectedSlot();
			if (slot != baseSlot) {
				int d = Math.floorMod(slot - baseSlot + 4, 9) - 4;
				target = Mth.clamp(target * (float) Math.pow(0.85, -d), 0.03F, 1.5F);
				remembered = target;
				inv.setSelectedSlot(baseSlot);
			}
		} else if (held) {
			held = false;
			target = 1.0F;
		}
	}
}
