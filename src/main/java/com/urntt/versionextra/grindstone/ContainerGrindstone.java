package com.urntt.versionextra.grindstone;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.gui.TableContainer;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;

/** The window of a grindstone. */
public final class ContainerGrindstone extends TableContainer {
	private static final int[][] INPUTS = {{49, 19}, {49, 40}};
	private static final int RESULT_X = 129;
	private static final int RESULT_Y = 34;

	public ContainerGrindstone(final InventoryPlayer inventory, final BlockPos pos) {
		super(inventory, pos, ExtraBlocks.GRINDSTONE, INPUTS, RESULT_X, RESULT_Y);
	}

	/** Whether what is in the grindstone gives nothing. */
	public boolean isUseless() {
		return (this.inputs.getStackInSlot(0) != null || this.inputs.getStackInSlot(1) != null) && !this.resultSlot().getHasStack();
	}

	@Override
	protected boolean accepts(final int index, final ItemStack stack) {
		return Grinding.accepts(stack);
	}

	@Override
	protected ItemStack createResult() {
		return Grinding.grind(this.inputs.getStackInSlot(0), this.inputs.getStackInSlot(1));
	}

	/** Gives back a part of what the enchantments were worth, as experience above the grindstone. */
	@Override
	protected void onTaken(final EntityPlayer player) {
		int worth = Grinding.worth(this.inputs.getStackInSlot(0)) + Grinding.worth(this.inputs.getStackInSlot(1));
		if (!this.world.isRemote) {
			if (worth > 0) {
				int half = (worth + 1) / 2;
				this.dropExperience(half + this.world.rand.nextInt(half));
			}
			ExtraSounds.playUse(this.world, this.pos, ExtraSounds.GRINDSTONE_USE);
		}
		this.inputs.setInventorySlotContents(0, null);
		this.inputs.setInventorySlotContents(1, null);
	}

	private void dropExperience(final int amount) {
		int left = amount;
		while (left > 0) {
			int part = EntityXPOrb.getXPSplit(left);
			left -= part;
			this.world.spawnEntityInWorld(new EntityXPOrb(this.world, this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5, part));
		}
	}

	/** As long as there is room, everything goes in, even what does not fit then. */
	@Override
	protected boolean isWanted(final ItemStack stack) {
		return this.inputs.getStackInSlot(0) == null || this.inputs.getStackInSlot(1) == null;
	}
}
