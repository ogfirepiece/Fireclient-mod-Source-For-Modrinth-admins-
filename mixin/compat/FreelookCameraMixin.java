package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.features.Freelook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Camera.class)
public class FreelookCameraMixin {
	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private float fireclient$yaw(float yRot) {
		return Freelook.active() ? Freelook.yaw() : yRot;
	}

	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
	private float fireclient$pitch(float xRot) {
		return Freelook.active() ? Freelook.pitch() : xRot;
	}
}
