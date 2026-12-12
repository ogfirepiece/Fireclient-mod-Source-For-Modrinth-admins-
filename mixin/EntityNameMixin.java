package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.cosmetics.Cosmetics;
import com.fireclient.mod.client.features.Features;
import com.fireclient.mod.client.ui.FireIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityNameMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void fireclient$icon(CallbackInfoReturnable<Component> cir) {
		if (!((Object) this instanceof AbstractClientPlayer player)) {
			return;
		}
		Component base = cir.getReturnValue();
		Component result = base;
		if (player == Minecraft.getInstance().player) {
			result = Features.hideNick(result);
		}
		result = com.fireclient.mod.client.cosmetics.NameFx.decorate(player.getUUID(), player == Minecraft.getInstance().player, result);
		if (result != base) {
			cir.setReturnValue(result);
		}
	}
}
