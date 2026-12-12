package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.cosmetics.FcState;
import com.fireclient.mod.client.cosmetics.FxData;
import com.fireclient.mod.client.cosmetics.NameFx;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarFxExtractMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void fireclient$fx(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		if (state instanceof FcState fc) {
			try {
				fc.fireclient$setFx(FxData.of(avatar));
			} catch (RuntimeException e) {
				fc.fireclient$setFx(null);
			}

			try {
				Object tag = FxData.readObject(state, "nameTag");
				if (tag instanceof Component c) {
					Minecraft mc = Minecraft.getInstance();
					boolean self = mc.player != null && avatar.getUUID().equals(mc.player.getUUID());
					Component d = c;
					if (self) {
						d = com.fireclient.mod.client.features.Features.hideNick(d);
					}
					if (!c.getString().contains("\ue000")) {
						d = NameFx.decorate(avatar.getUUID(), self, d);
					}
					if (d != c) {
						FxData.writeObject(state, "nameTag", d);
					}
				}
			} catch (RuntimeException ignored) {
			}
		}
	}
}
