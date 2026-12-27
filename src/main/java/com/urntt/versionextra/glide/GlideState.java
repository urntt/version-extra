package com.urntt.versionextra.glide;

import com.urntt.versionextra.item.ItemElytra;
import com.urntt.versionextra.mixin.entity.EntityAccessor;
import com.urntt.versionextra.sound.ExtraSounds;
import com.urntt.versionextra.trident.SpinAttack;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.Loader;

/** What the mod remembers about a player's wings: for how long they glide, how fast, and how low they lie while doing so, or in a {@link SpinAttack}. */
public final class GlideState {
	/** The box and the eyes of a gliding player ({@code Pose.FALL_FLYING}). */
	private static final float WIDTH = 0.6F;
	private static final float LOW_HEIGHT = 0.6F;
	public static final float LOW_EYES = 0.4F;
	private static final float STANDING_HEIGHT = 1.8F;
	/** How much smaller the box is that has to fit. */
	private static final double MARGIN = 1.0E-7;
	private static final Vec3 REST = new Vec3(0.0, 0.0, 0.0);

	private final WingAngles wings = new WingAngles();
	private Vec3 movement = REST;
	private Vec3 lastMovement = REST;
	private int ticks;
	private boolean isLow;
	/** What the player wore on the chest, once {@link #knowsWorn}. */
	private ItemStack worn;
	private boolean knowsWorn;

	/** For how many ticks the player has been gliding. */
	public int ticks() {
		return this.ticks;
	}

	/** Whether the player is as low as someone who glides. They stay so where they have no room to stand up. */
	public boolean isLow() {
		return this.isLow;
	}

	public WingAngles wings() {
		return this.wings;
	}

	/** How far the player moves in a tick, between the last tick and this one. */
	public Vec3 movement(final float partialTicks) {
		return new Vec3(this.lastMovement.xCoord + (this.movement.xCoord - this.lastMovement.xCoord) * partialTicks,
				this.lastMovement.yCoord + (this.movement.yCoord - this.lastMovement.yCoord) * partialTicks,
				this.lastMovement.zCoord + (this.movement.zCoord - this.lastMovement.zCoord) * partialTicks);
	}

	/** Called at the end of each tick of the player. */
	public void tick(final EntityPlayer player) {
		boolean isGliding = Gliding.isGliding(player);
		this.ticks = isGliding ? this.ticks + 1 : 0;
		this.lastMovement = this.movement;
		this.movement = Gliding.movement(player);
		this.wings.tick(isGliding ? this.movement : null, player.isSneaking());
		this.lie(player, isGliding || SpinAttack.isActive(player));
		if (!player.worldObj.isRemote) {
			this.hearWings(player);
		}
	}

	private void lie(final EntityPlayer player, final boolean isInAir) {
		// The game gives them a small box of their own.
		if (player.isPlayerSleeping() || !player.isEntityAlive()) {
			this.isLow = false;
		} else if (isInAir) {
			this.isLow = true;
			((EntityAccessor) player).versionextra$setSize(WIDTH, LOW_HEIGHT);
		} else if (this.isLow) {
			// version-forge has just set the height the player should have; the game never does.
			float height = Loader.isModLoaded("version") ? player.height : STANDING_HEIGHT;
			this.isLow = !fits(player, height);
			((EntityAccessor) player).versionextra$setSize(WIDTH, this.isLow ? LOW_HEIGHT : height);
		}
	}

	private static boolean fits(final EntityPlayer player, final float height) {
		double side = WIDTH / 2.0;
		AxisAlignedBB box = new AxisAlignedBB(player.posX - side, player.posY, player.posZ - side, player.posX + side,
				player.posY + height, player.posZ + side);
		return player.isSpectator() || player.worldObj.getCollidingBoundingBoxes(player, box.contract(MARGIN, MARGIN, MARGIN)).isEmpty();
	}

	/** Putting an elytra on makes a sound ({@code LivingEntity.onEquipItem}), but having one on when joining does not. */
	private void hearWings(final EntityPlayer player) {
		ItemStack stack = Gliding.chest(player);
		boolean isNew = stack != null && stack.getItem() instanceof ItemElytra && !isSame(this.worn, stack);
		if (this.knowsWorn && isNew && !player.isSpectator()) {
			ExtraSounds.play(player, ExtraSounds.ELYTRA_EQUIP, 1.0F, 1.0F);
		}
		this.worn = ItemStack.copyItemStack(stack);
		this.knowsWorn = true;
	}

	/** Whether {@code after} can be {@code before} after some gliding, which only wears it off. */
	private static boolean isSame(final ItemStack before, final ItemStack after) {
		return before != null && before.getItem() == after.getItem() && before.getItemDamage() <= after.getItemDamage()
				&& ItemStack.areItemStackTagsEqual(before, after);
	}
}
