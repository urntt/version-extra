package com.urntt.versionextra.mixin.client.translated;

import com.urntt.versionextra.client.translated.RealContent;
import net.minecraft.network.play.server.S28PacketEffect;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets a block of the mod that somebody else breaks sound and splinter as itself, not as what ViaVersion makes of it. */
@Mixin(S28PacketEffect.class)
public abstract class ReceivedBreakMixin {
	@Shadow
	private int soundType;
	@Shadow
	private BlockPos soundPos;

	@Inject(method = "getSoundData", at = @At("RETURN"), cancellable = true)
	private void versionextra$breakOriginal(final CallbackInfoReturnable<Integer> info) {
		info.setReturnValue(RealContent.dataOfEvent(this.soundType, this.soundPos, info.getReturnValueI()));
	}
}
