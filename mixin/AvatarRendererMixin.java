package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.cosmetics.Cosmetics;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void fireclient$cape(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		Identifier cape = Cosmetics.capeFor(avatar.getUUID());
		if (cape == null || state.skin == null) {
			return;
		}
		PlayerSkin s = state.skin;
		ClientAsset.ResourceTexture tex = new ClientAsset.ResourceTexture(cape, cape);
		state.skin = new PlayerSkin(s.body(), tex, s.elytra(), s.model(), s.secure());
		state.showCape = true;
	}
}
