package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "net.minecraft.client.renderer.ScreenEffectRenderer")
public class ScreenEffectRendererMixin {
	@ModifyArg(method = {"renderFire", "submitFire"},
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1, require = 0)
	private static float fireclient$lowFire(float y) {
		return Modules.flag("lowfire", false) ? y - ModConfig.get().lowFireOffset : y;
	}
}
