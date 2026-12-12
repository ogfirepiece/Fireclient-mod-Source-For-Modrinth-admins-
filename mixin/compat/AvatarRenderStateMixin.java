package com.fireclient.mod.client.mixin.compat;

import com.fireclient.mod.client.cosmetics.FcState;
import com.fireclient.mod.client.cosmetics.FxData;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public class AvatarRenderStateMixin implements FcState {
	@Unique
	private FxData fireclient$fx;

	@Override
	public FxData fireclient$getFx() {
		return this.fireclient$fx;
	}

	@Override
	public void fireclient$setFx(FxData fx) {
		this.fireclient$fx = fx;
	}
}
