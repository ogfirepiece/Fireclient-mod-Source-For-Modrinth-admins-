package com.fireclient.mod.client.hud;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.features.Overlays;
import com.fireclient.mod.client.screen.HudEditorScreen;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudRenderer {
	private HudRenderer() {
	}

	public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		ModConfig cfg = ModConfig.get();
		if (mc.player == null) {
			return;
		}
		Overlays.render(graphics, mc);
		if (!(mc.screen instanceof com.fireclient.mod.client.screen.FireScreen)) {
			com.fireclient.mod.client.phone.PhoneUi.hud(mc, graphics);
		}
		com.fireclient.mod.client.phone.PhoneHud.render(graphics, mc);
		com.fireclient.mod.client.phone.CameraApp.renderHud(graphics, mc);
		if (!HudEditorScreen.isOpen()) {
			DebugPanel.render(graphics, mc);
		}
		if (!HudEditorScreen.isOpen() && !DebugPanel.hidingHud()) {
			com.fireclient.mod.client.overlay.WorldOverlays.render(graphics, mc);
			com.fireclient.mod.client.features.ContainerPeek.renderWorld(graphics, mc);
			com.fireclient.mod.client.spotify.SpotifyFx.render(graphics, mc);
			com.fireclient.mod.client.overlay.HatSky.render(graphics, mc);
		}
		if (!cfg.hudEnabled || HudEditorScreen.isOpen() || DebugPanel.hidingHud()) {
			return;
		}

		HudLayout.update(mc);
		for (HudElementType type : HudLayout.active(cfg)) {
			if (type != HudElementType.DEBUG) {
				HudLayout.draw(graphics, mc, cfg, type, false);
			}
		}
	}
}
