package com.urntt.versionextra.mixin.client.record;

import com.urntt.versionextra.client.ClientProxy;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a jukebox wait for the music of one of the mod's discs. */
@Mixin(RenderGlobal.class)
public abstract class JukeboxMusicMixin {
	@Inject(method = "playRecord", at = @At("HEAD"), cancellable = true)
	private void versionextra$getMusic(final String record, final BlockPos pos, final CallbackInfo info) {
		if (ClientProxy.newerAssets().music().playsLater(record, pos)) {
			info.cancel();
		}
	}
}
