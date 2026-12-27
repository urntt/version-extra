package com.urntt.versionextra.shulker;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.StoringTileEntity;
import com.urntt.versionextra.item.Nesting;
import com.urntt.versionextra.observer.Observers;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.stream.IntStream;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;

/** What is in a shulker box, and how far it is open ({@code ShulkerBoxBlockEntity}). */
public final class TileEntityShulkerBox extends StoringTileEntity implements ISidedInventory, ITickable {
	/** The name that the server gives its window. */
	public static final String WINDOW = VersionExtraMod.MOD_ID + ":shulker_box";
	private static final int[] ALL_SLOTS = IntStream.range(0, SLOTS).toArray();
	private static final int VIEWERS_CHANGED = 1;
	private static final float STEP = 0.1F;
	/** How much further than the lid it moves what is in its way. */
	private static final double GAP = 0.01;
	private static final float VOLUME = 0.5F;
	private static final float LOWEST_PITCH = 0.9F;
	private static final float PITCHES = 0.1F;

	private int viewers;
	private Movement movement = Movement.CLOSED;
	private float openness;
	private float lastOpenness;

	@Override
	protected String defaultName() {
		return "container.version-extra.shulker_box";
	}

	@Override
	public String getGuiID() {
		return WINDOW;
	}

	@Override
	public Container createContainer(final InventoryPlayer inventory, final EntityPlayer player) {
		return new ContainerShulkerBox(inventory, this);
	}

	public boolean isEmpty() {
		return IntStream.of(ALL_SLOTS).allMatch(slot -> this.getStackInSlot(slot) == null);
	}

	/** The box as an item, with what is in it. */
	ItemStack toItem() {
		ItemStack item = new ItemStack(this.getBlockType());
		ItemShulkerBox.fill(item, this);
		return item;
	}

	// Hoppers and the like -------------------------------------------------------------------------------------------------

	@Override
	public boolean isItemValidForSlot(final int slot, final ItemStack stack) {
		return Nesting.fits(stack);
	}

	@Override
	public int[] getSlotsForFace(final EnumFacing side) {
		return ALL_SLOTS.clone();
	}

	@Override
	public boolean canInsertItem(final int slot, final ItemStack stack, final EnumFacing side) {
		return Nesting.fits(stack);
	}

	@Override
	public boolean canExtractItem(final int slot, final ItemStack stack, final EnumFacing side) {
		return true;
	}

	// The lid --------------------------------------------------------------------------------------------------------------

	public boolean isClosed() {
		return this.movement == Movement.CLOSED;
	}

	/** How far it is open, from 0 to 1, {@code partialTicks} after the last tick. */
	public float openness(final float partialTicks) {
		return this.lastOpenness + (this.openness - this.lastOpenness) * partialTicks;
	}

	double lidHeight() {
		return this.openness * Lid.HIGHEST;
	}

	@Override
	public void openInventory(final EntityPlayer player) {
		if (!player.isSpectator()) {
			this.setViewers(player, Math.max(0, this.viewers) + 1);
			if (this.viewers == 1) {
				this.play(ExtraSounds.SHULKER_BOX_OPEN);
			}
		}
	}

	@Override
	public void closeInventory(final EntityPlayer player) {
		if (!player.isSpectator()) {
			this.setViewers(player, this.viewers - 1);
			if (this.viewers <= 0) {
				this.play(ExtraSounds.SHULKER_BOX_CLOSE);
			}
		}
	}

	private void setViewers(final EntityPlayer player, final int count) {
		this.viewers = count;
		if (!this.isInvalid()) {
			this.worldObj.addBlockEvent(this.pos, this.getBlockType(), VIEWERS_CHANGED, count);
		}
	}

	private void play(final String sound) {
		if (!this.isInvalid()) {
			this.worldObj.playSoundEffect(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5, sound, VOLUME,
					LOWEST_PITCH + this.worldObj.rand.nextFloat() * PITCHES);
		}
	}

	/** Called on both sides when someone opens or closes it. */
	@Override
	public boolean receiveClientEvent(final int id, final int count) {
		if (id != VIEWERS_CHANGED) {
			return super.receiveClientEvent(id, count);
		}
		this.viewers = count;
		if (count == 0) {
			this.movement = Movement.CLOSING;
		} else if (count == 1) {
			this.movement = Movement.OPENING;
		}
		return true;
	}

	@Override
	public void update() {
		this.lastOpenness = this.openness;
		if (this.movement == Movement.OPENING) {
			this.openness += STEP;
			if (this.lastOpenness == 0.0F) {
				this.tellNeighbors();
			}
			if (this.openness >= 1.0F) {
				this.openness = 1.0F;
				this.movement = Movement.OPEN;
				this.tellNeighbors();
			}
			this.moveEntities();
		} else if (this.movement == Movement.CLOSING) {
			this.openness -= STEP;
			if (this.lastOpenness == 1.0F) {
				this.tellNeighbors();
			}
			if (this.openness <= 0.0F) {
				this.openness = 0.0F;
				this.movement = Movement.CLOSED;
				this.tellNeighbors();
			}
		}
		OpenBoxes.update(this);
	}

	/** Things on it may lose their hold, and redstone goes through it only while it is closed. */
	private void tellNeighbors() {
		if (!this.worldObj.isRemote) {
			this.worldObj.notifyNeighborsOfStateChange(this.pos, this.getBlockType());
			Observers.tell(this.worldObj, this.pos, 0);
		}
	}

	/** Takes everything along that is in the way of the lid. */
	private void moveEntities() {
		IBlockState state = this.worldObj.getBlockState(this.pos);
		if (!(state.getBlock() instanceof BlockShulkerBox)) {
			return;
		}
		EnumFacing side = state.getValue(BlockShulkerBox.FACING);
		AxisAlignedBB way = Lid.way(this.pos, side, this.lastOpenness, this.openness);
		for (Entity entity : this.worldObj.getEntitiesWithinAABBExcludingEntity(null, way)) {
			if (!entity.noClip) {
				entity.moveEntity((way.maxX - way.minX + GAP) * side.getFrontOffsetX(), (way.maxY - way.minY + GAP) * side.getFrontOffsetY(),
						(way.maxZ - way.minZ + GAP) * side.getFrontOffsetZ());
			}
		}
	}

	/** The space that it takes up now, or {@code null} if it is no box any more. */
	AxisAlignedBB space() {
		IBlockState state = this.worldObj.getBlockState(this.pos);
		return state.getBlock() instanceof BlockShulkerBox
				? Lid.box(state.getValue(BlockShulkerBox.FACING), this.lidHeight()).offset(this.pos.getX(), this.pos.getY(), this.pos.getZ()) : null;
	}

	/** With the lid, which players see even if they do not see the block. */
	@Override
	public AxisAlignedBB getRenderBoundingBox() {
		return new AxisAlignedBB(this.pos, this.pos.add(1, 1, 1)).expand(Lid.HIGHEST, Lid.HIGHEST, Lid.HIGHEST);
	}

	private enum Movement {
		CLOSED,
		OPENING,
		OPEN,
		CLOSING
	}
}
