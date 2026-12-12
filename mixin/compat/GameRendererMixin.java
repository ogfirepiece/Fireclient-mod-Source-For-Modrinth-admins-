package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.phone.VideoFeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs right after the 3D world has been drawn and before any menu / HUD is drawn on top, which is the moment
 * the video call camera takes its picture. That way inventories, chat and the phone never show up in the picture
 * and the camera does not stop when you open them. If this hook does not fire (other Minecraft version) the camera
 * falls back to taking pictures from the client tick, only while no menu is open.
 */
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer")
public class GameRendererMixin {
	@Inject(method = "renderLevel", at = @At("TAIL"), require = 0)
	private void fireclient$afterWorld(CallbackInfo ci) {
		VideoFeed.onWorldRendered();
		com.fireclient.mod.client.phone.CameraApp.onWorldRendered();
	}
}
