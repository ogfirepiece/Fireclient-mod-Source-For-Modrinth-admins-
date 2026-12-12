package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.armor.HideArmor;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {
	@Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
	private void fireclient$hide(PoseStack poseStack, SubmitNodeCollector collector, ItemStack itemStack,
								 EquipmentSlot slot, int lightCoords, HumanoidRenderState state, CallbackInfo ci) {
		if (HideArmor.hidden(slot)) {
			ci.cancel();
		}
	}
}
