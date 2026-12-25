package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockMushroom;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets lily pads and mushrooms stay at all heights. */
@Mixin({BlockLilyPad.class, BlockMushroom.class})
public abstract class PlantsMixin {
	@Redirect(method = "canBlockStay", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$isInside(final BlockPos place, final World world, final BlockPos pos, final IBlockState state) {
		return Heights.asOld(world, place.getY());
	}
}
