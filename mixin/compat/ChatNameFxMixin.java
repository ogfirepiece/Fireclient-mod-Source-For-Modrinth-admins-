package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.cosmetics.ChatFx;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatNameFxMixin {
	@ModifyVariable(method = "addMessage",
			at = @At("HEAD"), argsOnly = true)
	private Component fireclient$names(Component message) {
		return ChatFx.decorate(com.fireclient.mod.client.features.ScreenshotChat.decorate(message));
	}
}
