package com.urntt.versionextra.smithing;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.gui.TableContainer;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;

/** The window of a smithing table. */
public final class ContainerSmithing extends TableContainer {
	public static final int TEMPLATE = 0;
	public static final int BASE = 1;
	public static final int ADDITION = 2;
	private static final int[][] INPUTS = {{8, 48}, {26, 48}, {44, 48}};
	private static final int RESULT_X = 98;
	private static final int RESULT_Y = 48;

	public ContainerSmithing(final InventoryPlayer inventory, final BlockPos pos) {
		super(inventory, pos, ExtraBlocks.SMITHING_TABLE, INPUTS, RESULT_X, RESULT_Y);
	}

	/** What is in the slot {@code index}, or {@code null}. */
	public ItemStack input(final int index) {
		return this.inputs.getStackInSlot(index);
	}

	/** Whether the table is full, but nothing comes out. */
	public boolean isUseless() {
		return this.input(TEMPLATE) != null && this.input(BASE) != null && this.input(ADDITION) != null && !this.resultSlot().getHasStack();
	}

	@Override
	protected boolean accepts(final int index, final ItemStack stack) {
		switch (index) {
			case TEMPLATE:
				return SmithingRecipes.isTemplate(stack);
			case BASE:
				return SmithingRecipes.isBase(stack);
			default:
				return SmithingRecipes.isAddition(stack);
		}
	}

	@Override
	protected ItemStack createResult() {
		return SmithingRecipes.result(this.input(TEMPLATE), this.input(BASE), this.input(ADDITION));
	}

	@Override
	protected void onTaken(final EntityPlayer player) {
		for (int index = TEMPLATE; index <= ADDITION; index++) {
			this.inputs.decrStackSize(index, 1);
		}
		if (!this.world.isRemote) {
			ExtraSounds.playUse(this.world, this.pos, ExtraSounds.SMITHING_TABLE_USE);
		}
	}

	/** Something goes in only while its slot is empty; what a slot has more of stays in the inventory. */
	@Override
	protected boolean isWanted(final ItemStack stack) {
		for (int index = TEMPLATE; index <= ADDITION; index++) {
			if (this.accepts(index, stack) && this.input(index) == null) {
				return true;
			}
		}
		return false;
	}
}
