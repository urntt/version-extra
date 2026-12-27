package com.urntt.versionextra.stonecutter;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.gui.TableContainer;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The window of a stonecutter ({@code StonecutterMenu}). The player chooses one of the results that a block can become. */
public final class ContainerStonecutter extends TableContainer {
	public static final int NOTHING = -1;
	private static final int[][] INPUTS = {{20, 33}};
	private static final int RESULT_X = 143;
	private static final int RESULT_Y = 33;
	/** The number under which the server tells the client what is chosen. */
	private static final int CHOICE = 0;

	private List<ItemStack> results = Collections.emptyList();
	private int choice = NOTHING;
	private int sentChoice = NOTHING;
	private long lastSound;

	public ContainerStonecutter(final InventoryPlayer inventory, final BlockPos pos) {
		super(inventory, pos, ExtraBlocks.STONECUTTER, INPUTS, RESULT_X, RESULT_Y);
	}

	/** What can be made of the block in the window. */
	public List<ItemStack> results() {
		return this.results;
	}

	/** Which of the results is chosen, or {@link #NOTHING}. */
	public int choice() {
		return this.choice;
	}

	@Override
	public void onCraftMatrixChanged(final IInventory inventory) {
		List<ItemStack> now = Stonecutting.of(this.inputs.getStackInSlot(0));
		if (now != this.results) {
			this.results = now;
			this.choice = NOTHING;
		}
		super.onCraftMatrixChanged(inventory);
	}

	/** The client sends a click on a result the way it sends one on an enchantment. */
	@Override
	public boolean enchantItem(final EntityPlayer player, final int button) {
		if (button < 0 || button >= this.results.size() || button == this.choice) {
			return false;
		}
		this.choice = button;
		super.onCraftMatrixChanged(this.inputs);
		return true;
	}

	@Override
	public void onCraftGuiOpened(final ICrafting listener) {
		super.onCraftGuiOpened(listener);
		listener.sendProgressBarUpdate(this, CHOICE, this.choice);
	}

	@Override
	public void detectAndSendChanges() {
		super.detectAndSendChanges();
		if (this.sentChoice != this.choice) {
			this.sentChoice = this.choice;
			for (ICrafting listener : this.crafters) {
				listener.sendProgressBarUpdate(this, CHOICE, this.choice);
			}
		}
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void updateProgressBar(final int id, final int data) {
		if (id == CHOICE) {
			this.choice = data;
			super.onCraftMatrixChanged(this.inputs);
		}
	}

	@Override
	protected boolean accepts(final int index, final ItemStack stack) {
		return true;
	}

	@Override
	protected ItemStack createResult() {
		// The client may hear of a choice before it has the block.
		return this.choice < 0 || this.choice >= this.results.size() ? null : this.results.get(this.choice).copy();
	}

	/** After one is taken, the next one looks the same, so the server would not send it. */
	@Override
	protected boolean isClear() {
		return true;
	}

	/** The next one of the same block becomes the same. */
	@Override
	protected void onTaken(final EntityPlayer player) {
		this.inputs.decrStackSize(0, 1);
		if (!this.world.isRemote && this.lastSound != this.world.getTotalWorldTime()) {
			this.lastSound = this.world.getTotalWorldTime();
			this.world.playSoundEffect(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5, ExtraSounds.STONECUTTER_TAKE, 1.0F, 1.0F);
		}
	}

	@Override
	protected boolean isWanted(final ItemStack stack) {
		return !Stonecutting.of(stack).isEmpty();
	}
}
