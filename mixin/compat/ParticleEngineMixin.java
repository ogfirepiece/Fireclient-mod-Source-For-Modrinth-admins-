package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.features.GlowFx;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {
	@Inject(method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
			at = @At("HEAD"), cancellable = true, require = 0)
	private void fireclient$filter(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz,
			CallbackInfoReturnable<Particle> cir) {
		if (GlowFx.hideParticle(options)) {
			cir.setReturnValue(null);
		}
	}
}
