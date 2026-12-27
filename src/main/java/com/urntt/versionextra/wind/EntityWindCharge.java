package com.urntt.versionextra.wind;

import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.projectile.BlockHits;
import com.urntt.versionextra.projectile.Flight;
import com.urntt.versionextra.sound.ExtraSounds;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A ball of wind that flies straight on until it hits something, and then bursts ({@code WindCharge}). */
public final class EntityWindCharge extends Entity implements IEntityAdditionalSpawnData {
	private static final String SAVED_OWNER = "Owner";
	private static final String SAVED_OWNER_LEFT = "LeftOwner";
	private static final String SAVED_ACCELERATION = "acceleration_power";
	private static final int NUMBER = 99;
	private static final int STRING = 8;
	private static final float SIZE = 0.3125F;
	private static final float BURST_RADIUS = 1.2F;
	private static final float BURST_STRENGTH = 1.22F;
	/** Its sound reaches 32 blocks, as in the newer game, where it is louder but fades sooner. */
	private static final float BURST_VOLUME = 2.0F;
	/** How far from the block that it hits it bursts. */
	private static final double BOUNCE = 0.25;
	/** How much easier than its size it is to hit. */
	private static final float EASIER_TO_HIT = 1.0F;
	private static final int TICKS_UNTIL_HIT = 5;
	private static final double HIT_ACCELERATION = 0.1;
	private static final int HIGHEST_ABOVE_WORLD = 30;
	private static final int BUBBLES = 4;
	/** So close, it hides the view of whom throws it. */
	private static final double NEAREST_AT_FIRST = 3.5 * 3.5;

	private EntityLivingBase owner;
	/** Whose it is, as long as they are not known here. */
	private String ownerId = "";
	private boolean hasLeftOwner;
	private double acceleration;

	/** For the game. */
	public EntityWindCharge(final World world) {
		super(world);
		this.setSize(SIZE, SIZE);
	}

	/** @param owner who throws it, or {@code null} for dispensers */
	public EntityWindCharge(final World world, final EntityLivingBase owner, final double x, final double y, final double z) {
		this(world);
		this.owner = owner;
		this.setPosition(x, y, z);
	}

	public void setMotion(final double x, final double y, final double z) {
		this.motionX = x;
		this.motionY = y;
		this.motionZ = z;
	}

	/** Who threw it or hit it last, or {@code null}. */
	public EntityLivingBase getOwner() {
		if (this.owner == null && !this.ownerId.isEmpty() && this.worldObj instanceof WorldServer) {
			Entity entity = ((WorldServer) this.worldObj).getEntityFromUuid(UUID.fromString(this.ownerId));
			if (entity instanceof EntityLivingBase) {
				this.owner = (EntityLivingBase) entity;
			}
		}
		return this.owner;
	}

	void setOwner(final EntityLivingBase newOwner) {
		this.owner = newOwner;
		this.ownerId = "";
	}

	@Override
	protected void entityInit() {
	}

	@Override
	public void onUpdate() {
		if (!this.worldObj.isRemote) {
			EntityLivingBase thrower = this.getOwner();
			if (thrower != null && thrower.isDead) {
				this.setDead();
				return;
			}
			if (this.posY >= Heights.top(this.worldObj) + HIGHEST_ABOVE_WORLD) {
				this.burst(this.getPositionVector());
				this.setDead();
				return;
			}
		}
		this.accelerate();
		MovingObjectPosition target = Flight.findTarget(this, this::canHit);
		super.onUpdate();
		if (target == null) {
			this.setPosition(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
		} else {
			this.setPosition(target.hitVec.xCoord, target.hitVec.yCoord, target.hitVec.zCoord);
		}
		this.doBlockCollisions();
		if (!this.hasLeftOwner) {
			this.hasLeftOwner = Flight.isAwayFrom(this, this.getOwner());
		}
		if (target != null && !this.isDead && !this.worldObj.isRemote) {
			this.hit(target);
		}
	}

	/** Neither air nor water slows it down. */
	private void accelerate() {
		double speed = Math.sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
		if (this.acceleration > 0.0 && speed > 0.0) {
			double faster = 1.0 + this.acceleration / speed;
			this.setMotion(this.motionX * faster, this.motionY * faster, this.motionZ * faster);
		}
		if (this.isInWater()) {
			for (int bubble = 0; bubble < BUBBLES; bubble++) {
				this.worldObj.spawnParticle(EnumParticleTypes.WATER_BUBBLE, this.posX - this.motionX * BOUNCE, this.posY - this.motionY * BOUNCE,
						this.posZ - this.motionZ * BOUNCE, this.motionX, this.motionY, this.motionZ);
			}
		}
	}

	private boolean canHit(final Entity entity) {
		EntityLivingBase thrower = this.getOwner();
		return !(entity instanceof EntityWindCharge) && !(entity instanceof EntityEnderCrystal)
				&& (thrower == null || this.hasLeftOwner || !Flight.rideTogether(entity, thrower));
	}

	private void hit(final MovingObjectPosition target) {
		if (target.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
			this.hurt(target.entityHit);
			this.burst(this.getPositionVector());
		} else {
			BlockHits.hit(this, target);
			EnumFacing side = target.sideHit;
			this.burst(target.hitVec.addVector(side.getFrontOffsetX() * BOUNCE, side.getFrontOffsetY() * BOUNCE, side.getFrontOffsetZ() * BOUNCE));
		}
		this.setDead();
	}

	private void hurt(final Entity victim) {
		EntityLivingBase thrower = this.getOwner();
		if (thrower != null) {
			thrower.setLastAttacker(victim);
		}
		EntityLivingBase angryAt = victim instanceof EntityLivingBase ? ((EntityLivingBase) victim).getAITarget() : null;
		boolean isHurt = victim.attackEntityFrom(new EntityDamageSourceIndirect("mob", this, thrower).setProjectile(), 1.0F);
		if (isHurt && thrower != null) {
			this.applyEnchantments(thrower, victim);
		}
		if (doesNotMind(victim)) {
			((EntityLivingBase) victim).setRevengeTarget(angryAt);
		}
	}

	/** Whether {@code victim} does not get angry at whoever throws wind charges at it. */
	private static boolean doesNotMind(final Entity victim) {
		return victim instanceof EntityZombie && !(victim instanceof EntityPigZombie) && !((EntityZombie) victim).isVillager()
				|| victim instanceof EntitySkeleton && ((EntitySkeleton) victim).getSkeletonType() == 0
				|| victim instanceof EntitySpider
				|| victim instanceof EntitySlime && !(victim instanceof EntityMagmaCube);
	}

	private void burst(final Vec3 center) {
		new WindBurst(this.worldObj, this, this.getOwner(), center, BURST_RADIUS).strength(BURST_STRENGTH).softensFalls()
				.start(ExtraSounds.WIND_CHARGE_BURST, BURST_VOLUME);
	}

	/** Whoever hits it with their hand sends it where they look, and faster and faster. */
	@Override
	public boolean hitByEntity(final Entity attacker) {
		if (!this.worldObj.isRemote && this.ticksExisted >= TICKS_UNTIL_HIT && attacker instanceof EntityLivingBase) {
			Vec3 look = attacker.getLookVec();
			this.setMotion(look.xCoord, look.yCoord, look.zCoord);
			this.velocityChanged = true;
			this.acceleration = HIT_ACCELERATION;
			this.setOwner((EntityLivingBase) attacker);
		}
		return true;
	}

	@Override
	public boolean attackEntityFrom(final DamageSource source, final float amount) {
		return false;
	}

	@Override
	public boolean canBeCollidedWith() {
		return true;
	}

	@Override
	public float getCollisionBorderSize() {
		return EASIER_TO_HIT;
	}

	@SideOnly(Side.CLIENT)
	@Override
	public boolean isInRangeToRenderDist(final double distance) {
		return (this.ticksExisted >= 2 || distance >= NEAREST_AT_FIRST) && super.isInRangeToRenderDist(distance / (4.0 * 4.0));
	}

	@Override
	protected void writeEntityToNBT(final NBTTagCompound tag) {
		tag.setString(SAVED_OWNER, this.owner == null ? this.ownerId : this.owner.getUniqueID().toString());
		tag.setBoolean(SAVED_OWNER_LEFT, this.hasLeftOwner);
		tag.setDouble(SAVED_ACCELERATION, this.acceleration);
	}

	@Override
	protected void readEntityFromNBT(final NBTTagCompound tag) {
		this.owner = null;
		this.ownerId = tag.hasKey(SAVED_OWNER, STRING) && isId(tag.getString(SAVED_OWNER)) ? tag.getString(SAVED_OWNER) : "";
		this.hasLeftOwner = tag.getBoolean(SAVED_OWNER_LEFT);
		this.acceleration = tag.hasKey(SAVED_ACCELERATION, NUMBER) ? tag.getDouble(SAVED_ACCELERATION) : 0.0;
	}

	private static boolean isId(final String text) {
		try {
			UUID.fromString(text);
			return true;
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	/** Without it, clients would not know how it flies. */
	@Override
	public void writeSpawnData(final ByteBuf buffer) {
		buffer.writeInt(this.owner == null ? -1 : this.owner.getEntityId());
		buffer.writeDouble(this.motionX);
		buffer.writeDouble(this.motionY);
		buffer.writeDouble(this.motionZ);
		buffer.writeDouble(this.acceleration);
	}

	@Override
	public void readSpawnData(final ByteBuf buffer) {
		Entity thrower = this.worldObj.getEntityByID(buffer.readInt());
		this.owner = thrower instanceof EntityLivingBase ? (EntityLivingBase) thrower : null;
		this.setMotion(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
		this.acceleration = buffer.readDouble();
	}
}
