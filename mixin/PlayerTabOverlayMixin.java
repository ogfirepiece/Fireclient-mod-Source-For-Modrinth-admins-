package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.cosmetics.Cosmetics;
import com.fireclient.mod.client.features.Features;
import com.fireclient.mod.client.ui.FireIcon;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void fireclient$icon(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		Component base = cir.getReturnValue();
		Component result = Features.hideNick(base);
		if (info != null && info.getProfile() != null && Cosmetics.usesFireClient(info.getProfile().id())) {
			net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			boolean self = mc.player != null && mc.player.getUUID().equals(info.getProfile().id());
			com.fireclient.mod.client.cosmetics.NameFx.Look look = com.fireclient.mod.client.cosmetics.NameFx.lookFor(info.getProfile().id(), self);
			if (look != null) {
				int rgb = com.fireclient.mod.client.cosmetics.NameFx.iconColor(look, result.getString().length());
				result = FireIcon.append(com.fireclient.mod.client.cosmetics.NameFx.apply(result, look), rgb);
			} else {
				result = FireIcon.append(result);
			}
		}
		if (result != base) {
			cir.setReturnValue(result);
		}
	}
}
