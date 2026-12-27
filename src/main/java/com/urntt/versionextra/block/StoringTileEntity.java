package com.urntt.versionextra.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;

/** A block that holds as much as a chest and shows it in a chest's window. */
public abstract class StoringTileEntity extends HoldingTileEntity {
	public static final int SLOTS = 27;

	protected StoringTileEntity() {
		super(SLOTS);
	}

	@Override
	public String getGuiID() {
		return "minecraft:chest";
	}

	@Override
	public Container createContainer(final InventoryPlayer inventory, final EntityPlayer player) {
		return new ContainerChest(inventory, this, player);
	}
}
