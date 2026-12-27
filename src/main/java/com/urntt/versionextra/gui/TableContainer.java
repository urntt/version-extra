package com.urntt.versionextra.gui;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** The window of a block that makes one item out of others, which go back to the player when it closes. */
public abstract class TableContainer extends Container {
	private static final int ROWS = 3;
	private static final int COLUMNS = 9;
	private static final int SLOT_SIZE = 18;
	private static final int INVENTORY_LEFT = 8;
	private static final int INVENTORY_TOP = 84;
	private static final int HOTBAR_TOP = 142;
	/** The square of how far from the middle of the block a player still uses it. */
	private static final double REACH = 64.0;

	protected final World world;
	protected final BlockPos pos;
	protected final IInventory inputs;
	private final IInventory result = new InventoryCraftResult();
	private final Block block;
	private final int resultSlot;

	/** Adds the slots of what goes in, {@code places} of them, each with its x and y in the window. */
	protected TableContainer(final InventoryPlayer inventory, final BlockPos pos, final Block block, final int[][] places, final int resultX,
			final int resultY) {
		this.world = inventory.player.worldObj;
		this.pos = pos;
		this.block = block;
		this.resultSlot = places.length;
		this.inputs = new InventoryBasic(block.getUnlocalizedName(), false, places.length) {
			@Override
			public void markDirty() {
				super.markDirty();
				TableContainer.this.onCraftMatrixChanged(this);
			}
		};
		for (int index = 0; index < places.length; index++) {
			this.addSlotToContainer(new InputSlot(index, places[index]));
		}
		this.addSlotToContainer(new ResultSlot(resultX, resultY));
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				this.addSlotToContainer(new Slot(inventory, (row + 1) * COLUMNS + column, INVENTORY_LEFT + column * SLOT_SIZE,
						INVENTORY_TOP + row * SLOT_SIZE));
			}
		}
		for (int column = 0; column < COLUMNS; column++) {
			this.addSlotToContainer(new Slot(inventory, column, INVENTORY_LEFT + column * SLOT_SIZE, HOTBAR_TOP));
		}
	}

	/** Whether {@code stack} can go into the slot {@code index}. */
	protected abstract boolean accepts(int index, ItemStack stack);

	/** What comes out of {@link #inputs}, or {@code null}. */
	protected abstract ItemStack createResult();

	/** Whether the client can tell the result as well, so that it does not have to wait for the server. */
	protected boolean isClear() {
		return false;
	}

	/** The player took the result. */
	protected abstract void onTaken(EntityPlayer player);

	/** Whether a shift-click moves {@code stack} from the inventory to what goes in. */
	protected abstract boolean isWanted(ItemStack stack);

	public final Slot resultSlot() {
		return this.getSlot(this.resultSlot);
	}

	@Override
	public void onCraftMatrixChanged(final IInventory inventory) {
		if (inventory == this.inputs) {
			if (!this.world.isRemote || this.isClear()) {
				this.result.setInventorySlotContents(0, this.createResult());
			}
			this.detectAndSendChanges();
		}
	}

	@Override
	public void onContainerClosed(final EntityPlayer player) {
		super.onContainerClosed(player);
		if (!this.world.isRemote) {
			for (int index = 0; index < this.inputs.getSizeInventory(); index++) {
				ItemStack stack = this.inputs.removeStackFromSlot(index);
				if (stack != null) {
					giveBack(player, stack);
				}
			}
		}
	}

	private static void giveBack(final EntityPlayer player, final ItemStack stack) {
		if (!player.isEntityAlive() || !player.inventory.addItemStackToInventory(stack)) {
			player.dropPlayerItemWithRandomChoice(stack, false);
		}
	}

	@Override
	public boolean canInteractWith(final EntityPlayer player) {
		return this.world.getBlockState(this.pos).getBlock() == this.block && player.getDistanceSqToCenter(this.pos) <= REACH;
	}

	@Override
	public boolean canMergeSlot(final ItemStack stack, final Slot slot) {
		return slot.inventory != this.result && super.canMergeSlot(stack, slot);
	}

	@Override
	public ItemStack transferStackInSlot(final EntityPlayer player, final int index) {
		Slot slot = this.getSlot(index);
		if (!slot.getHasStack()) {
			return null;
		}
		ItemStack stack = slot.getStack();
		ItemStack before = stack.copy();
		int inventory = this.resultSlot + 1;
		int hotbar = inventory + ROWS * COLUMNS;
		int end = hotbar + COLUMNS;
		boolean isMoved;
		if (index <= this.resultSlot) {
			isMoved = this.mergeItemStack(stack, inventory, end, index == this.resultSlot);
		} else if (this.isWanted(stack)) {
			isMoved = this.mergeItemStack(stack, 0, this.resultSlot, false);
		} else if (index < hotbar) {
			isMoved = this.mergeItemStack(stack, hotbar, end, false);
		} else {
			isMoved = this.mergeItemStack(stack, inventory, hotbar, false);
		}
		if (!isMoved || stack.stackSize == before.stackSize) {
			return null;
		}
		if (stack.stackSize == 0) {
			slot.putStack(null);
		} else {
			slot.onSlotChanged();
		}
		slot.onPickupFromSlot(player, stack);
		if (index == this.resultSlot && stack.stackSize > 0) {
			player.dropPlayerItemWithRandomChoice(stack, false);
		}
		return before;
	}

	private final class InputSlot extends Slot {
		private InputSlot(final int index, final int[] place) {
			super(TableContainer.this.inputs, index, place[0], place[1]);
		}

		@Override
		public boolean isItemValid(final ItemStack stack) {
			return TableContainer.this.accepts(this.getSlotIndex(), stack);
		}
	}

	private final class ResultSlot extends Slot {
		private ResultSlot(final int x, final int y) {
			super(TableContainer.this.result, 0, x, y);
		}

		@Override
		public boolean isItemValid(final ItemStack stack) {
			return false;
		}

		@Override
		public void onPickupFromSlot(final EntityPlayer player, final ItemStack stack) {
			TableContainer.this.onTaken(player);
			super.onPickupFromSlot(player, stack);
		}
	}
}
