package com.urntt.versionextra.crossbow;

import com.urntt.versionextra.arrow.Ammunition;
import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.arrow.SpectralArrows;
import com.urntt.versionextra.compat.VersionForge;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.projectile.Throwing;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** What crossbows shoot, and how ({@code CrossbowItem.performShooting}). */
final class CrossbowShots {
	private static final float ARROW_SPEED = 3.15F;
	private static final float ROCKET_SPEED = 1.6F;
	/** How far below the eyes they start. */
	private static final double ARROW_DROP = 0.1F;
	private static final double ROCKET_DROP = 0.15F;
	private static final int ARROW_WEAR = 1;
	private static final int ROCKET_WEAR = 3;
	/** The angle between two of several. */
	private static final double SPREAD = 10.0;
	/** Who may pick an arrow up. */
	private static final int EVERYONE = 1;
	private static final int CREATIVE = 2;
	private static final float RIGHT_ANGLE = 90.0F;

	private CrossbowShots() {
	}

	/** Called on the server. */
	static void shoot(final EntityPlayer player, final ItemStack crossbow) {
		List<CrossbowLoad.Projectile> projectiles = CrossbowLoad.take(crossbow);
		float speed = projectiles.stream().anyMatch(CrossbowLoad.Projectile::isRocket) ? ROCKET_SPEED : ARROW_SPEED;
		Vec3 look = direction(player.rotationPitch, player.rotationYaw);
		Vec3 up = direction(player.rotationPitch - RIGHT_ANGLE, player.rotationYaw);
		for (int index = 0; index < projectiles.size() && crossbow.stackSize > 0; index++) {
			CrossbowLoad.Projectile projectile = projectiles.get(index);
			Entity entity = projectile.isRocket() ? rocket(player, projectile.stack) : arrow(player, crossbow, projectile);
			// The first goes straight on, the next ones right and left of it.
			double angle = (index % 2 == 0 ? 1 : -1) * ((index + 1) / 2) * SPREAD;
			Throwing.aim(entity, turn(look, up, Math.toRadians(angle)), speed);
			player.worldObj.spawnEntityInWorld(entity);
			ExtraSounds.play(player, ExtraSounds.CROSSBOW_SHOOT, 1.0F, pitch(player, index));
			crossbow.damageItem(projectile.isRocket() ? ROCKET_WEAR : ARROW_WEAR, player);
		}
		player.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(crossbow.getItem())]);
	}

	private static Entity rocket(final EntityPlayer player, final ItemStack stack) {
		return new EntityCrossbowRocket(player.worldObj, player.posX, player.posY + player.getEyeHeight() - ROCKET_DROP, player.posZ, stack, player);
	}

	private static Entity arrow(final EntityPlayer player, final ItemStack crossbow, final CrossbowLoad.Projectile projectile) {
		World world = player.worldObj;
		double y = player.posY + player.getEyeHeight() - ARROW_DROP;
		EntityArrow arrow = Ammunition.isSpectral(projectile.stack) ? new EntitySpectralArrow(world, player.posX, y, player.posZ)
				: new EntityArrow(world, player.posX, y, player.posZ);
		arrow.shootingEntity = player;
		arrow.canBePickedUp = projectile.isFree ? CREATIVE : EVERYONE;
		arrow.setIsCritical(true);
		SpectralArrows.enchant(arrow, crossbow);
		VersionForge.tip(arrow, projectile.stack);
		((CrossbowArrow) arrow).versionextra$shootFromCrossbow(ExtraEnchantment.PIERCING.level(crossbow));
		return arrow;
	}

	private static float pitch(final EntityPlayer player, final int index) {
		return index == 0 ? 1.0F : 1.0F / (player.getRNG().nextFloat() * 0.5F + 1.8F) + (index % 2 == 1 ? 0.63F : 0.43F);
	}

	private static Vec3 direction(final float pitch, final float yaw) {
		float down = (float) Math.toRadians(pitch);
		float turned = (float) Math.toRadians(yaw);
		return new Vec3(-MathHelper.sin(turned) * MathHelper.cos(down), -MathHelper.sin(down), MathHelper.cos(turned) * MathHelper.cos(down));
	}

	/** Turns {@code direction} by {@code angle} around {@code axis}, which is at a right angle to it. */
	private static Vec3 turn(final Vec3 direction, final Vec3 axis, final double angle) {
		Vec3 side = axis.crossProduct(direction);
		double along = Math.cos(angle);
		double sideways = Math.sin(angle);
		return new Vec3(direction.xCoord * along + side.xCoord * sideways, direction.yCoord * along + side.yCoord * sideways,
				direction.zCoord * along + side.zCoord * sideways);
	}
}
