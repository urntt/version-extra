package com.urntt.versionextra.crossbow;

import com.urntt.versionextra.arrow.Ammunition;
import com.urntt.versionextra.client.crossbow.CrossbowModels;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A bow that is loaded first and shoots at a click ({@code CrossbowItem}). {@link CrossbowShots} has what happens then. */
public final class ItemCrossbow extends Item {
	private static final int USES = 465;
	private static final int ENCHANTABILITY = 1;
	private static final int USE_TICKS = 72000;
	private static final int TICKS_PER_SECOND = 20;
	private static final float LOADING_SECONDS = 1.25F;
	private static final float QUICKER_SECONDS = 0.25F;
	/** At which part of the time the sounds come. */
	private static final float START = 0.2F;
	private static final float MIDDLE = 0.5F;
	private static final float VOLUME = 0.5F;
	private static final String[] QUICK_SOUNDS = {ExtraSounds.CROSSBOW_QUICK_CHARGE_1, ExtraSounds.CROSSBOW_QUICK_CHARGE_2,
			ExtraSounds.CROSSBOW_QUICK_CHARGE_3};

	public ItemCrossbow() {
		this.setMaxStackSize(1);
		this.setMaxDamage(USES);
		this.setCreativeTab(CreativeTabs.tabCombat);
	}

	public static boolean isCrossbow(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemCrossbow;
	}

	/** Whether {@code stack} is one that is ready to shoot. */
	public static boolean isLoaded(final ItemStack stack) {
		return isCrossbow(stack) && CrossbowLoad.isLoaded(stack);
	}

	/** Which part of the loading is done after {@code ticks}: 1 or more once it is over. */
	public static float progress(final ItemStack crossbow, final int ticks) {
		return (float) ticks / loadingTicks(crossbow);
	}

	public static int loadingTicks(final ItemStack crossbow) {
		float seconds = Math.max(LOADING_SECONDS - QUICKER_SECONDS * ExtraEnchantment.QUICK_CHARGE.level(crossbow), 0.0F);
		return (int) (seconds * TICKS_PER_SECOND);
	}

	@Override
	public ItemStack onItemRightClick(final ItemStack crossbow, final World world, final EntityPlayer player) {
		if (CrossbowLoad.isLoaded(crossbow)) {
			if (!world.isRemote) {
				CrossbowShots.shoot(player, crossbow);
			}
		} else if (Ammunition.nextForCrossbow(player) != null) {
			player.setItemInUse(crossbow, this.getMaxItemUseDuration(crossbow));
		}
		return crossbow;
	}

	@Override
	public int getMaxItemUseDuration(final ItemStack crossbow) {
		return USE_TICKS;
	}

	@Override
	public void onUsingTick(final ItemStack crossbow, final EntityPlayer player, final int remainingTicks) {
		if (player.worldObj.isRemote) {
			return;
		}
		int ticks = this.getMaxItemUseDuration(crossbow) - remainingTicks;
		float before = progress(crossbow, ticks - 1);
		float now = progress(crossbow, ticks);
		int quickCharge = ExtraEnchantment.QUICK_CHARGE.level(crossbow);
		if (now >= START && !(before >= START)) {
			ExtraSounds.play(player, quickCharge == 0 ? ExtraSounds.CROSSBOW_LOADING_START
					: QUICK_SOUNDS[Math.min(quickCharge, QUICK_SOUNDS.length) - 1], VOLUME, 1.0F);
		}
		if (now >= MIDDLE && !(before >= MIDDLE) && quickCharge == 0) {
			ExtraSounds.play(player, ExtraSounds.CROSSBOW_LOADING_MIDDLE, VOLUME, 1.0F);
		}
		if (now >= 1.0F && !CrossbowLoad.isLoaded(crossbow) && load(crossbow, player)) {
			ExtraSounds.play(player, ExtraSounds.CROSSBOW_LOADING_END, 1.0F, 1.0F / (player.getRNG().nextFloat() * 0.5F + 1.0F) + 0.2F);
		}
	}

	/** The newer game counts the tick in which the player lets go, too. */
	@Override
	public void onPlayerStoppedUsing(final ItemStack crossbow, final World world, final EntityPlayer player, final int remainingTicks) {
		this.onUsingTick(crossbow, player, remainingTicks);
	}

	/** Answers with whether there was something to load. */
	private static boolean load(final ItemStack crossbow, final EntityPlayer player) {
		ItemStack ammunition = Ammunition.nextForCrossbow(player);
		if (ammunition == null) {
			return false;
		}
		List<CrossbowLoad.Projectile> projectiles = new ArrayList<>();
		for (int index = 0; index < 1 + 2 * ExtraEnchantment.MULTISHOT.level(crossbow); index++) {
			ItemStack one = ammunition.copy();
			one.stackSize = 1;
			projectiles.add(new CrossbowLoad.Projectile(one, player.capabilities.isCreativeMode || index > 0));
		}
		if (!player.capabilities.isCreativeMode) {
			Ammunition.use(player, ammunition);
		}
		CrossbowLoad.set(crossbow, projectiles);
		return true;
	}

	/** Only wear does not lower the hand. */
	@Override
	public boolean shouldCauseReequipAnimation(final ItemStack before, final ItemStack after, final boolean hasSlotChanged) {
		return hasSlotChanged || before.getItem() != after.getItem() || !ItemStack.areItemStackTagsEqual(before, after);
	}

	@Override
	public int getItemEnchantability() {
		return ENCHANTABILITY;
	}

	/** For who else holds it: which of them draws it does not depend on the item alone. */
	@SideOnly(Side.CLIENT)
	@Override
	public ModelResourceLocation getModel(final ItemStack crossbow, final EntityPlayer holder, final int remainingTicks) {
		return CrossbowModels.of(crossbow, remainingTicks);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public void addInformation(final ItemStack crossbow, final EntityPlayer player, final List<String> tooltip, final boolean isAdvanced) {
		List<CrossbowLoad.Projectile> projectiles = CrossbowLoad.of(crossbow);
		int start = 0;
		for (int end = 1; end <= projectiles.size(); end++) {
			if (end == projectiles.size() || !projectiles.get(end).matches(projectiles.get(start))) {
				addProjectile(projectiles.get(start).stack, end - start, player, tooltip);
				start = end;
			}
		}
	}

	@SideOnly(Side.CLIENT)
	private static void addProjectile(final ItemStack projectile, final int count, final EntityPlayer player, final List<String> tooltip) {
		tooltip.add(EnumChatFormatting.WHITE + (count == 1
				? StatCollector.translateToLocalFormatted("item.version-extra.crossbow.projectile.single", projectile.getChatComponent().getFormattedText())
				: StatCollector.translateToLocalFormatted("item.version-extra.crossbow.projectile.multiple", count, projectile.getDisplayName())));
		List<String> details = new ArrayList<>();
		projectile.getItem().addInformation(projectile, player, details, false);
		details.forEach(line -> tooltip.add("  " + EnumChatFormatting.GRAY + line));
	}

	@Override
	public void getSubItems(final Item item, final CreativeTabs tab, final List<ItemStack> stacks) {
		stacks.add(new ItemStack(item));
		ExtraEnchantment.addBooks(item, stacks, tab == null);
	}
}
