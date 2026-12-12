package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.hud.DebugPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.DebugScreenOverlay")
public class DebugScreenOverlayMixin {
	@Inject(method = {"extractRenderState", "render"}, at = @At("HEAD"), cancellable = true, require = 0)
	private void fireclient$hideVanilla(CallbackInfo ci) {
		if (DebugPanel.active()) {
			ci.cancel();
		}
	}
}
