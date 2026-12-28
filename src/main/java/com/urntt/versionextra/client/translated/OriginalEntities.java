package com.urntt.versionextra.client.translated;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.trident.EntityTrident;
import com.urntt.versionextra.trident.ItemTrident;
import com.urntt.versionextra.wind.EntityWindCharge;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S0EPacketSpawnObject;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/** Puts the mod's entities in the place of those that ViaVersion and its family have made of them. Only what one sees changes. */
public final class OriginalEntities {
	/** A wind charge becomes a shulker bullet, which older releases of ViaRewind leave as it is, although 1.8.9 lacks that too. */
	private static final int SHULKER_BULLET = 67;
	/** Newer ones make a wither skull of it, with the number of whoever shot it replaced by one that nobody has. */
	private static final int WITHER_SKULL = 66;
	private static final int NOBODY = -1;
	/** Shulker bullets start with 0.15 blocks in a tick, and the slowest wind charges, those of breezes, with 0.7. */
	private static final double SLOWEST_WIND_CHARGE = 0.45;
	private static final double SPEED_UNIT = 1.0 / 8000.0;
	private static final double POSITION_UNIT = 1.0 / 32.0;
	private static final int MOST_REMEMBERED = 64;

	/** Those that may be wind charges, by their numbers, until the server tells of their speed. */
	private static final Map<Integer, S0EPacketSpawnObject> UNCERTAIN = new LinkedHashMap<Integer, S0EPacketSpawnObject>() {
		@Override
		protected boolean removeEldestEntry(final Map.Entry<Integer, S0EPacketSpawnObject> eldest) {
			return this.size() > MOST_REMEMBERED;
		}
	};

	private OriginalEntities() {
	}

	/** Called once the entity that the server told of is in the {@code world}, if this game has such an entity. */
	public static void onAppeared(final WorldClient world, final S0EPacketSpawnObject told) {
		UNCERTAIN.remove(told.getEntityID());
		Entity entity = world.getEntityByID(told.getEntityID());
		if (told.getType() == SHULKER_BULLET || told.getType() == WITHER_SKULL && told.func_149009_m() == NOBODY) {
			UNCERTAIN.put(told.getEntityID(), told);
			onMoving(world, told.getEntityID(), told.getSpeedX(), told.getSpeedY(), told.getSpeedZ());
		} else if (entity instanceof EntityArrow) {
			guessTrident(world, (EntityArrow) entity);
		}
	}

	/** Called with the speed of the entity with the {@code number}, in the units that packets use. */
	public static void onMoving(final WorldClient world, final int number, final int x, final int y, final int z) {
		S0EPacketSpawnObject told = UNCERTAIN.get(number);
		Entity entity = world.getEntityByID(number);
		if (told != null && entity != null && !(entity instanceof EntityWitherSkull)) {
			// Another server has used the number for something else since.
			UNCERTAIN.remove(number);
			return;
		}
		Vec3 speed = new Vec3(x * SPEED_UNIT, y * SPEED_UNIT, z * SPEED_UNIT);
		if (told != null && speed.lengthVector() >= SLOWEST_WIND_CHARGE) {
			showWindCharge(world, told, speed);
		}
	}

	private static void showWindCharge(final WorldClient world, final S0EPacketSpawnObject told, final Vec3 speed) {
		UNCERTAIN.remove(told.getEntityID());
		EntityWindCharge charge = new EntityWindCharge(world);
		charge.serverPosX = told.getX();
		charge.serverPosY = told.getY();
		charge.serverPosZ = told.getZ();
		charge.setPosition(told.getX() * POSITION_UNIT, told.getY() * POSITION_UNIT, told.getZ() * POSITION_UNIT);
		charge.setMotion(speed.xCoord, speed.yCoord, speed.zCoord);
		world.addEntityToWorld(told.getEntityID(), charge);
	}

	/** A trident arrives as an ordinary arrow. When it is thrown, whoever does so still has it in the hand. */
	private static void guessTrident(final WorldClient world, final EntityArrow arrow) {
		if (!(arrow.shootingEntity instanceof EntityLivingBase)) {
			return;
		}
		ItemStack held = OriginalItems.shown(((EntityLivingBase) arrow.shootingEntity).getHeldItem());
		if (ItemTrident.isTrident(held)) {
			replace(world, arrow, EntityTrident.seen(world, arrow.shootingEntity.getEntityId(), ExtraEnchantment.LOYALTY.level(held), held.isItemEnchanted()));
		}
	}

	/** Called when the server itself has told what the entity with the {@code number} is. */
	static void show(final WorldClient world, final int number, final Entity original) {
		UNCERTAIN.remove(number);
		Entity told = world.getEntityByID(number);
		// The server tells of moves from where it has last told that the entity is.
		original.serverPosX = told == null ? MathHelper.floor_double(original.posX / POSITION_UNIT) : told.serverPosX;
		original.serverPosY = told == null ? MathHelper.floor_double(original.posY / POSITION_UNIT) : told.serverPosY;
		original.serverPosZ = told == null ? MathHelper.floor_double(original.posZ / POSITION_UNIT) : told.serverPosZ;
		world.addEntityToWorld(number, original);
	}

	private static void replace(final WorldClient world, final Entity told, final Entity original) {
		original.setLocationAndAngles(told.posX, told.posY, told.posZ, told.rotationYaw, told.rotationPitch);
		original.serverPosX = told.serverPosX;
		original.serverPosY = told.serverPosY;
		original.serverPosZ = told.serverPosZ;
		original.motionX = told.motionX;
		original.motionY = told.motionY;
		original.motionZ = told.motionZ;
		original.ticksExisted = told.ticksExisted;
		world.addEntityToWorld(told.getEntityId(), original);
	}
}
