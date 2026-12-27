package com.urntt.versionextra.furnace;

import com.urntt.versionextra.block.HoldingTileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.SlotFurnaceFuel;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/** What is in a blast furnace or a smoker, and how far it is. It has the slots and the numbers of 1.8.9's furnace. */
public final class TileEntityFastFurnace extends HoldingTileEntity implements ITickable, ISidedInventory {
	public static final int INPUT = 0;
	public static final int FUEL = 1;
	public static final int OUTPUT = 2;
	private static final int SLOTS = 3;
	private static final int[] FROM_ABOVE = {INPUT};
	private static final int[] FROM_THE_SIDE = {FUEL};
	private static final int[] FROM_BELOW = {OUTPUT, FUEL};
	/** Without fuel, it loses this much of its progress in each tick. */
	private static final int COOLING = 2;
	private static final int FIELDS = 4;
	private static final String KIND = "Kind";
	private static final String BURN_TIME = "BurnTime";
	private static final String FUEL_TIME = "FuelTime";
	private static final String COOK_TIME = "CookTime";

	private final IItemHandler above = new SidedInvWrapper(this, EnumFacing.UP);
	private final IItemHandler below = new SidedInvWrapper(this, EnumFacing.DOWN);
	private final IItemHandler side = new SidedInvWrapper(this, EnumFacing.WEST);
	private FastFurnace kind;
	/** How long it still burns, and how long it does with one of the fuel. */
	private int burnTime;
	private int fuelTime;
	private int cookTime;

	/** For the game, which reads the rest from what was saved. */
	public TileEntityFastFurnace() {
		this(FastFurnace.BLAST_FURNACE);
	}

	TileEntityFastFurnace(final FastFurnace kind) {
		super(SLOTS);
		this.kind = kind;
	}

	@Override
	protected String defaultName() {
		return this.kind.title();
	}

	@Override
	public String getGuiID() {
		return this.kind.window();
	}

	@Override
	public Container createContainer(final InventoryPlayer inventory, final EntityPlayer player) {
		return new ContainerFastFurnace(inventory, this, this.kind);
	}

	@Override
	public void update() {
		if (this.worldObj.isRemote) {
			return;
		}
		boolean wasBurning = this.burnTime > 0;
		boolean isChanged = false;
		if (wasBurning) {
			this.burnTime--;
		}
		if (this.burnTime > 0 || this.getStackInSlot(FUEL) != null && this.getStackInSlot(INPUT) != null) {
			if (this.hasWork()) {
				isChanged = this.work();
			} else {
				this.cookTime = 0;
			}
		} else {
			this.cookTime = Math.max(this.cookTime - COOLING, 0);
		}
		if (wasBurning != this.burnTime > 0) {
			isChanged = true;
			IBlockState state = this.worldObj.getBlockState(this.pos);
			if (state.getBlock() instanceof BlockFastFurnace) {
				this.worldObj.setBlockState(this.pos, state.withProperty(BlockFastFurnace.LIT, this.burnTime > 0));
			}
		}
		if (isChanged) {
			this.markDirty();
		}
	}

	/** Burns and smelts for a tick. Returns whether that changed what is in the slots. */
	private boolean work() {
		boolean isChanged = false;
		if (this.burnTime == 0) {
			ItemStack fuel = this.getStackInSlot(FUEL);
			this.fuelTime = FastFurnace.burnTicks(fuel);
			this.burnTime = this.fuelTime;
			if (this.burnTime > 0) {
				isChanged = true;
				if (--fuel.stackSize == 0) {
					super.setInventorySlotContents(FUEL, fuel.getItem().getContainerItem(fuel));
				}
			}
		}
		if (this.burnTime == 0) {
			this.cookTime = 0;
		} else if (++this.cookTime >= FastFurnace.TICKS) {
			this.cookTime = 0;
			this.smelt();
			isChanged = true;
		}
		return isChanged;
	}

	/** Whether there is something to smelt, and room for what comes out. */
	private boolean hasWork() {
		ItemStack result = this.kind.resultOf(this.getStackInSlot(INPUT));
		if (result == null) {
			return false;
		}
		ItemStack output = this.getStackInSlot(OUTPUT);
		return output == null || output.isItemEqual(result) && ItemStack.areItemStackTagsEqual(output, result)
				&& output.stackSize + result.stackSize <= Math.min(this.getInventoryStackLimit(), output.getMaxStackSize());
	}

	private void smelt() {
		ItemStack input = this.getStackInSlot(INPUT);
		ItemStack result = this.kind.resultOf(input);
		ItemStack output = this.getStackInSlot(OUTPUT);
		if (output == null) {
			super.setInventorySlotContents(OUTPUT, result.copy());
		} else {
			output.stackSize += result.stackSize;
		}
		if (--input.stackSize == 0) {
			super.setInventorySlotContents(INPUT, null);
		}
	}

	@Override
	public void setInventorySlotContents(final int slot, final ItemStack stack) {
		ItemStack before = this.getStackInSlot(slot);
		boolean isSame = stack != null && stack.isItemEqual(before) && ItemStack.areItemStackTagsEqual(stack, before);
		if (slot == INPUT && !isSame) {
			this.cookTime = 0;
		}
		super.setInventorySlotContents(slot, stack);
	}

	@Override
	public boolean isItemValidForSlot(final int slot, final ItemStack stack) {
		return slot == INPUT || slot == FUEL && (TileEntityFurnace.isItemFuel(stack) || SlotFurnaceFuel.isBucket(stack));
	}

	@Override
	public int[] getSlotsForFace(final EnumFacing from) {
		return from == EnumFacing.DOWN ? FROM_BELOW : from == EnumFacing.UP ? FROM_ABOVE : FROM_THE_SIDE;
	}

	@Override
	public boolean canInsertItem(final int slot, final ItemStack stack, final EnumFacing from) {
		return this.isItemValidForSlot(slot, stack);
	}

	/** From below, hoppers only take buckets out of the fuel. */
	@Override
	public boolean canExtractItem(final int slot, final ItemStack stack, final EnumFacing from) {
		Item item = stack.getItem();
		return from != EnumFacing.DOWN || slot != FUEL || item == Items.bucket || item == Items.water_bucket;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> T getCapability(final Capability<T> capability, final EnumFacing from) {
		if (from == null || capability != CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
			return super.getCapability(capability, from);
		}
		return (T) (from == EnumFacing.DOWN ? this.below : from == EnumFacing.UP ? this.above : this.side);
	}

	/** The window asks for the numbers in this order. */
	@Override
	public int getField(final int id) {
		int[] fields = {this.burnTime, this.fuelTime, this.cookTime, FastFurnace.TICKS};
		return fields[id];
	}

	@Override
	public int getFieldCount() {
		return FIELDS;
	}

	@Override
	public void readFromNBT(final NBTTagCompound tag) {
		super.readFromNBT(tag);
		this.kind = FastFurnace.values()[tag.getByte(KIND) & 1];
		this.burnTime = tag.getInteger(BURN_TIME);
		this.fuelTime = tag.getInteger(FUEL_TIME);
		this.cookTime = tag.getInteger(COOK_TIME);
	}

	@Override
	public void writeToNBT(final NBTTagCompound tag) {
		super.writeToNBT(tag);
		tag.setByte(KIND, (byte) this.kind.ordinal());
		tag.setInteger(BURN_TIME, this.burnTime);
		tag.setInteger(FUEL_TIME, this.fuelTime);
		tag.setInteger(COOK_TIME, this.cookTime);
	}
}
