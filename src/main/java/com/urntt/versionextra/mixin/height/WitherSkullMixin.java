package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import net.minecraft.block.BlockSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets withers be built at all heights. */
@Mixin(BlockSkull.class)
public abstract class WitherSkullMixin {
	@Redirect(method = "canDispenserPlace", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$dispense(final BlockPos place, final World world, final BlockPos pos, final ItemStack stack) {
		return Heights.fromBottom(world, place.getY());
	}

	@Redirect(method = "checkWitherSpawn", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$place(final BlockPos place, final World world, final BlockPos pos, final TileEntitySkull skull) {
		return Heights.fromBottom(world, place.getY());
	}
}
