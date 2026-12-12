package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.screen.FireTitleScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.minecraft.client.Minecraft")
public class TitleSwapMinecraftMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
	private Screen fireclient$title(Screen screen) {
		if (screen != null && screen.getClass() == TitleScreen.class && ModConfig.get().customTitle) {
			return new FireTitleScreen();
		}
		return screen;
	}
}
