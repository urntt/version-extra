package com.urntt.versionextra.client.mace;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityDiggingFX;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Dust of the ground that a mace throws up ({@code ParticleUtils.spawnSmashAttackParticles}). */
public final class SmashDust extends EntityDiggingFX {
	private static final int IN_THE_MIDDLE = 250;
	private static final int AROUND = 500;
	private static final double DISTANCE = 3.5;
	private static final int SHORTEST_LIFE = 20;
	private static final int LONGER_LIFE = 20;

	private SmashDust(final World world, final double x, final double y, final double z, final double speedY, final IBlockState state) {
		super(world, x, y, z, 0.0, 0.0, 0.0, state);
		this.motionX = this.rand.nextGaussian() / 30.0;
		this.motionY = speedY + this.rand.nextGaussian() / 2.0;
		this.motionZ = this.rand.nextGaussian() / 30.0;
		this.particleMaxAge = SHORTEST_LIFE + this.rand.nextInt(LONGER_LIFE);
	}

	/** Raises dust from the block at {@code ground}: some in the middle, and more in a circle. */
	public static void start(final World world, final BlockPos ground) {
		IBlockState state = world.getBlockState(ground);
		if (state.getBlock().getRenderType() == -1) {
			return;
		}
		Random random = world.rand;
		for (int number = 0; number < IN_THE_MIDDLE; number++) {
			add(world, ground, 0.0, 0.0, random.nextGaussian() * 0.2F, state);
		}
		for (int number = 0; number < AROUND; number++) {
			add(world, ground, DISTANCE * Math.cos(number), DISTANCE * Math.sin(number), random.nextGaussian() * 0.05F, state);
		}
	}

	private static void add(final World world, final BlockPos ground, final double x, final double z, final double speedY, final IBlockState state) {
		SmashDust dust = new SmashDust(world, ground.getX() + 0.5 + x + world.rand.nextGaussian() / 2.0, ground.getY() + 1.0,
				ground.getZ() + 0.5 + z + world.rand.nextGaussian() / 2.0, speedY, state);
		dust.setBlockPos(ground);
		Minecraft.getMinecraft().effectRenderer.addEffect(dust);
	}
}
