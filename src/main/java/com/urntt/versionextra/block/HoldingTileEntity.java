package com.urntt.versionextra.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityLockable;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

/** A block that holds stacks of items and can have a name of its own. */
public abstract class HoldingTileEntity extends TileEntityLockable implements IInventory {
	private static final int STACK_LIMIT = 64;
	private static final double REACH_SQUARED = 64.0;
	private static final String CUSTOM_NAME = "CustomName";

	private final ItemStack[] stacks;
	private String customName;

	protected HoldingTileEntity(final int slots) {
		this.stacks = new ItemStack[slots];
	}

	/** The key of its name if nobody gave it another one. */
	protected abstract String defaultName();

	/** Forge makes a new tile entity for every other state of a mod's block, which would lose what is in it. */
	@Override
	public boolean shouldRefresh(final World world, final BlockPos pos, final IBlockState oldState, final IBlockState newState) {
		return oldState.getBlock() != newState.getBlock();
	}

	@Override
	public int getSizeInventory() {
		return this.stacks.length;
	}

	@Override
	public ItemStack getStackInSlot(final int slot) {
		return this.stacks[slot];
	}

	@Override
	public ItemStack decrStackSize(final int slot, final int count) {
		ItemStack stack = this.stacks[slot];
		if (stack == null) {
			return null;
		}
		ItemStack taken = stack.stackSize <= count ? stack : stack.splitStack(count);
		if (taken == stack || stack.stackSize == 0) {
			this.stacks[slot] = null;
		}
		this.markDirty();
		return taken;
	}

	@Override
	public ItemStack removeStackFromSlot(final int slot) {
		ItemStack stack = this.stacks[slot];
		this.stacks[slot] = null;
		return stack;
	}

	@Override
	public void setInventorySlotContents(final int slot, final ItemStack stack) {
		this.stacks[slot] = stack;
		if (stack != null && stack.stackSize > this.getInventoryStackLimit()) {
			stack.stackSize = this.getInventoryStackLimit();
		}
		this.markDirty();
	}

	@Override
	public int getInventoryStackLimit() {
		return STACK_LIMIT;
	}

	@Override
	public boolean isUseableByPlayer(final EntityPlayer player) {
		return this.worldObj.getTileEntity(this.pos) == this
				&& player.getDistanceSq(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= REACH_SQUARED;
	}

	@Override
	public void openInventory(final EntityPlayer player) {
	}

	@Override
	public void closeInventory(final EntityPlayer player) {
	}

	@Override
	public boolean isItemValidForSlot(final int slot, final ItemStack stack) {
		return true;
	}

	@Override
	public int getField(final int id) {
		return 0;
	}

	@Override
	public void setField(final int id, final int value) {
	}

	@Override
	public int getFieldCount() {
		return 0;
	}

	@Override
	public void clear() {
		for (int slot = 0; slot < this.stacks.length; slot++) {
			this.stacks[slot] = null;
		}
	}

	@Override
	public String getName() {
		return this.hasCustomName() ? this.customName : this.defaultName();
	}

	@Override
	public boolean hasCustomName() {
		return this.customName != null && !this.customName.isEmpty();
	}

	public void setCustomName(final String name) {
		this.customName = name;
	}

	@Override
	public void readFromNBT(final NBTTagCompound tag) {
		super.readFromNBT(tag);
		this.readContents(tag);
	}

	@Override
	public void writeToNBT(final NBTTagCompound tag) {
		super.writeToNBT(tag);
		this.writeContents(tag);
	}

	/** Reads the items and the name alone, without the place of the block. */
	public final void readContents(final NBTTagCompound tag) {
		Stacks.read(tag, this.stacks);
		if (tag.hasKey(CUSTOM_NAME, Constants.NBT.TAG_STRING)) {
			this.customName = tag.getString(CUSTOM_NAME);
		}
	}

	/** Writes the items and the name alone, as chests do. */
	public final void writeContents(final NBTTagCompound tag) {
		Stacks.write(tag, this.stacks);
		if (this.hasCustomName()) {
			tag.setString(CUSTOM_NAME, this.customName);
		}
	}
}
