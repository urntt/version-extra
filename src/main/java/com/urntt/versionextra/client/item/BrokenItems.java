package com.urntt.versionextra.client.item;

import com.urntt.versionextra.sound.ExtraSounds;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Vec3;

/** What is seen and heard when a shield breaks ({@code LivingEntity.breakItem}). */
public final class BrokenItems {
	private static final int PARTICLES = 5;
	private static final float VOLUME = 0.8F;

	private BrokenItems() {
	}

	/** @param holder {@code null} if this client does not know them */
	public static void show(final Entity holder, final ItemStack stack) {
		if (!(holder instanceof EntityLivingBase)) {
			return;
		}
		holder.worldObj.playSound(holder.posX, holder.posY, holder.posZ, ExtraSounds.SHIELD_BREAK, VOLUME, ExtraSounds.anyPitch(holder), false);
		Random random = holder.worldObj.rand;
		for (int count = 0; count < PARTICLES; count++) {
			Vec3 speed = turn(holder, (random.nextFloat() - 0.5) * 0.1, random.nextFloat() * 0.1 + 0.1, 0.0);
			Vec3 place = turn(holder, (random.nextFloat() - 0.5) * 0.3, random.nextFloat() * -0.6 - 0.3, 0.6)
					.addVector(holder.posX, holder.posY + holder.getEyeHeight(), holder.posZ);
			holder.worldObj.spawnParticle(EnumParticleTypes.ITEM_CRACK, place.xCoord, place.yCoord, place.zCoord, speed.xCoord,
					speed.yCoord + 0.05, speed.zCoord, Item.getIdFromItem(stack.getItem()));
		}
	}

	/** Turns a direction seen from {@code holder}'s eyes into one of the world. */
	private static Vec3 turn(final Entity holder, final double x, final double y, final double z) {
		return new Vec3(x, y, z).rotatePitch((float) Math.toRadians(-holder.rotationPitch))
				.rotateYaw((float) Math.toRadians(-holder.rotationYaw));
	}
}
