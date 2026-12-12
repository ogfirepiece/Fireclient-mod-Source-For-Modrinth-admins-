package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.ZoomHandler;
import com.fireclient.mod.client.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OptionInstance.class)
public class OptionInstanceMixin {
	@Inject(method = "get", at = @At("RETURN"), cancellable = true, require = 0)
	private void fireclient$get(CallbackInfoReturnable<Object> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.options == null) {
			return;
		}
		Object self = this;
		if (self == mc.options.gamma()) {
			if (Modules.flag("brightness", false)) {
				cir.setReturnValue(16.0D);
			}
		} else if (self == mc.options.fov() && !ZoomHandler.bypass && ZoomHandler.active()) {
			Object v = cir.getReturnValue();
			if (v instanceof Integer i) {
				cir.setReturnValue(Math.max(1, Math.round(i * ZoomHandler.factor())));
			}
		}
	}
}
