package com.urntt.versionextra.shulker;

import com.urntt.versionextra.item.Nesting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** The window of a shulker box, in which no other shulker box goes ({@code ShulkerBoxMenu}). */
public final class ContainerShulkerBox extends Container {
	private static final int COLUMNS = 9;
	private static final int ROWS = 3;
	private static final int LEFT = 8;
	private static final int SIZE = 18;
	private static final int BOX_TOP = 18;
	private static final int INVENTORY_TOP = 84;
	private static final int HOTBAR_TOP = 142;

	private final IInventory box;

	public ContainerShulkerBox(final InventoryPlayer inventory, final IInventory box) {
		this.box = box;
		box.openInventory(inventory.player);
		for (int slot = 0; slot < ROWS * COLUMNS; slot++) {
			this.addSlotToContainer(new BoxSlot(box, slot, LEFT + slot % COLUMNS * SIZE, BOX_TOP + slot / COLUMNS * SIZE));
		}
		for (int slot = 0; slot < ROWS * COLUMNS; slot++) {
			this.addSlotToContainer(new Slot(inventory, slot + COLUMNS, LEFT + slot % COLUMNS * SIZE, INVENTORY_TOP + slot / COLUMNS * SIZE));
		}
		for (int slot = 0; slot < COLUMNS; slot++) {
			this.addSlotToContainer(new Slot(inventory, slot, LEFT + slot * SIZE, HOTBAR_TOP));
		}
	}

	public IInventory box() {
		return this.box;
	}

	@Override
	public boolean canInteractWith(final EntityPlayer player) {
		return this.box.isUseableByPlayer(player);
	}

	@Override
	public ItemStack transferStackInSlot(final EntityPlayer player, final int index) {
		Slot slot = this.inventorySlots.get(index);
		if (slot == null || !slot.getHasStack()) {
			return null;
		}
		ItemStack stack = slot.getStack();
		ItemStack before = stack.copy();
		int slots = this.box.getSizeInventory();
		boolean isMoved = index < slots ? this.mergeItemStack(stack, slots, this.inventorySlots.size(), true)
				: Nesting.fits(stack) && this.mergeItemStack(stack, 0, slots, false);
		if (!isMoved) {
			return null;
		}
		if (stack.stackSize == 0) {
			slot.putStack(null);
		} else {
			slot.onSlotChanged();
		}
		return before;
	}

	@Override
	public void onContainerClosed(final EntityPlayer player) {
		super.onContainerClosed(player);
		this.box.closeInventory(player);
	}

	private static final class BoxSlot extends Slot {
		private BoxSlot(final IInventory box, final int index, final int x, final int y) {
			super(box, index, x, y);
		}

		@Override
		public boolean isItemValid(final ItemStack stack) {
			return Nesting.fits(stack);
		}
	}
}
