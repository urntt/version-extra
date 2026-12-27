package com.urntt.versionextra.shulker;

import com.urntt.versionextra.block.Stacks;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A shulker box as an item. 1.8.9 puts what is in this tag into every block that it places. */
public final class ItemShulkerBox extends ItemBlock {
	private static final String BLOCK_TAG = "BlockEntityTag";
	private static final int MOST_LISTED = 5;

	/** Used by Forge. */
	public ItemShulkerBox(final Block block) {
		super(block);
		this.setMaxStackSize(1);
	}

	/** Puts what is in {@code box} and its name into {@code item}. */
	static void fill(final ItemStack item, final TileEntityShulkerBox box) {
		if (!box.isEmpty()) {
			ItemStack[] stacks = new ItemStack[TileEntityShulkerBox.SLOTS];
			Arrays.setAll(stacks, box::getStackInSlot);
			NBTTagCompound tag = new NBTTagCompound();
			Stacks.write(tag, stacks);
			item.setTagInfo(BLOCK_TAG, tag);
		}
		if (box.hasCustomName()) {
			item.setStackDisplayName(box.getName());
		}
	}

	/** What is in {@code item}. */
	public static List<ItemStack> contents(final ItemStack item) {
		ItemStack[] stacks = new ItemStack[TileEntityShulkerBox.SLOTS];
		if (item.hasTagCompound() && item.getTagCompound().hasKey(BLOCK_TAG, Constants.NBT.TAG_COMPOUND)) {
			Stacks.read(item.getTagCompound().getCompoundTag(BLOCK_TAG), stacks);
		}
		return Arrays.stream(stacks).filter(Objects::nonNull).collect(Collectors.toList());
	}

	@SideOnly(Side.CLIENT)
	@Override
	public void addInformation(final ItemStack item, final EntityPlayer player, final List<String> tooltip, final boolean advanced) {
		super.addInformation(item, player, tooltip, advanced);
		List<ItemStack> contents = contents(item);
		contents.stream().limit(MOST_LISTED).forEach(stack -> tooltip.add(EnumChatFormatting.WHITE
				+ StatCollector.translateToLocalFormatted("container.version-extra.shulker_box.item_count", stack.stackSize, stack.getDisplayName())));
		if (contents.size() > MOST_LISTED) {
			tooltip.add(EnumChatFormatting.WHITE.toString() + EnumChatFormatting.ITALIC
					+ StatCollector.translateToLocalFormatted("container.version-extra.shulker_box.more_items", contents.size() - MOST_LISTED));
		}
	}
}
