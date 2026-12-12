package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.features.TntTimer;
import com.fireclient.mod.client.module.Modules;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.entity.Entity")
public class TntTimerMixin {
	@Inject(method = "shouldShowName", at = @At("RETURN"), cancellable = true, require = 0)
	private void fireclient$show(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && (Object) this instanceof PrimedTnt && Modules.flag("tnttimer", false)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "isCustomNameVisible", at = @At("RETURN"), cancellable = true, require = 0)
	private void fireclient$visible(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && (Object) this instanceof PrimedTnt && Modules.flag("tnttimer", false)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
	private void fireclient$name(CallbackInfoReturnable<Component> cir) {
		if ((Object) this instanceof PrimedTnt tnt && Modules.flag("tnttimer", false)) {
			cir.setReturnValue(TntTimer.label(tnt));
		}
	}
}
