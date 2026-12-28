package com.urntt.versionextra.trident;

import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.projectile.BlockHits;
import com.urntt.versionextra.projectile.Flight;
import com.urntt.versionextra.sound.ExtraSounds;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A trident in the air or in the ground ({@code ThrownTrident}). For whatever asks, it is an arrow, but it flies by itself: it falls
 * off whom it hits, water hardly slows it down, and with Loyalty, it comes back.
 */
public final class EntityTrident extends EntityArrow implements IEntityAdditionalSpawnData {
	/** What the newer game calls these in a world. */
	private static final String SAVED_ITEM = "item";
	private static final String SAVED_OWNER = "Owner";
	private static final String SAVED_OWNER_LEFT = "LeftOwner";
	private static final String SAVED_HIT = "DealtDamage";
	private static final String SAVED_IN_GROUND = "inGround";
	private static final String SAVED_PICKUP = "pickup";
	private static final String SAVED_LIFE = "life";
	private static final String SAVED_SHAKE = "shake";
	private static final int STRING = 8;
	private static final String DAMAGE_NAME = "trident";
	private static final float DAMAGE = 8.0F;
	/** Who may pick it up. */
	private static final int EVERYONE = 1;
	private static final int CREATIVE = 2;
	private static final double DRAG = 0.99F;
	private static final double GRAVITY = 0.05F;
	/** How far in front of a block it stops, and how near to one it does not fall. */
	private static final double STUCK_DISTANCE = 0.05F;
	private static final double STUCK_MARGIN = 0.06;
	/** A bit more than the game may be wrong by when it tells clients of a place. */
	private static final double ROUNDING = 0.1;
	private static final int SHAKING_TICKS = 7;
	private static final int LIFE_TICKS = 1200;
	private static final float TURNING = 0.2F;
	private static final int BUBBLES = 4;
	/** After so many ticks in the ground, it counts as having hit something. */
	private static final int REST_TICKS = 4;
	private static final double RETURN_DRAG = 0.95;
	private static final double RETURN_ACCELERATION = 0.05;
	private static final double RETURN_RISE = 0.015;
	private static final float RETURN_VOLUME = 10.0F;
	private static final float THUNDER_VOLUME = 5.0F;

	private ItemStack item = new ItemStack(ExtraItems.TRIDENT);
	/** Whose it is, or {@code null}. They are another entity each time they come back to the world. */
	private UUID ownerId;
	/** Their number, for clients. */
	private int ownerNumber = -1;
	private boolean hasLeftOwner;
	private int loyalty;
	private boolean isGlinting;
	private boolean hasHit;
	private boolean isInGround;
	private int groundTicks;
	private int returningTicks;
	private int life;

	/** For the game. */
	public EntityTrident(final World world) {
		super(world);
	}

	EntityTrident(final World world, final double x, final double y, final double z, final ItemStack item, final EntityLivingBase owner) {
		super(world, x, y, z);
		this.setItem(item);
		this.shootingEntity = owner;
		this.ownerId = owner.getUniqueID();
		this.canBePickedUp = EVERYONE;
	}

	/**
	 * For clients of servers without the mod.
	 *
	 * @param ownerNumber the number of whoever threw it, or -1
	 */
	public static EntityTrident seen(final World world, final int ownerNumber, final int loyalty, final boolean isGlinting) {
		EntityTrident trident = new EntityTrident(world);
		trident.ownerNumber = ownerNumber;
		trident.loyalty = loyalty;
		trident.isGlinting = isGlinting;
		return trident;
	}

	private void setItem(final ItemStack stack) {
		this.item = stack;
		this.loyalty = ExtraEnchantment.LOYALTY.level(stack);
		this.isGlinting = stack.isItemEnchanted();
	}

	/** Whoever throws one in creative mode keeps theirs. */
	void keepForCreative() {
		this.canBePickedUp = CREATIVE;
	}

	/** Whether it shimmers as enchanted items do. */
	public boolean isGlinting() {
		return this.isGlinting;
	}

	/** Who threw it, if they are in this world, or {@code null}. */
	private Entity owner() {
		if (this.worldObj instanceof WorldServer) {
			this.shootingEntity = this.ownerId == null ? null : ((WorldServer) this.worldObj).getEntityFromUuid(this.ownerId);
		} else if (this.shootingEntity == null || this.shootingEntity.isDead) {
			this.shootingEntity = this.ownerNumber < 0 ? null : this.worldObj.getEntityByID(this.ownerNumber);
		}
		return this.shootingEntity;
	}

	@Override
	public void onUpdate() {
		this.onEntityUpdate();
		if (this.groundTicks > REST_TICKS) {
			this.hasHit = true;
		}
		Entity owner = this.owner();
		if (this.loyalty > 0 && (this.hasHit || this.noClip) && owner != null) {
			this.comeBack(owner);
		}
		if (this.isDead) {
			return;
		}
		if (!this.noClip && !this.blocksIn(0.0).isEmpty()) {
			this.stop();
		}
		if (this.arrowShake > 0) {
			this.arrowShake--;
		}
		if (this.isInGround && !this.noClip) {
			this.rest();
		} else {
			this.groundTicks = 0;
			this.fly(owner);
		}
	}

	private void comeBack(final Entity owner) {
		boolean isGone = !owner.isEntityAlive() || owner instanceof EntityPlayer && ((EntityPlayer) owner).isSpectator();
		if (isGone) {
			if (!this.worldObj.isRemote) {
				if (this.canBePickedUp == EVERYONE) {
					this.entityDropItem(this.item.copy(), 0.1F);
				}
				this.setDead();
			}
			return;
		}
		Vec3 way = owner.getPositionVector().addVector(0.0, owner.getEyeHeight(), 0.0).subtract(this.getPositionVector());
		if (!(owner instanceof EntityPlayer) && way.lengthVector() < owner.width + 1.0) {
			this.setDead();
			return;
		}
		this.noClip = true;
		this.setPosition(this.posX, this.posY + way.yCoord * RETURN_RISE * this.loyalty, this.posZ);
		Vec3 direction = way.normalize();
		double acceleration = RETURN_ACCELERATION * this.loyalty;
		this.motionX = this.motionX * RETURN_DRAG + direction.xCoord * acceleration;
		this.motionY = this.motionY * RETURN_DRAG + direction.yCoord * acceleration;
		this.motionZ = this.motionZ * RETURN_DRAG + direction.zCoord * acceleration;
		if (this.returningTicks == 0 && !this.worldObj.isRemote) {
			this.playSound(ExtraSounds.TRIDENT_RETURN, RETURN_VOLUME, 1.0F);
		}
		this.returningTicks++;
	}

	/** The boxes of blocks that are within {@code margin}. */
	private List<AxisAlignedBB> blocksIn(final double margin) {
		return this.worldObj.getCollisionBoxes(new AxisAlignedBB(this.posX, this.posY, this.posZ, this.posX, this.posY, this.posZ)
				.expand(margin, margin, margin));
	}

	private void stop() {
		this.motionX = 0.0;
		this.motionY = 0.0;
		this.motionZ = 0.0;
		this.isInGround = true;
	}

	/** A tick in the ground. It falls once the block is gone. */
	private void rest() {
		this.groundTicks++;
		if (this.blocksIn(STUCK_MARGIN).isEmpty()) {
			this.isInGround = false;
			this.life = 0;
		} else if (!this.worldObj.isRemote && (this.canBePickedUp != EVERYONE || this.loyalty == 0) && ++this.life >= LIFE_TICKS) {
			this.setDead();
		}
	}

	private void fly(final Entity owner) {
		double x = this.motionX;
		double y = this.motionY;
		double z = this.motionZ;
		boolean isSwimming = this.isInWater();
		this.turn();
		if (!this.hasLeftOwner) {
			this.hasLeftOwner = Flight.isAwayFrom(this, owner);
		}
		MovingObjectPosition target = this.noClip ? null : Flight.findTarget(this, entity -> this.canHit(entity, owner));
		if (isSwimming) {
			this.slowDown();
			this.leaveBubbles(x, y, z);
		}
		if (target == null) {
			this.setPosition(this.posX + x, this.posY + y, this.posZ + z);
		} else {
			this.setPosition(target.hitVec.xCoord, target.hitVec.yCoord, target.hitVec.zCoord);
			if (target.entityHit != null) {
				this.hit(target.entityHit, owner);
			} else {
				this.stick(target);
			}
		}
		if (!isSwimming) {
			this.slowDown();
		}
		if (!this.noClip && !this.isInGround) {
			this.motionY -= GRAVITY;
		}
		this.doBlockCollisions();
	}

	private void slowDown() {
		this.motionX *= DRAG;
		this.motionY *= DRAG;
		this.motionZ *= DRAG;
	}

	private void leaveBubbles(final double x, final double y, final double z) {
		for (int bubble = 0; bubble < BUBBLES; bubble++) {
			this.worldObj.spawnParticle(EnumParticleTypes.WATER_BUBBLE, this.posX - x * 0.25, this.posY - y * 0.25, this.posZ - z * 0.25, x, y, z);
		}
	}

	/** Looks a bit more to where it flies. One that comes back does so with the points behind. */
	private void turn() {
		double side = this.noClip ? -1.0 : 1.0;
		float yaw = (float) Math.toDegrees(MathHelper.atan2(this.motionX * side, this.motionZ * side));
		float pitch = (float) Math.toDegrees(MathHelper.atan2(this.motionY, Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ)));
		this.prevRotationYaw = near(this.rotationYaw, yaw);
		this.prevRotationPitch = near(this.rotationPitch, pitch);
		this.rotationYaw = this.prevRotationYaw + (yaw - this.prevRotationYaw) * TURNING;
		this.rotationPitch = this.prevRotationPitch + (pitch - this.prevRotationPitch) * TURNING;
	}

	/** The same as {@code angle}, but at most half a turn from {@code other}. */
	private static float near(final float angle, final float other) {
		return other + MathHelper.wrapAngleTo180_float(angle - other);
	}

	private boolean canHit(final Entity entity, final Entity owner) {
		return !this.hasHit && (owner == null || this.hasLeftOwner || !Flight.rideTogether(entity, owner))
				&& !(owner instanceof EntityPlayer && entity instanceof EntityPlayer && !((EntityPlayer) owner).canAttackPlayer((EntityPlayer) entity));
	}

	private void hit(final Entity victim, final Entity owner) {
		this.hasHit = true;
		DamageSource source = new EntityDamageSourceIndirect(DAMAGE_NAME, this, owner == null ? this : owner).setProjectile();
		boolean isHurt = victim.attackEntityFrom(source, DAMAGE + Impaling.bonus(this.item, victim));
		if (victim instanceof EntityEnderman) {
			// It never hurts them, although 1.8.9 says so once they are gone.
			return;
		}
		if (isHurt && !this.worldObj.isRemote) {
			if (victim instanceof EntityLivingBase && owner != null) {
				EnchantmentHelper.applyThornEnchantments((EntityLivingBase) victim, owner);
			}
			this.callLightning(victim);
		}
		this.playSound(ExtraSounds.TRIDENT_HIT, 1.0F, 1.0F);
		this.motionX *= -0.01;
		this.motionY *= -0.1;
		this.motionZ *= -0.01;
		float turned = 170.0F + this.rand.nextFloat() * 20.0F;
		this.rotationYaw += turned;
		this.prevRotationYaw += turned;
		this.velocityChanged = true;
	}

	/** Channeling, which needs a thunderstorm and the sky above {@code victim}. */
	private void callLightning(final Entity victim) {
		BlockPos place = new BlockPos(victim);
		if (ExtraEnchantment.CHANNELING.level(this.item) > 0 && this.worldObj.isThundering() && this.worldObj.canSeeSky(place)) {
			this.worldObj.addWeatherEffect(new EntityLightningBolt(this.worldObj, place.getX() + 0.5, place.getY(), place.getZ() + 0.5));
			this.worldObj.playSoundEffect(victim.posX, victim.posY, victim.posZ, ExtraSounds.TRIDENT_THUNDER, THUNDER_VOLUME, 1.0F);
		}
	}

	private void stick(final MovingObjectPosition target) {
		this.setPosition(this.posX - Math.signum(this.motionX) * STUCK_DISTANCE, this.posY - Math.signum(this.motionY) * STUCK_DISTANCE,
				this.posZ - Math.signum(this.motionZ) * STUCK_DISTANCE);
		this.stop();
		this.playSound(ExtraSounds.TRIDENT_HIT_GROUND, 1.0F, 1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));
		this.arrowShake = SHAKING_TICKS;
		IBlockState state = this.worldObj.getBlockState(target.getBlockPos());
		state.getBlock().onEntityCollidedWithBlock(this.worldObj, target.getBlockPos(), state, this);
		BlockHits.hit(this, target);
	}

	/** Only its owner can pick it up, or anyone while they are not in this world. */
	@Override
	public void onCollideWithPlayer(final EntityPlayer player) {
		if (this.worldObj.isRemote || this.isDead || !this.isInGround && !this.noClip || this.arrowShake > 0) {
			return;
		}
		Entity owner = this.owner();
		if ((owner == null || owner == player) && this.isTakenBy(player, owner == player)) {
			this.playSound("random.pop", 0.2F, ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.7F + 1.0F) * 2.0F);
			player.onItemPickup(this, 1);
			this.setDead();
		}
	}

	private boolean isTakenBy(final EntityPlayer player, final boolean isOwner) {
		return this.canBePickedUp == EVERYONE && player.inventory.addItemStackToInventory(this.item.copy())
				|| this.canBePickedUp == CREATIVE && player.capabilities.isCreativeMode
				|| this.noClip && isOwner && player.inventory.addItemStackToInventory(this.item.copy());
	}

	/** What the server tells of its motion, which also gets it out of the ground. */
	@SideOnly(Side.CLIENT)
	@Override
	public void setVelocity(final double x, final double y, final double z) {
		this.motionX = x;
		this.motionY = y;
		this.motionZ = z;
		this.isInGround &= x == 0.0 && y == 0.0 && z == 0.0;
	}

	/** The game tells where it is in steps of 1/32 block, which could take it out of the block that it sticks in. */
	@SideOnly(Side.CLIENT)
	@Override
	public void setPositionAndRotation2(final double x, final double y, final double z, final float yaw, final float pitch, final int steps,
			final boolean isTeleport) {
		if (!this.isInGround || this.getDistanceSq(x, y, z) > ROUNDING * ROUNDING) {
			this.setPosition(x, y, z);
			this.setRotation(yaw, pitch);
		}
	}

	/** It is seen as far as the server tells of it. */
	@SideOnly(Side.CLIENT)
	@Override
	public boolean isInRangeToRenderDist(final double distance) {
		return true;
	}

	@Override
	public void writeEntityToNBT(final NBTTagCompound tag) {
		tag.setTag(SAVED_ITEM, this.item.writeToNBT(new NBTTagCompound()));
		if (this.ownerId != null) {
			tag.setString(SAVED_OWNER, this.ownerId.toString());
		}
		tag.setBoolean(SAVED_OWNER_LEFT, this.hasLeftOwner);
		tag.setBoolean(SAVED_HIT, this.hasHit);
		tag.setBoolean(SAVED_IN_GROUND, this.isInGround);
		tag.setByte(SAVED_PICKUP, (byte) this.canBePickedUp);
		tag.setShort(SAVED_LIFE, (short) this.life);
		tag.setByte(SAVED_SHAKE, (byte) this.arrowShake);
	}

	@Override
	public void readEntityFromNBT(final NBTTagCompound tag) {
		ItemStack saved = ItemStack.loadItemStackFromNBT(tag.getCompoundTag(SAVED_ITEM));
		this.setItem(saved == null ? new ItemStack(ExtraItems.TRIDENT) : saved);
		try {
			this.ownerId = tag.hasKey(SAVED_OWNER, STRING) ? UUID.fromString(tag.getString(SAVED_OWNER)) : null;
		} catch (IllegalArgumentException e) {
			this.ownerId = null;
		}
		this.hasLeftOwner = tag.getBoolean(SAVED_OWNER_LEFT);
		this.hasHit = tag.getBoolean(SAVED_HIT);
		this.isInGround = tag.getBoolean(SAVED_IN_GROUND);
		this.canBePickedUp = tag.getByte(SAVED_PICKUP);
		this.life = tag.getShort(SAVED_LIFE);
		this.arrowShake = tag.getByte(SAVED_SHAKE);
	}

	/** What clients cannot know otherwise. */
	@Override
	public void writeSpawnData(final ByteBuf buffer) {
		Entity owner = this.owner();
		buffer.writeInt(owner == null ? -1 : owner.getEntityId());
		buffer.writeByte(Math.min(this.loyalty, Byte.MAX_VALUE));
		buffer.writeBoolean(this.isGlinting);
		buffer.writeBoolean(this.hasHit);
		buffer.writeBoolean(this.isInGround);
		buffer.writeBoolean(this.noClip);
		buffer.writeDouble(this.motionX);
		buffer.writeDouble(this.motionY);
		buffer.writeDouble(this.motionZ);
		buffer.writeDouble(this.posX);
		buffer.writeDouble(this.posY);
		buffer.writeDouble(this.posZ);
	}

	@Override
	public void readSpawnData(final ByteBuf buffer) {
		this.ownerNumber = buffer.readInt();
		this.loyalty = buffer.readByte();
		this.isGlinting = buffer.readBoolean();
		this.hasHit = buffer.readBoolean();
		this.isInGround = buffer.readBoolean();
		this.noClip = buffer.readBoolean();
		this.motionX = buffer.readDouble();
		this.motionY = buffer.readDouble();
		this.motionZ = buffer.readDouble();
		// The game only tells of steps of 1/32 block, which may be on the other side of what it sticks in.
		this.setPosition(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}
}
