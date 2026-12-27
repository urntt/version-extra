package com.urntt.versionextra.hand;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;

/** What is in the hands of players. Vanilla only has one hand; urntt/version-forge gives players who have both mods a second one. */
public class Hands {
	private static final String VERSION_FORGE = "version";

	private static Hands hands = new Hands();

	protected Hands() {
	}

	/** Called once Forge knows which mods there are. */
	public static void find() {
		if (!Loader.isModLoaded(VERSION_FORGE)) {
			return;
		}
		try {
			hands = new VersionForgeHands();
		} catch (ReflectiveOperationException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("This version of urntt/version-forge does not fit, so its offhand holds no shields", e);
		}
	}

	public static Hands get() {
		return hands;
	}

	/** Whether {@code player} can hold something in the offhand. */
	public boolean hasOffhand(final EntityPlayer player) {
		return false;
	}

	/** What {@code player} holds in the offhand, or {@code null}. */
	public ItemStack offhand(final EntityPlayer player) {
		return null;
	}

	public void setOffhand(final EntityPlayer player, final ItemStack stack) {
		throw new IllegalStateException("There is no offhand");
	}

	/** Whether the item that {@code player} uses, or used last, is in the offhand. */
	public boolean usesOffhand(final EntityPlayer player) {
		return false;
	}

	/** Whether {@code player} swings the offhand, or swung it last. */
	public boolean swingsOffhand(final EntityPlayer player) {
		return false;
	}

	/** What is in the hand that {@code player} swings, or swung last. */
	public ItemStack swung(final EntityPlayer player) {
		return player.inventory.getCurrentItem();
	}

	/** What is in the hand with which {@code player} uses an item. */
	public ItemStack used(final EntityPlayer player) {
		return player.inventory.getCurrentItem();
	}

	/** Whether the main hand of {@code player} is the left one; only clients know. */
	public boolean isLeftHanded(final EntityPlayer player) {
		return false;
	}

	/** Whether the hand that is being drawn is a left one. */
	public boolean drawsLeft() {
		return false;
	}

	/** Whether that is the offhand of {@code player}. */
	public final boolean drawsOffhand(final EntityPlayer player) {
		return this.drawsLeft() != this.isLeftHanded(player);
	}

	/** How long {@code player} still uses the item in the hand that is being drawn. */
	public int drawnUseCount(final EntityPlayer player) {
		return ItemUse.remainingTicks(player);
	}

	/** How far the hand that is being drawn swings, from 0 to 1. */
	@SideOnly(Side.CLIENT)
	public float drawnSwing(final EntityPlayer player, final float partialTicks) {
		return player.getSwingProgress(partialTicks);
	}

	/** Whether {@code player} swings the left hand. */
	public final boolean swingsLeft(final EntityPlayer player) {
		return this.swingsOffhand(player) != this.isLeftHanded(player);
	}

	/** Whether the item that {@code player} uses is in the left hand. */
	public final boolean usesLeft(final EntityPlayer player) {
		return this.usesOffhand(player) != this.isLeftHanded(player);
	}

	/** Empties the hand with which {@code player} uses an item, after the item broke. */
	public final void emptyUsed(final EntityPlayer player) {
		if (this.usesOffhand(player)) {
			this.setOffhand(player, null);
		} else {
			player.destroyCurrentEquippedItem();
		}
	}
}
