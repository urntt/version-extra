package com.urntt.versionextra.arrow;

import com.urntt.versionextra.item.ExtraItems;
import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IPosition;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** What shoots spectral arrows, and what they do. */
public final class SpectralArrows {
	private static final float FULL_CHARGE = 20.0F;
	private static final float LEAST_POWER = 0.1F;
	private static final float SPEED = 2.0F;
	private static final int FLAME_SECONDS = 100;
	/** Who may pick the arrow up. */
	private static final int EVERYONE = 1;
	private static final int CREATIVE = 2;

	private SpectralArrows() {
	}

	/** Called when all items exist. */
	public static void register() {
		MinecraftForge.EVENT_BUS.register(new SpectralArrows());
		BlockDispenser.dispenseBehaviorRegistry.putObject(ExtraItems.SPECTRAL_ARROW, new BehaviorProjectileDispense() {
			@Override
			protected IProjectile getProjectileEntity(final World world, final IPosition place) {
				EntityArrow arrow = new EntitySpectralArrow(world, place.getX(), place.getY(), place.getZ());
				arrow.canBePickedUp = EVERYONE;
				return arrow;
			}
		});
	}

	/** Shoots instead of the bow if a spectral arrow comes first, the way the bow does ({@code ItemBow.onPlayerStoppedUsing}). */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onShot(final ArrowLooseEvent event) {
		EntityPlayer player = event.entityPlayer;
		ItemStack ammunition = Ammunition.next(player);
		if (event.bow.getItem() != Items.bow || !Ammunition.isSpectral(ammunition)) {
			return;
		}
		event.setCanceled(true);
		float charge = event.charge / FULL_CHARGE;
		float power = Math.min((charge * charge + charge * 2.0F) / 3.0F, 1.0F);
		if (power < LEAST_POWER) {
			return;
		}
		World world = player.worldObj;
		EntityArrow arrow = new EntitySpectralArrow(world, player, power * SPEED);
		arrow.setIsCritical(power >= 1.0F);
		enchant(arrow, event.bow);
		event.bow.damageItem(1, player);
		world.playSoundAtEntity(player, "random.bow", 1.0F, 1.0F / (player.getRNG().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
		// Infinity only spares plain arrows.
		if (player.capabilities.isCreativeMode) {
			arrow.canBePickedUp = CREATIVE;
		} else {
			Ammunition.use(player, ammunition);
		}
		player.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(event.bow.getItem())]);
		if (!world.isRemote) {
			world.spawnEntityInWorld(arrow);
		}
	}

	/** Gives {@code arrow} what the enchantments of {@code bow} do. */
	public static void enchant(final EntityArrow arrow, final ItemStack bow) {
		int power = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, bow);
		if (power > 0) {
			arrow.setDamage(arrow.getDamage() + power * 0.5 + 0.5);
		}
		int punch = EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, bow);
		if (punch > 0) {
			arrow.setKnockbackStrength(punch);
		}
		if (EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, bow) > 0) {
			arrow.setFire(FLAME_SECONDS);
		}
	}

	/** Only hits that hurt come here: neither those on shields nor those on someone who was just hurt as much. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onHurt(final LivingHurtEvent event) {
		Entity source = event.source.getSourceOfDamage();
		if (source instanceof EntitySpectralArrow && !event.entityLiving.worldObj.isRemote) {
			((EntitySpectralArrow) source).hurt(event.entityLiving);
		}
	}
}
