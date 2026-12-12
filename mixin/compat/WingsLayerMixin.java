package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.cosmetics.FcState;
import com.fireclient.mod.client.cosmetics.FxData;
import com.fireclient.mod.client.cosmetics.Wings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class WingsLayerMixin {
	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At("TAIL"))
	private void fireclient$wings(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
							  CameraRenderState camera, CallbackInfo ci) {
		if (state instanceof FcState pf && pf.fireclient$getFx() != null && !com.fireclient.mod.client.pets.Pets.worldHookActive()) {
			try {
				com.fireclient.mod.client.pets.Pets.renderAttached(pf.fireclient$getFx().uuid, poseStack, collector);
			} catch (RuntimeException e) {
			}
		}
		if (state instanceof FcState fc && fc.fireclient$getFx() != null && (fc.fireclient$getFx().wing != null || fc.fireclient$getFx().hat != null)) {
			try {
				float body = FxData.readFloat(state, "bodyRot", 0.0F);
				int light = FxData.readInt(state, "lightCoords", 15728880);
				Wings.render(fc.fireclient$getFx(), body, light, poseStack, collector);
				com.fireclient.mod.client.cosmetics.Hats3d.render(fc.fireclient$getFx(), body, FxData.readFloat(state, "yRot", 0.0F),
						FxData.readFloat(state, "xRot", 0.0F), light, poseStack, collector);
			} catch (RuntimeException e) {
			}
		}
	}
}
