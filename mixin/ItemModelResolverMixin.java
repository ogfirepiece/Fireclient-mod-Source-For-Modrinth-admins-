package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.shield.ShieldStatus;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
	@Inject(method = "updateForTopItem", at = @At("HEAD"))
	private void fireclient$begin(ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext,
								  Level level, ItemOwner owner, int seed, CallbackInfo ci) {
		ShieldStatus.currentOwner = owner;
		ShieldStatus.currentContext = displayContext;
	}

	@Inject(method = "updateForTopItem", at = @At("RETURN"))
	private void fireclient$end(ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext,
								Level level, ItemOwner owner, int seed, CallbackInfo ci) {
		ShieldStatus.currentOwner = null;
		ShieldStatus.currentContext = null;
	}
}
