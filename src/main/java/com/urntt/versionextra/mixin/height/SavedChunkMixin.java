package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.SavedSections;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Saves and loads all sections of chunks. */
@Mixin(AnvilChunkLoader.class)
public abstract class SavedChunkMixin {
	@Redirect(method = "writeChunkToNBT", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/chunk/Chunk;getBlockStorageArray()[Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;"))
	private ExtendedBlockStorage[] versionextra$oldSections(final Chunk chunk) {
		return SavedSections.old(chunk.getBlockStorageArray());
	}

	@Redirect(method = "writeChunkToNBT", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/Chunk;getHeightMap()[I"))
	private int[] versionextra$oldHeights(final Chunk chunk) {
		return SavedSections.old(chunk.getHeightMap());
	}

	@Inject(method = "writeChunkToNBT", at = @At("RETURN"))
	private void versionextra$save(final Chunk chunk, final World world, final NBTTagCompound data, final CallbackInfo ci) {
		SavedSections.write(world, chunk, data);
	}

	@Inject(method = "readChunkFromNBT", at = @At("RETURN"))
	private void versionextra$load(final World world, final NBTTagCompound data, final CallbackInfoReturnable<Chunk> cir) {
		SavedSections.read(world, cir.getReturnValue(), data);
	}
}
