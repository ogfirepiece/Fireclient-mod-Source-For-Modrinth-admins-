package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.physics.ItemPhysics;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
	private static final String EXTRACT = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V";
	private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

	@Inject(method = EXTRACT, at = @At("TAIL"))
	private void fireclient$extract(ItemEntity entity, ItemEntityRenderState state, float partialTicks, CallbackInfo ci) {
		if (ItemPhysics.enabled()) {
			ItemPhysics.update(entity, state);
		}
	}

	@Inject(method = SUBMIT, at = @At("HEAD"))
	private void fireclient$begin(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
								  CameraRenderState camera, CallbackInfo ci) {
		ItemPhysics.begin(state);
	}

	@Redirect(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
	private float fireclient$spin(float ageInTicks, float bobOffset) {
		return ItemPhysics.spin(ageInTicks, bobOffset);
	}

	@ModifyArg(method = SUBMIT,
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0),
			index = 1)
	private float fireclient$height(float y) {
		return ItemPhysics.height(y);
	}

	@Inject(method = SUBMIT,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount"))
	private void fireclient$rotate(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
								   CameraRenderState camera, CallbackInfo ci) {
		ItemPhysics.applyRotation(state, poseStack);
	}
}
