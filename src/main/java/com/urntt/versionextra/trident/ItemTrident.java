package com.urntt.versionextra.trident;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.item.ItemMeleeWeapon;
import com.urntt.versionextra.projectile.Throwing;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.world.World;

/** A weapon to stab with and to throw ({@code TridentItem}). With Riptide, it takes its holder along instead: see {@link SpinAttack}. */
public final class ItemTrident extends ItemMeleeWeapon {
	/** What it adds to the damage of an empty hand. */
	public static final double DAMAGE = 8.0;
	/** By how many attacks a second it is slower than an empty hand. */
	public static final double SLOWER = 2.9;
	private static final int USES = 250;
	private static final int ENCHANTABILITY = 1;
	private static final int USE_TICKS = 72000;
	/** How long it has to be held up before it can be thrown. */
	private static final int LEAST_TICKS = 10;
	private static final float SPEED = 2.5F;
	/** How far below the eyes it starts. */
	private static final double DROP = 0.1F;
	private static final String[] RIPTIDE_SOUNDS = {ExtraSounds.TRIDENT_RIPTIDE_1, ExtraSounds.TRIDENT_RIPTIDE_2, ExtraSounds.TRIDENT_RIPTIDE_3};

	public ItemTrident() {
		super(DAMAGE, USES, ENCHANTABILITY);
	}

	public static boolean isTrident(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemTrident;
	}

	@Override
	public ItemStack onItemRightClick(final ItemStack trident, final World world, final EntityPlayer player) {
		if (!isWornOut(trident) && (ExtraEnchantment.RIPTIDE.level(trident) == 0 || player.isWet())) {
			player.setItemInUse(trident, this.getMaxItemUseDuration(trident));
		}
		return trident;
	}

	/** One more use would break it. */
	private static boolean isWornOut(final ItemStack trident) {
		return trident.isItemStackDamageable() && trident.getItemDamage() >= trident.getMaxDamage();
	}

	@Override
	public int getMaxItemUseDuration(final ItemStack trident) {
		return USE_TICKS;
	}

	/** Called on the server, and on the client of {@code player}. */
	@Override
	public void onPlayerStoppedUsing(final ItemStack trident, final World world, final EntityPlayer player, final int remainingTicks) {
		int riptide = ExtraEnchantment.RIPTIDE.level(trident);
		if (USE_TICKS - remainingTicks < LEAST_TICKS || isWornOut(trident) || riptide > 0 && (!player.isWet() || player.isRiding())) {
			return;
		}
		player.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(this)]);
		if (!world.isRemote && !player.capabilities.isCreativeMode) {
			trident.attemptDamageItem(1, player.getRNG());
		}
		if (riptide > 0) {
			SpinAttack.start(player, riptide);
			if (!world.isRemote) {
				ExtraSounds.play(player, RIPTIDE_SOUNDS[Math.min(riptide, RIPTIDE_SOUNDS.length) - 1], 1.0F, 1.0F);
			}
		} else if (!world.isRemote) {
			launch(player, trident);
		}
	}

	private static void launch(final EntityPlayer player, final ItemStack trident) {
		ItemStack one = trident.copy();
		one.stackSize = 1;
		EntityTrident thrown = new EntityTrident(player.worldObj, player.posX, player.posY + player.getEyeHeight() - DROP, player.posZ, one, player);
		if (player.capabilities.isCreativeMode) {
			thrown.keepForCreative();
		} else {
			trident.stackSize--;
			if (trident.stackSize <= 0) {
				Hands.get().emptyUsed(player);
			}
		}
		Throwing.launch(thrown, player, SPEED);
		player.worldObj.spawnEntityInWorld(thrown);
		ExtraSounds.play(thrown, ExtraSounds.TRIDENT_THROW, 1.0F, 1.0F);
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return EnumRarity.RARE;
	}
}
