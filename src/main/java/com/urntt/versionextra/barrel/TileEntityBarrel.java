package com.urntt.versionextra.barrel;

import com.urntt.versionextra.block.StoringTileEntity;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.util.EnumFacing;

/** What is in a barrel, and who looks into it. */
public final class TileEntityBarrel extends StoringTileEntity {
	/** How often it checks whether those who opened it are still there. */
	private static final int CHECK_TICKS = 5;
	private static final float VOLUME = 0.5F;
	private static final float LOWEST_PITCH = 0.9F;
	private static final float PITCHES = 0.1F;

	private int viewers;

	@Override
	protected String defaultName() {
		return "container.version-extra.barrel";
	}

	@Override
	public void openInventory(final EntityPlayer player) {
		if (!player.isSpectator()) {
			this.setViewers(this.viewers + 1);
		}
	}

	@Override
	public void closeInventory(final EntityPlayer player) {
		if (!player.isSpectator()) {
			this.setViewers(this.viewers - 1);
		}
	}

	/** Counts who looks into it, since someone may have left without closing it. */
	void check() {
		int count = 0;
		for (EntityPlayer player : this.worldObj.playerEntities) {
			if (!player.isSpectator() && player.openContainer instanceof ContainerChest
					&& ((ContainerChest) player.openContainer).getLowerChestInventory() == this) {
				count++;
			}
		}
		this.setViewers(count);
	}

	private void setViewers(final int count) {
		this.viewers = Math.max(0, count);
		if (this.worldObj.isRemote || this.isInvalid()) {
			return;
		}
		IBlockState state = this.worldObj.getBlockState(this.pos);
		if (!(state.getBlock() instanceof BlockBarrel)) {
			return;
		}
		boolean isOpen = this.viewers > 0;
		if (state.getValue(BlockBarrel.OPEN) != isOpen) {
			EnumFacing lid = state.getValue(BlockBarrel.FACING);
			this.worldObj.playSoundEffect(this.pos.getX() + 0.5 + lid.getFrontOffsetX() / 2.0, this.pos.getY() + 0.5 + lid.getFrontOffsetY() / 2.0,
					this.pos.getZ() + 0.5 + lid.getFrontOffsetZ() / 2.0, isOpen ? ExtraSounds.BARREL_OPEN : ExtraSounds.BARREL_CLOSE, VOLUME,
					LOWEST_PITCH + this.worldObj.rand.nextFloat() * PITCHES);
			this.worldObj.setBlockState(this.pos, state.withProperty(BlockBarrel.OPEN, isOpen));
		}
		if (isOpen) {
			this.worldObj.scheduleUpdate(this.pos, state.getBlock(), CHECK_TICKS);
		}
	}
}
