package com.urntt.versionextra.record;

import com.urntt.versionextra.item.ExtraItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The discs that mobs drop when a player kills them in the right way (the loot tables of ghasts and zombies). */
public final class DiscDrops {
	@SubscribeEvent
	public void onDrops(final LivingDropsEvent event) {
		EntityLivingBase dead = event.entityLiving;
		if (!event.recentlyHit || !dead.worldObj.getGameRules().getBoolean("doMobLoot")) {
			return;
		}
		if (dead instanceof EntityGhast && isFireball(event.source)) {
			add(event, MusicDisc.TEARS);
		} else if (isJockey(dead)) {
			add(event, MusicDisc.LAVA_CHICKEN);
		}
	}

	/** Whether it was the fireball itself, and not its explosion. */
	private static boolean isFireball(final DamageSource source) {
		return source.isProjectile() && source.getSourceOfDamage() instanceof EntityLargeFireball;
	}

	/** Whether it is a small zombie on a chicken. Villagers and pigmen have loot tables of their own. */
	private static boolean isJockey(final Entity dead) {
		return dead instanceof EntityZombie && !(dead instanceof EntityPigZombie) && !((EntityZombie) dead).isVillager()
				&& ((EntityZombie) dead).isChild() && dead.ridingEntity instanceof EntityChicken;
	}

	private static void add(final LivingDropsEvent event, final MusicDisc disc) {
		Entity dead = event.entityLiving;
		EntityItem item = new EntityItem(dead.worldObj, dead.posX, dead.posY, dead.posZ, new ItemStack(ExtraItems.musicDisc(disc)));
		item.setDefaultPickupDelay();
		event.drops.add(item);
	}
}
