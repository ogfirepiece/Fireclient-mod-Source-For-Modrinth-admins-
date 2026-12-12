package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.shield.ShieldStatus;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemStack;
import com.fireclient.mod.client.cosmetics.Cosmetics;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShieldSpecialRenderer.class)
public class ShieldSpecialRendererMixin {
	private static final String EXTRACT = "extractArgument(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/component/DataComponentMap;";
	private static final String SUBMIT = "submit(Lnet/minecraft/core/component/DataComponentMap;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V";

	@Inject(method = EXTRACT, at = @At("RETURN"), cancellable = true)
	private void fireclient$mark(ItemStack stack, CallbackInfoReturnable<DataComponentMap> cir) {
		try {
			cir.setReturnValue(ShieldStatus.mark(cir.getReturnValue(), stack));
		} catch (Throwable t) {
			// Shield Fix: whatever goes wrong with a cosmetic or status color, the plain shield is still drawn
		}
	}

	@Shadow
	@Final
	private ShieldModel model;

	@Inject(method = SUBMIT, at = @At("HEAD"), cancellable = true)
	private void fireclient$custom(DataComponentMap components, PoseStack poseStack, SubmitNodeCollector collector,
	                               int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor, CallbackInfo ci) {
		ShieldStatus.lastComponents = components;
		if (components == null) {
			return;
		}
		try {
			Component name = components.get(DataComponents.ITEM_NAME);
			if (name == null || !name.getString().startsWith("fc:")) {
				return;
			}
			Identifier texture = Cosmetics.texture(name.getString().substring(3));
			if (texture == null) {
				return;
			}

			int tint = ShieldStatus.color(-1);
			collector.submitModel(this.model, Unit.INSTANCE, poseStack, RenderTypes.entityCutout(texture),
					lightCoords, overlayCoords, tint, null, outlineColor, null);
			ci.cancel();
		} catch (Throwable t) {
			// Shield Fix: if the cosmetic shield cannot be drawn, fall back to the normal shield instead of nothing
		}
	}

	@ModifyArgs(method = SUBMIT,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel"))
	private void fireclient$color(Args args) {
		for (int i = 0; i < args.size(); i++) {
			Object value = args.get(i);
			if (value instanceof Integer n && n == -1) {
				args.set(i, ShieldStatus.color(-1));
				return;
			}
		}
	}
}
