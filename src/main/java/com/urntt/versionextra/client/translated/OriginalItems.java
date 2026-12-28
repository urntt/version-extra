package com.urntt.versionextra.client.translated;

import com.urntt.versionextra.block.Dyes;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.block.Stacks;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.potion.ExtraPotion;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * Finds out which items ViaVersion, ViaBackwards, and ViaRewind have turned into others, because 1.8.9 lacks them, and makes them
 * the mod's items again. That is only for the eyes: what the server gets to hear about is still the item that it sent.
 */
public final class OriginalItems {
	/** Has the item that the server sent, in the data of the one that it was. */
	private static final String SENT = "VersionExtraSent";
	private static final String VIA = "|";
	private static final String NAMESPACE = "minecraft:";
	private static final String DISPLAY = "display";
	private static final String NAME = "Name";
	private static final String COLOR = "color";
	/** Tell that the name is not the player's, but tells what the item was. */
	private static final String[] ADDED_NAMES = {"|customName", "|added_custom_name"};
	private static final String TRIM = "Trim";
	private static final String POTION = "Potion";
	private static final String ENCHANTMENTS = "ench";
	private static final String STORED_ENCHANTMENTS = "StoredEnchantments";
	private static final String ID = "id";
	/** What ViaRewind adds to the metadata of a potion that is thrown; for one that it does not know, that is all there is. */
	private static final int UNKNOWN_SPLASH = 8192;
	private static final int STRING = 8;
	private static final int COMPOUND = 10;

	private OriginalItems() {
	}

	/**
	 * What {@code stack} is to be shown as: the item that it was, which stays the same object as long as {@code stack} does, or
	 * {@code stack} itself. For the player's own items, of which the game has to know what the server takes them for.
	 */
	public static ItemStack shown(final ItemStack stack) {
		return stack == null || !stack.hasTagCompound() ? stack : ((ShownStack) (Object) stack).versionextra$shown();
	}

	/** The item that {@code stack} was, or {@code null} if nobody has changed it. Its data stays the same. */
	public static ItemStack find(final ItemStack stack) {
		NBTTagCompound tag = stack.getTagCompound();
		if (tag == null || tag.hasKey(SENT)) {
			return null;
		}
		ItemStack original = item(stack, tag);
		if (original == null && stack.getItem() == Items.potionitem) {
			original = potion(stack, tag);
		} else if (original == null && stack.getItem() == Items.enchanted_book) {
			original = book(stack, tag);
		}
		if (original != null) {
			NBTTagCompound sent = new NBTTagCompound();
			stack.writeToNBT(sent);
			original.getTagCompound().setTag(SENT, sent);
		}
		return original;
	}

	/** What the server knows {@code stack} as. */
	public static ItemStack sent(final ItemStack stack) {
		if (stack == null || !stack.hasTagCompound() || !stack.getTagCompound().hasKey(SENT, COMPOUND)) {
			return stack;
		}
		ItemStack sent = ItemStack.loadItemStackFromNBT(stack.getTagCompound().getCompoundTag(SENT));
		if (sent != null) {
			sent.stackSize = stack.stackSize;
		}
		return sent;
	}

	private static ItemStack item(final ItemStack stack, final NBTTagCompound tag) {
		ViaTags via = ViaTags.of(tag);
		if (via == null) {
			return null;
		}
		Item item = ExtraItems.all().get(via.name);
		Block block = ExtraBlocks.all().get(via.name);
		if (item == null && block == null) {
			return null;
		}
		item = item == null ? Item.getItemFromBlock(block) : item;
		// The metadata of others is that of what they became.
		int data = item.isDamageable() ? via.data(tag, stack.getItemDamage()) : ExtraBlocks.isColored(block) ? stack.getItemDamage() : 0;
		ItemStack original = new ItemStack(item, stack.stackSize, data);
		original.setTagCompound(cleaned(tag));
		OriginalEnchantments.restore(original.getTagCompound(), ENCHANTMENTS);
		return original;
	}

	private static ItemStack book(final ItemStack stack, final NBTTagCompound tag) {
		if (!isFromVia(tag)) {
			return null;
		}
		ItemStack original = new ItemStack(stack.getItem(), stack.stackSize, stack.getItemDamage());
		original.setTagCompound(cleaned(tag));
		OriginalEnchantments.restore(original.getTagCompound(), STORED_ENCHANTMENTS);
		return original;
	}

	private static ItemStack potion(final ItemStack stack, final NBTTagCompound tag) {
		ExtraPotion potion = tag.hasKey(POTION, STRING) ? ExtraPotion.named(withoutNamespace(tag.getString(POTION))) : null;
		if (potion == null) {
			return null;
		}
		boolean isSplash = ItemPotion.isSplash(stack.getMetadata()) || stack.getMetadata() == UNKNOWN_SPLASH;
		ItemStack original = new ItemStack(Items.potionitem, stack.stackSize,
				potion.metadata(isSplash, withoutNamespace(tag.getString(POTION))));
		original.setTagCompound(cleaned(tag));
		return original;
	}

	private static boolean isFromVia(final NBTTagCompound tag) {
		return tag.getKeySet().stream().anyMatch(key -> key.contains(VIA));
	}

	/** The data without what ViaVersion and its family have added or renamed. */
	private static NBTTagCompound cleaned(final NBTTagCompound tag) {
		NBTTagCompound cleaned = (NBTTagCompound) tag.copy();
		NBTTagCompound display = cleaned.getCompoundTag(DISPLAY);
		if (hasAddedName(cleaned) || hasAddedName(display)) {
			display.removeTag(NAME);
			// The color of the leather that an elytra becomes.
			display.removeTag(COLOR);
		}
		for (String key : new ArrayList<>(cleaned.getKeySet())) {
			if (key.endsWith(VIA + TRIM) && !cleaned.hasKey(TRIM)) {
				cleaned.setTag(TRIM, cleaned.getTag(key));
			}
		}
		NBTTagList items = cleaned.getTagList(Stacks.ITEMS, COMPOUND);
		for (int index = 0; index < items.tagCount(); index++) {
			NewerNames.replace(items.getCompoundTagAt(index));
		}
		return cleaned;
	}

	private static boolean hasAddedName(final NBTTagCompound tag) {
		for (String key : tag.getKeySet()) {
			for (String added : ADDED_NAMES) {
				if (key.endsWith(added)) {
					return true;
				}
			}
		}
		return false;
	}

	static String withoutNamespace(final String name) {
		return name.startsWith(NAMESPACE) ? name.substring(NAMESPACE.length()) : name;
	}
}
