package com.fireclient.mod.client.hud;

import com.fireclient.mod.client.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;

public final class TabListAnimator {
	private static final float OPEN_SECONDS = 0.22F;

	private static final float SLIDE_PIXELS = 26.0F;

	private static final float START_SCALE = 0.9F;

	private static float progress;
	private static long lastNanos = System.nanoTime();

	private TabListAnimator() {
	}

	public static HudElement wrap(HudElement vanilla) {
		return (graphics, deltaTracker) -> {
			Minecraft mc = Minecraft.getInstance();

			long now = System.nanoTime();
			float dt = Math.min((now - lastNanos) / 1_000_000_000.0F, 0.1F);
			lastNanos = now;

			boolean open = mc.options.keyPlayerList.isDown();
			if (!ModConfig.get().animateTab || !open) {
				progress = 0.0F;
				vanilla.extractRenderState(graphics, deltaTracker);
				return;
			}

			progress = Math.min(1.0F, progress + dt / OPEN_SECONDS);
			float inverse = 1.0F - progress;
			float eased = 1.0F - inverse * inverse * inverse;

			float scale = START_SCALE + (1.0F - START_SCALE) * eased;
			float slide = -SLIDE_PIXELS * (1.0F - eased);
			float centerX = mc.getWindow().getGuiScaledWidth() / 2.0F;

			graphics.pose().pushMatrix();
			graphics.pose().translate(centerX, 0.0F);
			graphics.pose().scale(scale, scale);
			graphics.pose().translate(-centerX, slide);
			vanilla.extractRenderState(graphics, deltaTracker);
			graphics.pose().popMatrix();
		};
	}
}
