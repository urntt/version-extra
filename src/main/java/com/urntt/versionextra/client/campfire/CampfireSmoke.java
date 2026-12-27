package com.urntt.versionextra.client.campfire;

import com.urntt.versionextra.VersionExtraMod;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The smoke of a campfire, which rises high, and higher still if there is hay below ({@code CampfireSmokeParticle}). */
public final class CampfireSmoke extends EntityFX {
	private static final int PICTURES = 12;
	private static final TextureAtlasSprite[] SPRITES = new TextureAtlasSprite[PICTURES];
	/** What takes its picture from the texture of all blocks. */
	private static final int BLOCK_LAYER = 1;
	private static final float SCALE = 3.0F;
	private static final float SIZE = 0.25F;
	private static final int SIGNAL_LIFE = 280;
	private static final int COSY_LIFE = 80;
	private static final int LONGER_LIFE = 50;
	private static final float SIGNAL_ALPHA = 0.95F;
	private static final float COSY_ALPHA = 0.9F;
	private static final int FADING_TICKS = 60;
	private static final float FADING = 0.015F;
	private static final float LOWEST_ALPHA = 0.01F;
	private static final double RISE = 0.07;
	private static final float DIFFERENT_RISE = 500.0F;
	private static final double WEIGHT = 3.0E-6;
	private static final float DRIFT = 5000.0F;

	private CampfireSmoke(final World world, final double x, final double y, final double z, final boolean isSignal) {
		super(world, x, y, z);
		this.particleScale *= SCALE;
		this.setSize(SIZE, SIZE);
		this.particleMaxAge = this.rand.nextInt(LONGER_LIFE) + (isSignal ? SIGNAL_LIFE : COSY_LIFE);
		this.motionY = RISE + this.rand.nextFloat() / DIFFERENT_RISE;
		this.setAlphaF(isSignal ? SIGNAL_ALPHA : COSY_ALPHA);
		this.setParticleIcon(SPRITES[this.rand.nextInt(PICTURES)]);
	}

	/** Shows a puff above the campfire at {@code pos}, with some ordinary smoke if it goes out. */
	public static void show(final World world, final BlockPos pos, final boolean isSignal, final boolean isGoingOut) {
		Random random = world.rand;
		Minecraft.getMinecraft().effectRenderer.addEffect(new CampfireSmoke(world, pos.getX() + 0.5 + around(random, 3.0),
				pos.getY() + random.nextDouble() + random.nextDouble(), pos.getZ() + 0.5 + around(random, 3.0), isSignal));
		if (isGoingOut) {
			world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, pos.getX() + 0.5 + around(random, 4.0), pos.getY() + 0.4,
					pos.getZ() + 0.5 + around(random, 4.0), 0.0, 0.005, 0.0);
		}
	}

	/** Anything up to a part of a block to both sides. */
	private static double around(final Random random, final double part) {
		return random.nextDouble() / part * (random.nextBoolean() ? 1 : -1);
	}

	@Override
	public void onUpdate() {
		this.prevPosX = this.posX;
		this.prevPosY = this.posY;
		this.prevPosZ = this.posZ;
		if (this.particleAge++ >= this.particleMaxAge || this.particleAlpha <= 0.0F) {
			this.setDead();
			return;
		}
		this.motionX += this.rand.nextFloat() / DRIFT * (this.rand.nextBoolean() ? 1 : -1);
		this.motionZ += this.rand.nextFloat() / DRIFT * (this.rand.nextBoolean() ? 1 : -1);
		this.motionY -= WEIGHT;
		this.moveEntity(this.motionX, this.motionY, this.motionZ);
		if (this.particleAge >= this.particleMaxAge - FADING_TICKS && this.particleAlpha > LOWEST_ALPHA) {
			this.setAlphaF(Math.max(this.particleAlpha - FADING, 0.0F));
		}
	}

	@Override
	public int getFXLayer() {
		return BLOCK_LAYER;
	}

	/** Adds the pictures to the texture of all blocks, and finds them again whenever that is made. */
	public static final class Pictures {
		@SubscribeEvent
		public void onTextures(final TextureStitchEvent.Pre event) {
			if (event.map != Minecraft.getMinecraft().getTextureMapBlocks()) {
				return;
			}
			for (int picture = 0; picture < PICTURES; picture++) {
				SPRITES[picture] = event.map.registerSprite(new ResourceLocation(VersionExtraMod.MOD_ID, "particle/big_smoke_" + picture));
			}
		}
	}
}
