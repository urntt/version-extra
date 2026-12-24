package com.urntt.versionextra.totem;

import com.urntt.versionextra.hand.Hands;
import com.urntt.versionextra.item.ItemTotem;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.network.TotemMessage;
import java.util.function.Consumer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;

/** A totem of undying in a hand saves its holder from dying once ({@code LivingEntity.checkTotemDeathProtection}). */
public final class Totem {
	private static final float HEALTH_LEFT = 1.0F;

	private Totem() {
	}

	/** Whether {@code holder}, who has no health left, lives on. */
	public static boolean save(final EntityLivingBase holder, final DamageSource source) {
		if (source.canHarmInCreative() || !use(holder)) {
			return false;
		}
		holder.setHealth(HEALTH_LEFT);
		holder.clearActivePotions();
		holder.addPotionEffect(new PotionEffect(Potion.regeneration.id, 900, 1));
		holder.addPotionEffect(new PotionEffect(Potion.absorption.id, 100, 1));
		holder.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 800, 0));
		ExtraNetwork.sendToViewers(holder, new TotemMessage(holder));
		return true;
	}

	/** Takes a totem from {@code holder}'s hands, the main one first. */
	private static boolean use(final EntityLivingBase holder) {
		if (use(holder.getHeldItem(), left -> holder.setCurrentItemOrArmor(0, left))) {
			return true;
		}
		if (!(holder instanceof EntityPlayer) || !Hands.get().hasOffhand((EntityPlayer) holder)) {
			return false;
		}
		EntityPlayer player = (EntityPlayer) holder;
		return use(Hands.get().offhand(player), left -> Hands.get().setOffhand(player, left));
	}

	private static boolean use(final ItemStack stack, final Consumer<ItemStack> hand) {
		if (stack == null || !(stack.getItem() instanceof ItemTotem)) {
			return false;
		}
		stack.stackSize--;
		hand.accept(stack.stackSize > 0 ? stack : null);
		return true;
	}
}
