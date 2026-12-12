package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.ZoomHandler;
import com.fireclient.mod.client.overlay.Project;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraFovMixin {
	@Inject(method = "getFov", at = @At("RETURN"), require = 0)
	private void fireclient$fov(CallbackInfoReturnable<Float> cir) {
		Project.renderedFov = cir.getReturnValue();
	}
}
