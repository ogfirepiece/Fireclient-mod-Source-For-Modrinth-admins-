package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.features.SkyPresets;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeProbe.class)
public class SkyAttributeMixin {
	@Inject(method = "getValue", at = @At("RETURN"), cancellable = true, require = 0)
	private void fireclient$sky(EnvironmentAttribute<?> attribute, float partial, CallbackInfoReturnable<Object> cir) {
		if (SkyPresets.active() == null || !(cir.getReturnValue() instanceof Integer color)) {
			return;
		}
		Object a = attribute;
		if (a == EnvironmentAttributes.SKY_COLOR) {
			cir.setReturnValue(SkyPresets.apply(color, 0.0F));
		} else if (a == EnvironmentAttributes.CLOUD_COLOR) {
			cir.setReturnValue(SkyPresets.apply(color, 0.45F));
		} else if (a == EnvironmentAttributes.FOG_COLOR) {
			// the horizon is fog, so tint it too or the sky only changes straight above
			cir.setReturnValue(SkyPresets.apply(color, 0.2F));
		}
	}
}
