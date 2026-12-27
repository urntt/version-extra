package com.urntt.versionextra;

import com.urntt.versionextra.height.HeightRange;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** What only happens on one side: nothing on a dedicated server. */
public class CommonProxy {
	private static final int OVERWORLD = 0;

	public void preInit() {
	}

	public void init() {
	}

	public void postInit() {
	}

	/** How far down and up {@code world}, which is just being made, has blocks: further than in 1.8.9 only in the overworld. */
	public HeightRange heights(final World world) {
		return !world.isRemote && isOverworld(world) ? HeightRange.NEWER : HeightRange.OLD;
	}

	protected static boolean isOverworld(final World world) {
		return world.provider != null && world.provider.getDimensionId() == OVERWORLD;
	}

	/** The screen that shows {@code window}. Only clients open some. */
	public Object createScreen(final Container window) {
		return null;
	}

	/** Shows a puff of a campfire's smoke; {@code isGoingOut} if someone puts it out. */
	public void showCampfireSmoke(final World world, final BlockPos pos, final boolean isSignal, final boolean isGoingOut) {
	}

	/** Called on a network thread when the server lets the player not use {@code item} for {@code ticks}. */
	public void startCooldown(final Item item, final int ticks) {
	}

	/** Called on a network thread when something in the hand of an entity broke. */
	public void showBrokenItem(final int entityId, final ItemStack stack) {
	}

	/** Called on a network thread when a totem saved an entity. */
	public void showTotem(final int entityId) {
	}

	/** Called on a network thread when wind burst at {@code center}. */
	public void showGusts(final Vec3 center, final boolean areMany) {
	}

	/** Called on a network thread when a mace raised dust from the block at {@code ground}. */
	public void showSmash(final BlockPos ground) {
	}

	/** Called on a network thread when the spear that an entity holds out hit something. */
	public void showSpearHit(final int entityId) {
	}

	/** Called on a network thread when an explosion adds {@code push} to the player's motion. */
	public void pushPlayer(final Vec3 push) {
	}
}
