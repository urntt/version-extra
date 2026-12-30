package com.urntt.versionextra.mixin.client.record;

import com.urntt.versionextra.client.ClientProxy;
import com.urntt.versionextra.client.assets.DiscMusic;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a jukebox wait for the music of one of the mod's discs, and play it with OptiFine, too. */
@Mixin(RenderGlobal.class)
public abstract class JukeboxMusicMixin {
	@Inject(method = "playRecord", at = @At("HEAD"), cancellable = true)
	private void versionextra$getMusic(final String record, final BlockPos pos, final CallbackInfo info) {
		if (ClientProxy.newerAssets().music().playsLater(record, pos)) {
			info.cancel();
		}
	}

	/** From HD U L5 on, OptiFine does not ask a disc for its sound, as Forge does. */
	@ModifyArg(method = "playRecord", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/audio/PositionedSoundRecord;create(Lnet/minecraft/util/ResourceLocation;FFF)"
					+ "Lnet/minecraft/client/audio/PositionedSoundRecord;"))
	private ResourceLocation versionextra$findSound(final ResourceLocation sound) {
		return DiscMusic.soundOf(sound);
	}
}
