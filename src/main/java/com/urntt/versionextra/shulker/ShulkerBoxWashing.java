package com.urntt.versionextra.shulker;

import com.urntt.versionextra.item.Dyeable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Takes the color off a shulker box in a cauldron with water ({@code shulkerBoxInteraction}). */
public final class ShulkerBoxWashing {
	private ShulkerBoxWashing() {
	}

	/** Called on the server. */
	public static boolean wash(final World world, final BlockPos pos, final IBlockState cauldron, final EntityPlayer player) {
		ItemStack box = player.inventory.getCurrentItem();
		int water = cauldron.getValue(BlockCauldron.LEVEL);
		if (box == null || water == 0 || !(Block.getBlockFromItem(box.getItem()) instanceof BlockShulkerBox)
				|| ((BlockShulkerBox) Block.getBlockFromItem(box.getItem())).color() == null) {
			return false;
		}
		ItemStack washed = Dyeable.of(box).withColor(box, null);
		if (!player.capabilities.isCreativeMode) {
			player.inventory.setInventorySlotContents(player.inventory.currentItem, washed);
		} else if (!player.inventory.addItemStackToInventory(washed)) {
			player.dropPlayerItemWithRandomChoice(washed, false);
		}
		if (player instanceof EntityPlayerMP) {
			((EntityPlayerMP) player).sendContainerToPlayer(player.inventoryContainer);
		}
		Blocks.cauldron.setWaterLevel(world, pos, cauldron, water - 1);
		return true;
	}
}
