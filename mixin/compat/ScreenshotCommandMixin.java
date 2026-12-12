package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.features.ScreenshotChat;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ScreenshotCommandMixin {
	@Inject(method = "sendCommand(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
	private void fireclient$shot1(String command, CallbackInfo ci) {
		if (ScreenshotChat.handle(command)) {
			ci.cancel();
		}
	}

	@Inject(method = "sendUnattendedCommand(Ljava/lang/String;Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true)
	private void fireclient$shot2(String command, net.minecraft.client.gui.screens.Screen screen, CallbackInfo ci) {
		if (ScreenshotChat.handle(command)) {
			ci.cancel();
		}
	}
}
