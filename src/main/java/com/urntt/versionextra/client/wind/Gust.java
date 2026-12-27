package com.urntt.versionextra.client.wind;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A swirl of wind, which stays where it is ({@code GustParticle}). */
public final class Gust extends EntityFX {
	private static final int PICTURES = 12;
	private static final TextureAtlasSprite[] SPRITES = new TextureAtlasSprite[PICTURES];
	/** What takes its picture from the texture of all blocks. */
	private static final int BLOCK_LAYER = 1;
	/** What is not drawn itself has this layer. */
	private static final int NO_LAYER = 3;
	private static final int SHORTEST_LIFE = 12;
	private static final int LONGER_LIFE = 4;
	/** Two blocks wide: the game draws a tenth of it to both sides. */
	private static final float SCALE = 10.0F;
	private static final int FULL_LIGHT = 0xF000F0;

	private Gust(final World world, final double x, final double y, final double z) {
		super(world, x, y, z);
		this.particleScale = SCALE;
		this.particleMaxAge = SHORTEST_LIFE + this.rand.nextInt(LONGER_LIFE);
		this.motionX = 0.0;
		this.motionY = 0.0;
		this.motionZ = 0.0;
		this.choosePicture();
	}

	/** Shows the gusts of a burst at {@code center}; {@code areMany} for strong ones. */
	public static void start(final World world, final Vec3 center, final boolean areMany) {
		Minecraft.getMinecraft().effectRenderer.addEffect(new Source(world, center, areMany));
	}

	private void choosePicture() {
		this.setParticleIcon(SPRITES[Math.min(this.particleAge * (PICTURES - 1) / this.particleMaxAge, PICTURES - 1)]);
	}

	@Override
	public void onUpdate() {
		this.prevPosX = this.posX;
		this.prevPosY = this.posY;
		this.prevPosZ = this.posZ;
		if (this.particleAge++ >= this.particleMaxAge) {
			this.setDead();
		} else {
			this.choosePicture();
		}
	}

	@Override
	public int getFXLayer() {
		return BLOCK_LAYER;
	}

	@Override
	public int getBrightnessForRender(final float partialTicks) {
		return FULL_LIGHT;
	}

	/** Lets three gusts appear around it, again and again ({@code GustSeedParticle}). */
	private static final class Source extends EntityFX {
		private static final int AT_ONCE = 3;
		private static final double WIDTH = 1.0;
		private static final int LAST_TICK = 3;
		private static final int PERIOD = 3;
		private static final double LARGE_WIDTH = 3.0;
		private static final int LARGE_LAST_TICK = 7;

		private final boolean areMany;

		private Source(final World world, final Vec3 center, final boolean areMany) {
			super(world, center.xCoord, center.yCoord, center.zCoord);
			this.areMany = areMany;
			this.particleMaxAge = areMany ? LARGE_LAST_TICK : LAST_TICK;
		}

		@Override
		public void onUpdate() {
			if (this.areMany || this.particleAge % PERIOD == 0) {
				double width = this.areMany ? LARGE_WIDTH : WIDTH;
				for (int count = 0; count < AT_ONCE; count++) {
					Minecraft.getMinecraft().effectRenderer.addEffect(new Gust(this.worldObj,
							this.posX + (this.rand.nextDouble() - this.rand.nextDouble()) * width,
							this.posY + (this.rand.nextDouble() - this.rand.nextDouble()) * width,
							this.posZ + (this.rand.nextDouble() - this.rand.nextDouble()) * width));
				}
			}
			if (this.particleAge++ == this.particleMaxAge) {
				this.setDead();
			}
		}

		@Override
		public void renderParticle(final WorldRenderer renderer, final Entity viewer, final float partialTicks, final float rotationX,
				final float rotationZ, final float rotationYZ, final float rotationXY, final float rotationXZ) {
		}

		@Override
		public int getFXLayer() {
			return NO_LAYER;
		}
	}

	/** Adds the pictures to the texture of all blocks, and finds them again whenever that is made. */
	public static final class Pictures {
		@SubscribeEvent
		public void onTextures(final TextureStitchEvent.Pre event) {
			if (event.map != Minecraft.getMinecraft().getTextureMapBlocks()) {
				return;
			}
			for (int picture = 0; picture < PICTURES; picture++) {
				SPRITES[picture] = event.map.registerSprite(new ResourceLocation(VersionExtraMod.MOD_ID, "particle/gust_" + picture));
			}
		}
	}
}
