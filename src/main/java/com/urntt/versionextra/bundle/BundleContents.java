package com.urntt.versionextra.bundle;

import com.urntt.versionextra.block.Stacks;
import com.urntt.versionextra.item.Nesting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import org.apache.commons.lang3.math.Fraction;

/** What is in a bundle, with what came in last first ({@code BundleContents}). It is full at a weight of 1, which a whole stack has. */
public final class BundleContents {
	private static final Fraction BUNDLE_WEIGHT = Fraction.getFraction(1, 16);
	private static final int MOST_SHOWN = 12;
	private static final int ROW = 4;

	private final List<ItemStack> stacks = new ArrayList<>();
	private Fraction weight = Fraction.ZERO;

	private BundleContents() {
	}

	public static BundleContents of(final ItemStack bundle) {
		BundleContents contents = new BundleContents();
		if (bundle.hasTagCompound()) {
			NBTTagList items = bundle.getTagCompound().getTagList(Stacks.ITEMS, Constants.NBT.TAG_COMPOUND);
			for (int index = 0; index < items.tagCount(); index++) {
				ItemStack stack = ItemStack.loadItemStackFromNBT(items.getCompoundTagAt(index));
				if (stack != null) {
					contents.stacks.add(stack);
					contents.weight = plus(contents.weight, weightOf(stack));
				}
			}
		}
		return contents;
	}

	/** Puts this into {@code bundle}, in place of what is in it. */
	public void save(final ItemStack bundle) {
		NBTTagCompound tag = bundle.hasTagCompound() ? bundle.getTagCompound() : new NBTTagCompound();
		tag.removeTag(Stacks.ITEMS);
		if (!this.stacks.isEmpty()) {
			NBTTagList items = new NBTTagList();
			this.stacks.forEach(stack -> items.appendTag(stack.writeToNBT(new NBTTagCompound())));
			tag.setTag(Stacks.ITEMS, items);
		}
		// An empty bundle is the same as a new one.
		bundle.setTagCompound(tag.hasNoTags() ? null : tag);
	}

	/** How much of the bundle is full. */
	public Fraction weight() {
		return this.weight;
	}

	public boolean isFull() {
		return this.weight.compareTo(Fraction.ONE) >= 0;
	}

	public List<ItemStack> stacks() {
		return Collections.unmodifiableList(this.stacks);
	}

	/** How many stacks one can see and choose. The rest is only counted if there are too many for three rows of four. */
	public int shownStacks() {
		int count = this.stacks.size();
		int places = count > MOST_SHOWN ? MOST_SHOWN - 1 : MOST_SHOWN;
		int emptyPlaces = count % ROW == 0 ? 0 : ROW - count % ROW;
		return Math.min(count, places - emptyPlaces);
	}

	private static Fraction weightOfOne(final ItemStack stack) {
		return ItemBundle.isBundle(stack) ? plus(of(stack).weight, BUNDLE_WEIGHT) : Fraction.getFraction(1, stack.getMaxStackSize());
	}

	private static Fraction weightOf(final ItemStack stack) {
		return weightOfOne(stack).multiplyBy(Fraction.getFraction(stack.stackSize, 1)).reduce();
	}

	private static Fraction plus(final Fraction one, final Fraction other) {
		return one.add(other).reduce();
	}

	/** How many items of {@code stack} still go in. */
	int room(final ItemStack stack) {
		return Nesting.fits(stack) ? Math.max(0, Fraction.ONE.subtract(this.weight).divideBy(weightOfOne(stack)).intValue()) : 0;
	}

	/** Moves as many items of {@code stack} in as there is room for, and returns their number. */
	int insert(final ItemStack stack) {
		int count = Math.min(stack.stackSize, this.room(stack));
		if (count == 0) {
			return 0;
		}
		ItemStack moved = stack.splitStack(count);
		this.weight = plus(this.weight, weightOf(moved));
		for (ItemStack other : this.stacks) {
			if (moved.isStackable() && other.isItemEqual(moved) && ItemStack.areItemStackTagsEqual(other, moved)) {
				moved.stackSize += other.stackSize;
				this.stacks.remove(other);
				break;
			}
		}
		this.stacks.add(0, moved);
		return count;
	}

	/** Takes out the stack at {@code index}, or the first one if there is none. */
	ItemStack remove(final int index) {
		if (this.stacks.isEmpty()) {
			return null;
		}
		ItemStack stack = this.stacks.remove(index >= 0 && index < this.stacks.size() ? index : 0);
		this.weight = this.weight.subtract(weightOf(stack)).reduce();
		return stack;
	}
}
