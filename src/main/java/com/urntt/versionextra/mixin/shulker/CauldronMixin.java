package com.urntt.versionextra.mixin.shulker;

import com.urntt.versionextra.shulker.ShulkerBoxWashing;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Washes the dye off shulker boxes ({@code CauldronInteractions}). */
@Mixin(BlockCauldron.class)
public abstract class CauldronMixin {
	@Inject(method = "onBlockActivated", at = @At("HEAD"), cancellable = true)
	private void versionextra$washBox(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player, final EnumFacing side,
			final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> info) {
		if (!world.isRemote && ShulkerBoxWashing.wash(world, pos, state, player)) {
			info.setReturnValue(true);
		}
	}
}
