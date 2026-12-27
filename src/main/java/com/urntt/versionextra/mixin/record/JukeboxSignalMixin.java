package com.urntt.versionextra.mixin.record;

import com.urntt.versionextra.record.ItemMusicDisc;
import net.minecraft.block.BlockJukebox;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What comparators read from jukeboxes with the mod's discs. 1.8.9 takes it from the ids of the items, which it numbered in this order. */
@Mixin(BlockJukebox.class)
public abstract class JukeboxSignalMixin {
	@Inject(method = "getComparatorInputOverride", at = @At("RETURN"), cancellable = true)
	private void versionextra$readDisc(final World world, final BlockPos pos, final CallbackInfoReturnable<Integer> cir) {
		TileEntity jukebox = world.getTileEntity(pos);
		if (jukebox instanceof BlockJukebox.TileEntityJukebox) {
			cir.setReturnValue(ItemMusicDisc.signalOf(((BlockJukebox.TileEntityJukebox) jukebox).getRecord(), cir.getReturnValue()));
		}
	}
}
