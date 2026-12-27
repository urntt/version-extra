package com.urntt.versionextra.wind;

import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.projectile.Throwing;
import com.urntt.versionextra.sound.ExtraSounds;
import net.minecraft.block.BlockDispenser;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Throws an {@link EntityWindCharge}, twice a second at most ({@code WindChargeItem}). */
public final class ItemWindCharge extends Item {
	private static final int COOLDOWN = 10;
	private static final float SPEED = 1.5F;
	private static final float VOLUME = 0.5F;
	/** How much dispensers miss. */
	private static final double DEVIATION = 0.11485000000000001;

	public ItemWindCharge() {
		this.setCreativeTab(CreativeTabs.tabCombat);
	}

	@Override
	public ItemStack onItemRightClick(final ItemStack stack, final World world, final EntityPlayer player) {
		if (Cooldowns.isActive(player, this)) {
			return stack;
		}
		if (!world.isRemote) {
			EntityWindCharge charge = new EntityWindCharge(world, player, player.posX, player.posY + player.getEyeHeight(), player.posZ);
			Throwing.launch(charge, player, SPEED);
			world.spawnEntityInWorld(charge);
		}
		world.playSoundAtEntity(player, ExtraSounds.WIND_CHARGE_THROW, VOLUME, pitch(world));
		player.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(this)]);
		if (!player.capabilities.isCreativeMode) {
			stack.stackSize--;
		}
		Cooldowns.start(player, this, COOLDOWN);
		return stack;
	}

	private static float pitch(final World world) {
		return 0.4F / (world.rand.nextFloat() * 0.4F + 0.8F);
	}

	/** Called when all items exist. */
	public static void register(final Item item) {
		BlockDispenser.dispenseBehaviorRegistry.putObject(item, new Dispensing());
	}

	/** Dispensers shoot them too, straight on and slower. */
	private static final class Dispensing extends BehaviorDefaultDispenseItem {
		@Override
		public ItemStack dispenseStack(final IBlockSource source, final ItemStack stack) {
			World world = source.getWorld();
			EnumFacing side = BlockDispenser.getFacing(source.getBlockMetadata());
			EntityWindCharge charge = new EntityWindCharge(world, null, source.getX() + side.getFrontOffsetX(), source.getY() + side.getFrontOffsetY(),
					source.getZ() + side.getFrontOffsetZ());
			charge.setMotion(side.getFrontOffsetX() + deviation(world), side.getFrontOffsetY() + deviation(world),
					side.getFrontOffsetZ() + deviation(world));
			world.spawnEntityInWorld(charge);
			stack.splitStack(1);
			return stack;
		}

		private static double deviation(final World world) {
			return DEVIATION * (world.rand.nextDouble() - world.rand.nextDouble());
		}

		@Override
		protected void playDispenseSound(final IBlockSource source) {
			World world = source.getWorld();
			world.playSoundEffect(source.getX(), source.getY(), source.getZ(), ExtraSounds.WIND_CHARGE_THROW, VOLUME, pitch(world));
		}
	}
}
