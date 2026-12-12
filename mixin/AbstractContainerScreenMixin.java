package com.fireclient.mod.client.mixin;

import com.fireclient.mod.client.features.ShulkerPeek;
import com.fireclient.mod.client.inventory.InventoryMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Shadow
	protected int leftPos;
	@Shadow
	protected int topPos;
	@Shadow
	protected Slot hoveredSlot;

	@Inject(method = "init", at = @At("TAIL"))
	private void fireclient$init(CallbackInfo ci) {
		InventoryMod.onInit((Screen) (Object) this, this.leftPos, this.topPos);
	}

	@Inject(method = "extractSlot", at = @At("TAIL"))
	private void fireclient$slot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		InventoryMod.drawSlot(graphics, slot);
		ShulkerPeek.hovered = this.hoveredSlot;
		ShulkerPeek.slotX = this.leftPos + (this.hoveredSlot == null ? 0 : this.hoveredSlot.x);
		ShulkerPeek.slotY = this.topPos + (this.hoveredSlot == null ? 0 : this.hoveredSlot.y);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void fireclient$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (!InventoryMod.enabled() || !InventoryMod.lockable(this.hoveredSlot)) {
			return;
		}
		if (event.button() == com.fireclient.mod.client.Keys.mouseMiddle()) {
			InventoryMod.toggle(this.hoveredSlot);
			cir.setReturnValue(true);
		} else if (InventoryMod.locked(this.hoveredSlot)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
	private void fireclient$key(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (InventoryMod.blocksKey(this.hoveredSlot, event)) {
			cir.setReturnValue(true);
		}
	}
}
