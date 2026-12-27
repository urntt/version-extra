package com.urntt.versionextra.furnace;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerFurnace;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;

/** The window of a blast furnace or a smoker: that of a furnace, but a shift-click knows what goes in. */
public final class ContainerFastFurnace extends ContainerFurnace {
	private static final int INVENTORY = 3;
	private static final int HOTBAR = 30;
	private static final int END = 39;

	private final FastFurnace kind;

	public ContainerFastFurnace(final InventoryPlayer inventory, final IInventory furnace, final FastFurnace kind) {
		super(inventory, furnace);
		this.kind = kind;
	}

	@Override
	public ItemStack transferStackInSlot(final EntityPlayer player, final int index) {
		Slot slot = this.getSlot(index);
		if (index < INVENTORY || !slot.getHasStack()) {
			return super.transferStackInSlot(player, index);
		}
		ItemStack stack = slot.getStack();
		ItemStack before = stack.copy();
		int from = index < HOTBAR ? HOTBAR : INVENTORY;
		int to = index < HOTBAR ? END : HOTBAR;
		if (this.kind.resultOf(stack) != null) {
			from = TileEntityFastFurnace.INPUT;
			to = from + 1;
		} else if (TileEntityFurnace.isItemFuel(stack)) {
			from = TileEntityFastFurnace.FUEL;
			to = from + 1;
		}
		if (!this.mergeItemStack(stack, from, to, false)) {
			return null;
		}
		if (stack.stackSize == 0) {
			slot.putStack(null);
		} else {
			slot.onSlotChanged();
		}
		return before;
	}
}
