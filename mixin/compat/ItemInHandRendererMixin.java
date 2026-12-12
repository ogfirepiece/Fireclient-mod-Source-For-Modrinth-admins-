package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.overlay.HandGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(targets = "net.minecraft.client.renderer.ItemInHandRenderer")
public class ItemInHandRendererMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	@Final
	private EntityRenderDispatcher entityRenderDispatcher;

	@ModifyArgs(method = "applyItemArmTransform",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), require = 0)
	private static void fireclient$lowShield(Args args) {
		if (!Modules.flag("lowshield", false)) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		float x = args.get(0);
		HumanoidArm arm = x > 0.0F ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
		ItemStack stack = arm == mc.player.getMainArm() ? mc.player.getMainHandItem() : mc.player.getOffhandItem();
		if (stack.is(Items.SHIELD)) {
			args.set(1, (float) args.get(1) - ModConfig.get().lowShieldOffset);
		}
	}

	@Inject(method = "applyItemArmTransform", at = @At("TAIL"), require = 0)
	private static void fireclient$lowItems(PoseStack poseStack, HumanoidArm arm, float equip, CallbackInfo ci) {
		if (!Modules.flag("lowitems", false)) {
			return;
		}
		float f = Math.max(0.3F, Math.min(1.0F, ModConfig.get().lowItemsScale));
		poseStack.scale(f, f, f);
	}

	private void fireclient$glowShells(PoseStack poseStack, SubmitNodeCollector collector, HumanoidArm arm) {
		ModConfig c = ModConfig.get();
		AbstractClientPlayer player = this.minecraft.player;
		PlayerModel model = this.entityRenderDispatcher.getPlayerRenderer(player).getModel();
		ModelPart part = arm == HumanoidArm.LEFT ? model.leftArm : model.rightArm;
		part.resetPose();
		part.visible = true;
		part.zRot = arm == HumanoidArm.LEFT ? -0.1F : 0.1F;
		Identifier skin = player.getSkin().body().texturePath();

		float intensity = HandGlow.intensity(this.minecraft, c);
		int rgb = HandGlow.rgb(c);
		float size = c.handGlowSize / 100F;
		float px = part.x / 16F;
		float py = part.y / 16F;
		float pz = part.z / 16F;

		float[] grow = {0.06F, 0.14F, 0.24F};
		float[] alpha = {0.50F, 0.28F, 0.14F};
		for (int i = grow.length - 1; i >= 0; i--) {
			int a = Math.min(255, Math.round(255F * intensity * alpha[i]));
			if (a <= 0) {
				continue;
			}
			float s = 1F + grow[i] * size;
			poseStack.pushPose();
			poseStack.translate(px, py, pz);
			poseStack.scale(s, s, s);
			poseStack.translate(-px, -py, -pz);
			collector.submitModelPart(part, poseStack, RenderTypes.entityTranslucent(skin), 15728880,
					OverlayTexture.NO_OVERLAY, null, false, false, (a << 24) | rgb, null, 0);
			poseStack.popPose();
		}
	}

	@Inject(method = "renderPlayerArm", at = @At("TAIL"), require = 0)
	private void fireclient$handGlowEmpty(PoseStack poseStack, SubmitNodeCollector collector, int light,
			float inverseArmHeight, float attack, HumanoidArm arm, CallbackInfo ci) {
		if (!Modules.flag("handglow", false) || this.minecraft.player == null) {
			return;
		}
		boolean isMain = arm == this.minecraft.player.getMainArm();
		if (!isMain && ModConfig.get().handGlowOffhand != 1) {
			return;
		}
		fireclient$glowShells(poseStack, collector, arm);
	}

	@Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
	private void fireclient$handGlowItem(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand,
			float attack, ItemStack itemStack, float inverseArmHeight, PoseStack poseStack,
			SubmitNodeCollector collector, int lightCoords, CallbackInfo ci) {
		if (!Modules.flag("handglow", false) || player.isScoping() || player.isInvisible()
				|| itemStack.isEmpty() || itemStack.has(DataComponents.MAP_ID)) {
			return;
		}
		boolean isMainHand = hand == InteractionHand.MAIN_HAND;
		if (!isMainHand && ModConfig.get().handGlowOffhand != 1) {
			return;
		}
		HumanoidArm arm = isMainHand ? player.getMainArm() : player.getMainArm().getOpposite();
		boolean isRightArm = arm != HumanoidArm.LEFT;
		float invert = isRightArm ? 1.0F : -1.0F;
		float sqrtAttack = (float) Math.sqrt(attack);
		float xSwingPosition = -0.3F * (float) Math.sin(sqrtAttack * Math.PI);
		float ySwingPosition = 0.4F * (float) Math.sin(sqrtAttack * (Math.PI * 2.0));
		float zSwingPosition = -0.4F * (float) Math.sin(attack * Math.PI);

		poseStack.pushPose();
		poseStack.translate(invert * (xSwingPosition + 0.64000005F), ySwingPosition + -0.6F + inverseArmHeight * -0.6F,
				zSwingPosition + -0.71999997F);
		poseStack.mulPose(Axis.YP.rotationDegrees(invert * 45.0F));
		float zSwingRotation = (float) Math.sin(attack * attack * Math.PI);
		float ySwingRotation = (float) Math.sin(sqrtAttack * Math.PI);
		poseStack.mulPose(Axis.YP.rotationDegrees(invert * ySwingRotation * 70.0F));
		poseStack.mulPose(Axis.ZP.rotationDegrees(invert * zSwingRotation * -20.0F));
		poseStack.translate(invert * -1.0F, 3.6F, 3.5F);
		poseStack.mulPose(Axis.ZP.rotationDegrees(invert * 120.0F));
		poseStack.mulPose(Axis.XP.rotationDegrees(200.0F));
		poseStack.mulPose(Axis.YP.rotationDegrees(invert * -135.0F));
		poseStack.translate(invert * 5.6F, 0.0F, 0.0F);

		fireclient$glowShells(poseStack, collector, arm);
		poseStack.popPose();
	}
}
