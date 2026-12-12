package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.features.GlowFx;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityGlowMixin {
	@Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true, require = 0)
	private void fireclient$glow(CallbackInfoReturnable<Boolean> cir) {
		if (GlowFx.glows((Entity) (Object) this)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getTeamColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void fireclient$glowColor(CallbackInfoReturnable<Integer> cir) {
		Entity self = (Entity) (Object) this;
		if (GlowFx.glows(self)) {
			int c = GlowFx.color(self);
			if (c >= 0) {
				cir.setReturnValue(c);
			}
		}
	}
}
