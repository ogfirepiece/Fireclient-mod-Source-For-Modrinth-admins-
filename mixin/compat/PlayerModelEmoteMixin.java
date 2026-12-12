package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.cosmetics.Emotes;
import com.fireclient.mod.client.cosmetics.FcState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public class PlayerModelEmoteMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void fireclient$emote(AvatarRenderState state, CallbackInfo ci) {
		if (state instanceof FcState fc && fc.fireclient$getFx() != null && fc.fireclient$getFx().emote != null) {
			try {
				Emotes.apply((PlayerModel) (Object) this, fc.fireclient$getFx());
			} catch (RuntimeException e) {
			}
		}
	}
}
