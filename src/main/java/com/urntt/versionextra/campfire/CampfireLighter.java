package com.urntt.versionextra.campfire;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Lets dispensers light campfires with a flint and steel. With everything else before them, they do what they did. */
public final class CampfireLighter implements IBehaviorDispenseItem {
	/** The numbers by which 1.8.9 calls the sound and the smoke of a dispenser. */
	private static final int CLICK = 1000;
	private static final int SMOKE = 2000;
	private static final int SMOKE_ROW = 3;

	private final IBehaviorDispenseItem other;

	private CampfireLighter(final IBehaviorDispenseItem other) {
		this.other = other;
	}

	public static void register() {
		BlockDispenser.dispenseBehaviorRegistry.putObject(Items.flint_and_steel,
				new CampfireLighter(BlockDispenser.dispenseBehaviorRegistry.getObject(Items.flint_and_steel)));
	}

	@Override
	public ItemStack dispense(final IBlockSource source, final ItemStack stack) {
		World world = source.getWorld();
		EnumFacing facing = BlockDispenser.getFacing(source.getBlockMetadata());
		BlockPos pos = source.getBlockPos().offset(facing);
		if (!BlockCampfire.canLight(world.getBlockState(pos))) {
			return this.other.dispense(source, stack);
		}
		BlockCampfire.setLit(world, pos, true);
		if (stack.attemptDamageItem(1, world.rand)) {
			stack.stackSize = 0;
		}
		world.playAuxSFX(CLICK, source.getBlockPos(), 0);
		world.playAuxSFX(SMOKE, source.getBlockPos(), facing.getFrontOffsetX() + 1 + (facing.getFrontOffsetZ() + 1) * SMOKE_ROW);
		return stack;
	}

	/** Plays what 1.8.9 does when a player lights something with a flint and steel or with a fire charge. */
	static void playSound(final World world, final BlockPos pos, final boolean isCharge) {
		float pitch = isCharge ? (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F + 1.0F : world.rand.nextFloat() * 0.4F + 0.8F;
		world.playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, isCharge ? "item.fireCharge.use" : "fire.ignite", 1.0F, pitch);
	}
}
