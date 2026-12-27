package com.urntt.versionextra.wind;

import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.network.ExtraNetwork;
import com.urntt.versionextra.network.WindMessage;
import com.urntt.versionextra.spear.Momentum;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * An explosion that hurts nobody and breaks nothing: it pushes away whoever is near, and moves levers, buttons, and what is
 * made of wood and opens ({@code ServerExplosion} with {@code TRIGGER_BLOCK}).
 */
public final class WindBurst {
	/** From this radius on, more gusts are seen. */
	private static final float LARGE = 2.0F;
	private static final double HEARD_AND_SEEN = 64.0 * 64.0;
	private static final int RAYS = 16;
	private static final float STEP = 0.3F;
	private static final float LOSS = 0.22500001F;
	private static final double PROTECTION = 0.15;

	private final World world;
	private final Entity source;
	private final EntityLivingBase owner;
	private final Vec3 center;
	private final float radius;
	private float strength = 1.0F;
	private boolean isSoftening;

	/** @param source what bursts, which is not pushed itself; {@code owner} whose doing it is, or {@code null} */
	public WindBurst(final World world, final Entity source, final EntityLivingBase owner, final Vec3 center, final float radius) {
		this.world = world;
		this.source = source;
		this.owner = owner;
		this.center = center;
		this.radius = radius;
	}

	/** Pushes that many times as hard as an ordinary explosion. */
	public WindBurst strength(final float times) {
		this.strength = times;
		return this;
	}

	/** Lets players whom it pushes only fall as deep as from where they are now. */
	public WindBurst softensFalls() {
		this.isSoftening = true;
		return this;
	}

	/** Bursts, on the server. */
	public void start(final String sound, final float volume) {
		List<BlockPos> blocks = this.findBlocks();
		this.pushEntities();
		Collections.shuffle(blocks, this.world.rand);
		blocks.forEach(this::move);
		float pitch = (1.0F + (this.world.rand.nextFloat() - this.world.rand.nextFloat()) * 0.2F) * 0.7F;
		this.world.playSoundEffect(this.center.xCoord, this.center.yCoord, this.center.zCoord, sound, volume, pitch);
		for (EntityPlayer player : this.world.playerEntities) {
			if (player.getDistanceSq(this.center.xCoord, this.center.yCoord, this.center.zCoord) < HEARD_AND_SEEN) {
				ExtraNetwork.send((EntityPlayerMP) player, WindMessage.gusts(this.center, this.radius >= LARGE));
			}
		}
	}

	/** The blocks that rays to all sides reach. Only bedrock and barriers stop them. */
	private List<BlockPos> findBlocks() {
		Set<BlockPos> blocks = new LinkedHashSet<>();
		for (int x = 0; x < RAYS; x++) {
			for (int y = 0; y < RAYS; y++) {
				for (int z = 0; z < RAYS; z++) {
					if (isAtEdge(x) || isAtEdge(y) || isAtEdge(z)) {
						this.addRay(blocks, new Vec3(direction(x), direction(y), direction(z)).normalize());
					}
				}
			}
		}
		return new ArrayList<>(blocks);
	}

	private static boolean isAtEdge(final int number) {
		return number == 0 || number == RAYS - 1;
	}

	private static double direction(final int number) {
		return number / (RAYS - 1.0F) * 2.0F - 1.0F;
	}

	private void addRay(final Set<BlockPos> blocks, final Vec3 direction) {
		Vec3 place = this.center;
		for (float left = this.radius * (0.7F + this.world.rand.nextFloat() * 0.6F); left > 0.0F; left -= LOSS) {
			BlockPos pos = new BlockPos(place);
			Block block = this.world.getBlockState(pos).getBlock();
			if (!Heights.isInside(this.world, pos.getY()) || block == Blocks.bedrock || block == Blocks.barrier) {
				return;
			}
			blocks.add(pos);
			place = place.addVector(direction.xCoord * STEP, direction.yCoord * STEP, direction.zCoord * STEP);
		}
	}

	private void pushEntities() {
		double reach = this.radius * 2.0F;
		AxisAlignedBB near = new AxisAlignedBB(MathHelper.floor_double(this.center.xCoord - reach - 1.0),
				MathHelper.floor_double(this.center.yCoord - reach - 1.0), MathHelper.floor_double(this.center.zCoord - reach - 1.0),
				MathHelper.floor_double(this.center.xCoord + reach + 1.0), MathHelper.floor_double(this.center.yCoord + reach + 1.0),
				MathHelper.floor_double(this.center.zCoord + reach + 1.0));
		for (Entity entity : this.world.getEntitiesWithinAABBExcludingEntity(this.source, near)) {
			double distance = Math.sqrt(entity.getDistanceSq(this.center.xCoord, this.center.yCoord, this.center.zCoord)) / reach;
			if (distance <= 1.0 && !isUnmoved(entity)) {
				this.push(entity, distance);
			}
		}
	}

	/** What lies or hangs there stays there. */
	private static boolean isUnmoved(final Entity entity) {
		return entity instanceof EntityItem || entity instanceof EntityHanging || entity instanceof EntityArmorStand
				|| entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator();
	}

	private void push(final Entity entity, final double distance) {
		boolean isFlying = entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying;
		if (entity.ridingEntity == null && !isFlying) {
			Vec3 middle = new Vec3(entity.posX, entity.posY + (entity instanceof EntityTNTPrimed ? 0.0 : entity.getEyeHeight()), entity.posZ);
			double power = (1.0 - distance) * this.exposure(entity) * this.strength * (1.0 - resistance(entity));
			Vec3 way = middle.subtract(this.center).normalize();
			Vec3 push = new Vec3(way.xCoord * power, way.yCoord * power, way.zCoord * power);
			if (entity instanceof EntityPlayerMP) {
				// Players move themselves.
				ExtraNetwork.send((EntityPlayerMP) entity, WindMessage.push(push));
				Momentum.add((EntityPlayerMP) entity, push);
			} else {
				entity.addVelocity(push.xCoord, push.yCoord, push.zCoord);
				entity.velocityChanged = true;
			}
		}
		if (entity instanceof EntityWindCharge) {
			((EntityWindCharge) entity).setOwner(this.owner);
		} else if (entity instanceof EntityLargeFireball) {
			((EntityLargeFireball) entity).shootingEntity = this.owner;
		}
		if (entity instanceof EntityPlayerMP) {
			if (this.isSoftening) {
				SoftFalls.start((EntityPlayerMP) entity, entity.posY);
			} else {
				SoftFalls.stopWaiting((EntityPlayerMP) entity);
			}
		}
	}

	/** Which part of {@code entity} no solid block hides. 1.8.9's own way to find it lets grass and flowers hide it. */
	private double exposure(final Entity entity) {
		AxisAlignedBB box = entity.getEntityBoundingBox();
		double stepX = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0);
		double stepY = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0);
		double stepZ = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0);
		double offsetX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
		double offsetZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;
		int seen = 0;
		int all = 0;
		for (double x = 0.0; x <= 1.0; x += stepX) {
			for (double y = 0.0; y <= 1.0; y += stepY) {
				for (double z = 0.0; z <= 1.0; z += stepZ) {
					Vec3 place = new Vec3(box.minX + (box.maxX - box.minX) * x + offsetX, box.minY + (box.maxY - box.minY) * y,
							box.minZ + (box.maxZ - box.minZ) * z + offsetZ);
					if (this.world.rayTraceBlocks(place, this.center, false, true, false) == null) {
						seen++;
					}
					all++;
				}
			}
		}
		return (double) seen / all;
	}

	/** Which part of the push armor with blast protection takes away. */
	private static double resistance(final Entity entity) {
		if (!(entity instanceof EntityLivingBase)) {
			return 0.0;
		}
		int levels = 0;
		for (int slot = 1; slot < 5; slot++) {
			ItemStack armor = ((EntityLivingBase) entity).getEquipmentInSlot(slot);
			levels += armor == null ? 0 : EnchantmentHelper.getEnchantmentLevel(Enchantment.blastProtection.effectId, armor);
		}
		return Math.min(levels * PROTECTION, 1.0);
	}

	/** Uses the block at {@code pos} if it is a lever or a button, or opens or closes it. */
	private void move(final BlockPos pos) {
		IBlockState state = this.world.getBlockState(pos);
		Block block = state.getBlock();
		if (block instanceof BlockLever || block instanceof BlockButton) {
			// A pressed button stays so for as long as before.
			block.onBlockActivated(this.world, pos, state, null, EnumFacing.UP, 0.0F, 0.0F, 0.0F);
		} else if (block instanceof BlockDoor) {
			IBlockState whole = block.getActualState(state, this.world, pos);
			if (block.getMaterial() != Material.iron && state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.LOWER
					&& !whole.getValue(BlockDoor.POWERED)) {
				((BlockDoor) block).toggleDoor(this.world, pos, !state.getValue(BlockDoor.OPEN));
			}
		} else if (block instanceof BlockTrapDoor) {
			if (block.getMaterial() != Material.iron && !this.world.isBlockPowered(pos)) {
				this.toggle(pos, state.cycleProperty(BlockTrapDoor.OPEN), !state.getValue(BlockTrapDoor.OPEN));
			}
		} else if (block instanceof BlockFenceGate && !state.getValue(BlockFenceGate.POWERED)) {
			this.toggle(pos, state.cycleProperty(BlockFenceGate.OPEN), !state.getValue(BlockFenceGate.OPEN));
		}
	}

	private void toggle(final BlockPos pos, final IBlockState state, final boolean isOpen) {
		this.world.setBlockState(pos, state, 2);
		this.world.playAuxSFXAtEntity(null, isOpen ? 1003 : 1006, pos, 0);
	}
}
