package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.module.Modules;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
	@Inject(method = "setupFog", at = @At("RETURN"), require = 0)
	private void fireclient$noFog(CallbackInfoReturnable<FogData> cir) {
		FogData fog = cir.getReturnValue();
		if (fog != null && Modules.flag("nofog", false)) {
			fog.environmentalStart = 100000.0F;
			fog.environmentalEnd = 100001.0F;
		}
	}
}
