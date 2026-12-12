package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.shield.ShieldStatus;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handleSoundEvent", at = @At("HEAD"))
	private void fireclient$sound(ClientboundSoundPacket packet, CallbackInfo ci) {
		if (!ModConfig.get().shieldStatus) {
			return;
		}
		if (String.valueOf(packet.getSound()).contains("item.shield.break")) {
			ShieldStatus.onShieldBreakSound(packet.getX(), packet.getY(), packet.getZ());
		}
	}
}
