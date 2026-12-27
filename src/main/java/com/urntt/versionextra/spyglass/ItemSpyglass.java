package com.urntt.versionextra.spyglass;

import com.urntt.versionextra.hand.ItemUse;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** A spyglass ({@code SpyglassItem}). What the player sees through it is the client's business. */
public final class ItemSpyglass extends Item {
	/** The longest that one can look through it at a time, in ticks. */
	private static final int LONGEST_USE = 1200;

	public ItemSpyglass() {
		this.setMaxStackSize(1);
		this.setCreativeTab(CreativeTabs.tabTools);
	}

	/** Whether {@code player} looks through a spyglass. */
	public static boolean isScoping(final EntityPlayer player) {
		ItemStack used = ItemUse.stack(player);
		return used != null && used.getItem() instanceof ItemSpyglass;
	}

	@Override
	public int getMaxItemUseDuration(final ItemStack stack) {
		return LONGEST_USE;
	}

	/** Each player's own client plays the sounds for them, and the server does so for the others. */
	@Override
	public ItemStack onItemRightClick(final ItemStack stack, final World world, final EntityPlayer player) {
		player.playSound(ExtraSounds.SPYGLASS_USE, 1.0F, 1.0F);
		player.setItemInUse(stack, this.getMaxItemUseDuration(stack));
		return stack;
	}

	@Override
	public ItemStack onItemUseFinish(final ItemStack stack, final World world, final EntityPlayer player) {
		player.playSound(ExtraSounds.SPYGLASS_STOP, 1.0F, 1.0F);
		return stack;
	}

	@Override
	public void onPlayerStoppedUsing(final ItemStack stack, final World world, final EntityPlayer player, final int remaining) {
		player.playSound(ExtraSounds.SPYGLASS_STOP, 1.0F, 1.0F);
	}
}
