package com.urntt.versionextra.bundle;

import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** A bundle, which holds a stack's worth of items ({@code BundleItem}). Players who use it drop one stack after the other. */
public final class ItemBundle extends Item {
	private static final int LONGEST_USE = 200;
	private static final int TICKS_BEFORE_SECOND = 10;
	private static final int TICKS_EACH = 2;
	private static final float VOLUME = 0.8F;

	public ItemBundle() {
		this.setMaxStackSize(1);
		this.setCreativeTab(CreativeTabs.tabTools);
	}

	public static boolean isBundle(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemBundle;
	}

	@Override
	public int getMaxItemUseDuration(final ItemStack stack) {
		return LONGEST_USE;
	}

	@Override
	public ItemStack onItemRightClick(final ItemStack stack, final World world, final EntityPlayer player) {
		player.setItemInUse(stack, LONGEST_USE);
		return stack;
	}

	@Override
	public void onUsingTick(final ItemStack stack, final EntityPlayer player, final int remainingTicks) {
		if (remainingTicks == LONGEST_USE || remainingTicks < LONGEST_USE - TICKS_BEFORE_SECOND && remainingTicks % TICKS_EACH == 0) {
			drop(player, stack);
		}
	}

	private static void drop(final EntityPlayer player, final ItemStack bundle) {
		BundleContents contents = BundleContents.of(bundle);
		ItemStack stack = contents.remove(BundleChoice.NONE);
		if (stack == null) {
			return;
		}
		contents.save(bundle);
		BundleClicks.play(player, ExtraSounds.BUNDLE_REMOVE);
		World world = player.worldObj;
		if (world.isRemote) {
			player.swingItem();
			return;
		}
		player.dropItem(stack, false, true);
		BlockPos pos = new BlockPos(player);
		world.playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ExtraSounds.BUNDLE_DROP, VOLUME, ExtraSounds.anyPitch(player));
	}
}
