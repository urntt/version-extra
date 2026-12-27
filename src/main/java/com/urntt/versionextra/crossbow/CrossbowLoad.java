package com.urntt.versionextra.crossbow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** What a crossbow has loaded ({@code ChargedProjectiles}). */
public final class CrossbowLoad {
	private static final String SAVED = "ChargedProjectiles";
	private static final String SAVED_FREE = "Intangible";
	private static final int COMPOUND = 10;

	private CrossbowLoad() {
	}

	/** One arrow or firework rocket. */
	public static final class Projectile {
		public final ItemStack stack;
		/** Whether nobody paid for it, so that it cannot be picked up. */
		public final boolean isFree;

		public Projectile(final ItemStack stack, final boolean isFree) {
			this.stack = stack;
			this.isFree = isFree;
		}

		public boolean isRocket() {
			return this.stack.getItem() == Items.fireworks;
		}

		/** Whether the two are the same in everything. */
		public boolean matches(final Projectile other) {
			return this.isFree == other.isFree && ItemStack.areItemStacksEqual(this.stack, other.stack);
		}
	}

	public static List<Projectile> of(final ItemStack crossbow) {
		List<Projectile> projectiles = new ArrayList<>();
		if (crossbow.hasTagCompound()) {
			NBTTagList saved = crossbow.getTagCompound().getTagList(SAVED, COMPOUND);
			for (int index = 0; index < saved.tagCount(); index++) {
				ItemStack stack = ItemStack.loadItemStackFromNBT(saved.getCompoundTagAt(index));
				if (stack != null) {
					projectiles.add(new Projectile(stack, saved.getCompoundTagAt(index).getBoolean(SAVED_FREE)));
				}
			}
		}
		return projectiles;
	}

	public static boolean isLoaded(final ItemStack crossbow) {
		return !of(crossbow).isEmpty();
	}

	static void set(final ItemStack crossbow, final List<Projectile> projectiles) {
		if (!crossbow.hasTagCompound()) {
			crossbow.setTagCompound(new NBTTagCompound());
		}
		NBTTagList saved = new NBTTagList();
		for (Projectile projectile : projectiles) {
			NBTTagCompound tag = projectile.stack.writeToNBT(new NBTTagCompound());
			tag.setBoolean(SAVED_FREE, projectile.isFree);
			saved.appendTag(tag);
		}
		crossbow.getTagCompound().setTag(SAVED, saved);
	}

	/** Empties {@code crossbow}, and answers with what it had. */
	static List<Projectile> take(final ItemStack crossbow) {
		List<Projectile> projectiles = of(crossbow);
		if (!projectiles.isEmpty()) {
			crossbow.getTagCompound().removeTag(SAVED);
			if (crossbow.getTagCompound().hasNoTags()) {
				crossbow.setTagCompound(null);
			}
		}
		return projectiles;
	}
}
