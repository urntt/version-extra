package com.urntt.versionextra.campfire;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.Stacks;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The food on a campfire ({@code CampfireBlockEntity}). */
public final class TileEntityCampfire extends TileEntity implements ITickable {
	public static final int PLACES = 4;
	/** How long food takes, three times as long as in a furnace. */
	public static final int TICKS = 600;
	/** Without fire, food loses this much of its progress in each tick. */
	private static final int COOLING = 2;
	private static final String PROGRESS = "CookingTimes";
	private static final float SMOKE_CHANCE = 0.11F;
	private static final float FOOD_SMOKE_CHANCE = 0.2F;
	private static final int FOOD_SMOKE = 4;
	private static final double FOOD_SMOKE_RISE = 5.0E-4;
	/** How far the food is from the middle. */
	public static final double DISTANCE = 0.3125;

	private final ItemStack[] food = new ItemStack[PLACES];
	private final int[] progress = new int[PLACES];

	/** What becomes of {@code food} on a campfire, or {@code null}. */
	static ItemStack resultOf(final ItemStack food) {
		ItemStack result = food.getItem() instanceof ItemFood ? FurnaceRecipes.instance().getSmeltingResult(food) : null;
		return result != null && result.getItem() instanceof ItemFood ? result : null;
	}

	public ItemStack food(final int place) {
		return this.food[place];
	}

	/** Puts one of {@code stack} on a free place, if there is one. */
	void add(final ItemStack stack, final boolean isFree) {
		for (int place = 0; place < PLACES; place++) {
			if (this.food[place] == null) {
				this.food[place] = stack.copy();
				this.food[place].stackSize = 1;
				this.progress[place] = 0;
				if (!isFree) {
					stack.stackSize--;
				}
				this.sendFood();
				return;
			}
		}
	}

	/** Drops all that lies on it. */
	void dropFood() {
		for (int place = 0; place < PLACES; place++) {
			this.drop(this.food[place]);
			this.food[place] = null;
		}
	}

	private void drop(final ItemStack stack) {
		if (stack != null) {
			InventoryBasic dropped = new InventoryBasic("", false, 1);
			dropped.setInventorySlotContents(0, stack);
			InventoryHelper.dropInventoryItems(this.worldObj, this.pos, dropped);
		}
	}

	private void sendFood() {
		this.markDirty();
		this.worldObj.markBlockForUpdate(this.pos);
	}

	@Override
	public void update() {
		IBlockState state = this.worldObj.getBlockState(this.pos);
		boolean isLit = BlockCampfire.isLit(state);
		if (this.worldObj.isRemote) {
			if (isLit) {
				this.showSmoke(state.getValue(BlockCampfire.FACING));
			}
		} else if (isLit) {
			this.cook();
		} else {
			this.cool();
		}
	}

	private void cook() {
		for (int place = 0; place < PLACES; place++) {
			if (this.food[place] == null) {
				continue;
			}
			this.markDirty();
			if (++this.progress[place] >= TICKS) {
				ItemStack result = resultOf(this.food[place]);
				this.drop(result == null ? this.food[place] : result.copy());
				this.food[place] = null;
				this.sendFood();
			}
		}
	}

	private void cool() {
		for (int place = 0; place < PLACES; place++) {
			if (this.progress[place] > 0) {
				this.progress[place] = Math.max(this.progress[place] - COOLING, 0);
				this.markDirty();
			}
		}
	}

	private void showSmoke(final EnumFacing facing) {
		Random random = this.worldObj.rand;
		if (random.nextFloat() < SMOKE_CHANCE) {
			for (int count = random.nextInt(2) + 2; count > 0; count--) {
				VersionExtraMod.proxy.showCampfireSmoke(this.worldObj, this.pos, BlockCampfire.isSignal(this.worldObj, this.pos), false);
			}
		}
		for (int place = 0; place < PLACES; place++) {
			if (this.food[place] == null || random.nextFloat() >= FOOD_SMOKE_CHANCE) {
				continue;
			}
			EnumFacing side = sideOf(place, facing);
			EnumFacing next = side.rotateY();
			double x = this.pos.getX() + 0.5 + (next.getFrontOffsetX() - side.getFrontOffsetX()) * DISTANCE;
			double z = this.pos.getZ() + 0.5 + (next.getFrontOffsetZ() - side.getFrontOffsetZ()) * DISTANCE;
			for (int count = 0; count < FOOD_SMOKE; count++) {
				this.worldObj.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, x, this.pos.getY() + 0.5, z, 0.0, FOOD_SMOKE_RISE, 0.0);
			}
		}
	}

	/** Where the food on {@code place} points on a campfire that faces {@code facing}. */
	public static EnumFacing sideOf(final int place, final EnumFacing facing) {
		return EnumFacing.getHorizontal(place + facing.getHorizontalIndex());
	}

	/** Forge makes a new tile entity for every other state of a mod's block, which would lose the food. */
	@Override
	public boolean shouldRefresh(final World world, final BlockPos pos, final IBlockState oldState, final IBlockState newState) {
		return oldState.getBlock() != newState.getBlock();
	}

	@Override
	public void readFromNBT(final NBTTagCompound tag) {
		super.readFromNBT(tag);
		Stacks.read(tag, this.food);
		int[] saved = tag.getIntArray(PROGRESS);
		System.arraycopy(saved, 0, this.progress, 0, Math.min(saved.length, PLACES));
	}

	@Override
	public void writeToNBT(final NBTTagCompound tag) {
		super.writeToNBT(tag);
		Stacks.write(tag, this.food);
		tag.setIntArray(PROGRESS, this.progress);
	}

	@Override
	public Packet<?> getDescriptionPacket() {
		NBTTagCompound tag = new NBTTagCompound();
		Stacks.write(tag, this.food);
		return new S35PacketUpdateTileEntity(this.pos, 0, tag);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void onDataPacket(final NetworkManager connection, final S35PacketUpdateTileEntity packet) {
		Stacks.read(packet.getNbtCompound(), this.food);
	}
}
