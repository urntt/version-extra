package com.urntt.versionextra.shulker;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Lets dispensers place shulker boxes ({@code PlaceBlockDispenseBehavior}). */
public final class ShulkerBoxPlacing extends BehaviorDefaultDispenseItem {
	/** The numbers by which 1.8.9 calls the sounds of a dispenser that did something and of one that could not. */
	private static final int DONE = 1000;
	private static final int FAILED = 1001;

	private boolean isPlaced;

	public static void register(final Item box) {
		BlockDispenser.dispenseBehaviorRegistry.putObject(box, new ShulkerBoxPlacing());
	}

	@Override
	protected ItemStack dispenseStack(final IBlockSource source, final ItemStack stack) {
		World world = source.getWorld();
		EnumFacing facing = BlockDispenser.getFacing(source.getBlockMetadata());
		BlockPos pos = source.getBlockPos().offset(facing);
		EnumFacing side = world.isAirBlock(pos.down()) ? facing : EnumFacing.UP;
		Block box = ((ItemBlock) stack.getItem()).getBlock();
		this.isPlaced = world.canBlockBePlaced(box, pos, false, side, (Entity) null, stack)
				&& world.setBlockState(pos, box.getDefaultState().withProperty(BlockShulkerBox.FACING, side));
		if (this.isPlaced) {
			ItemBlock.setTileEntityNBT(world, null, pos, stack);
			IBlockState state = world.getBlockState(pos);
			box.onBlockPlacedBy(world, pos, state, null, stack);
			world.playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, box.stepSound.getPlaceSound(),
					(box.stepSound.getVolume() + 1.0F) / 2.0F, box.stepSound.getFrequency() * 0.8F);
			stack.stackSize--;
		}
		return stack;
	}

	@Override
	protected void playDispenseSound(final IBlockSource source) {
		source.getWorld().playAuxSFX(this.isPlaced ? DONE : FAILED, source.getBlockPos(), 0);
	}
}
