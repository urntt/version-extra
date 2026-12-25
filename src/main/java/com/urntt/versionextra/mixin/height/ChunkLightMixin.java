package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.Sections;
import com.urntt.versionextra.height.TallChunk;
import net.minecraft.block.material.Material;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the sky shine into all sections of chunks that have more than 1.8.9's. The others are left to the game. */
@Mixin(Chunk.class)
public abstract class ChunkLightMixin implements TallChunk {
	@Unique
	private static final int versionextra$FULL_LIGHT = 15;
	@Unique
	private static final int versionextra$MASK = Sections.SIZE - 1;
	/** What the game writes for a column that it has not looked at. */
	@Unique
	private static final int versionextra$UNKNOWN = -999;

	@Shadow
	@Final
	private ExtendedBlockStorage[] storageArrays;
	@Shadow
	@Final
	private World worldObj;
	@Shadow
	@Final
	public int xPosition;
	@Shadow
	@Final
	public int zPosition;
	@Shadow
	@Final
	private int[] heightMap;
	@Shadow
	@Final
	private int[] precipitationHeightMap;
	@Shadow
	private int heightMapMinimum;
	@Shadow
	private boolean isModified;

	@Shadow
	public abstract int getTopFilledSegment();

	@Shadow
	private int getBlockLightOpacity(final int x, final int y, final int z) {
		throw new AssertionError();
	}

	@Shadow
	private void updateSkylightNeighborHeight(final int x, final int z, final int from, final int to) {
		throw new AssertionError();
	}

	@Unique
	private ExtendedBlockStorage versionextra$sectionAt(final int y) {
		return this.storageArrays[Sections.index(this.worldObj, y >> Sections.BITS)];
	}

	/** The height below which the sky does not shine at full brightness, searched from {@code y} down. */
	@Unique
	private int versionextra$height(final int x, final int y, final int z) {
		int bottom = Heights.bottom(this.worldObj);
		int height = Math.min(y, Heights.top(this.worldObj));
		while (height > bottom) {
			if (this.versionextra$sectionAt(height - 1) == null) {
				height = height - 1 & ~versionextra$MASK;
			} else if (this.getBlockLightOpacity(x, height - 1, z) == 0) {
				height--;
			} else {
				break;
			}
		}
		return height;
	}

	@Unique
	private void versionextra$setSkyLight(final int x, final int y, final int z, final int light) {
		ExtendedBlockStorage section = this.versionextra$sectionAt(y);
		if (section != null) {
			section.setExtSkylightValue(x, y & versionextra$MASK, z, light);
		}
	}

	@Unique
	private void versionextra$tellOfLight(final int x, final int y, final int z) {
		if (this.versionextra$sectionAt(y) != null) {
			this.worldObj.notifyLightSet(new BlockPos((this.xPosition << Sections.BITS) + x, y, (this.zPosition << Sections.BITS) + z));
		}
	}

	@Override
	public void versionextra$findHeights() {
		int top = this.getTopFilledSegment() + Sections.SIZE;
		this.heightMapMinimum = Integer.MAX_VALUE;
		for (int column = 0; column < this.heightMap.length; column++) {
			int height = this.versionextra$height(column & versionextra$MASK, top, column >> Sections.BITS);
			this.heightMap[column] = height;
			this.heightMapMinimum = Math.min(this.heightMapMinimum, height);
			this.precipitationHeightMap[column] = versionextra$UNKNOWN;
		}
		this.isModified = true;
	}

	@Inject(method = "generateSkylightMap", at = @At("HEAD"), cancellable = true)
	private void versionextra$shine(final CallbackInfo ci) {
		if (!Heights.isTall(this.worldObj)) {
			return;
		}
		this.versionextra$findHeights();
		if (!this.worldObj.provider.getHasNoSky()) {
			int top = this.getTopFilledSegment() + Sections.SIZE;
			for (int column = 0; column < this.heightMap.length; column++) {
				this.versionextra$shineInto(column & versionextra$MASK, top, column >> Sections.BITS);
			}
		}
		ci.cancel();
	}

	@Unique
	private void versionextra$shineInto(final int x, final int top, final int z) {
		int bottom = Heights.bottom(this.worldObj);
		int light = versionextra$FULL_LIGHT;
		for (int y = top - 1; y >= bottom; y--) {
			int opacity = this.getBlockLightOpacity(x, y, z);
			light -= opacity == 0 && light < versionextra$FULL_LIGHT ? 1 : opacity;
			if (light <= 0) {
				break;
			}
			this.versionextra$setSkyLight(x, y, z, light);
			this.versionextra$tellOfLight(x, y, z);
		}
	}

	/** Called when what is at {@code y - 1} takes more or less light away than before. */
	@Inject(method = "relightBlock", at = @At("HEAD"), cancellable = true)
	private void versionextra$relight(final int x, final int y, final int z, final CallbackInfo ci) {
		if (!Heights.isTall(this.worldObj)) {
			return;
		}
		ci.cancel();
		int column = z << Sections.BITS | x;
		int before = this.heightMap[column];
		int height = this.versionextra$height(x, Math.max(before, y), z);
		if (height == before) {
			return;
		}
		int worldX = (this.xPosition << Sections.BITS) + x;
		int worldZ = (this.zPosition << Sections.BITS) + z;
		this.worldObj.markBlocksDirtyVertical(worldX, worldZ, height, before);
		this.heightMap[column] = height;
		this.heightMapMinimum = Math.min(this.heightMapMinimum, height);
		this.isModified = true;
		if (this.worldObj.provider.getHasNoSky()) {
			return;
		}
		int from = Math.min(before, height);
		int to = Math.max(before, height);
		for (int changed = from; changed < to; changed++) {
			this.versionextra$setSkyLight(x, changed, z, height < before ? versionextra$FULL_LIGHT : 0);
			this.versionextra$tellOfLight(x, changed, z);
		}
		int light = versionextra$FULL_LIGHT;
		for (int below = height - 1; below >= Heights.bottom(this.worldObj) && light > 0; below--) {
			light = Math.max(light - Math.max(this.getBlockLightOpacity(x, below, z), 1), 0);
			this.versionextra$setSkyLight(x, below, z, light);
		}
		for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
			this.updateSkylightNeighborHeight(worldX + side.getFrontOffsetX(), worldZ + side.getFrontOffsetZ(), from, to);
		}
		this.updateSkylightNeighborHeight(worldX, worldZ, from, to);
	}

	/** Where rain and snow end. Without anything in their way, that is the bottom. */
	@Inject(method = "getPrecipitationHeight", at = @At("HEAD"), cancellable = true)
	private void versionextra$rainDown(final BlockPos pos, final CallbackInfoReturnable<BlockPos> cir) {
		if (!Heights.isTall(this.worldObj)) {
			return;
		}
		int column = (pos.getZ() & versionextra$MASK) << Sections.BITS | pos.getX() & versionextra$MASK;
		if (this.precipitationHeightMap[column] == versionextra$UNKNOWN) {
			int bottom = Heights.bottom(this.worldObj);
			int y = this.getTopFilledSegment() + Sections.SIZE;
			while (y > bottom && !versionextra$holdsRain(((Chunk) (Object) this).getBlock(new BlockPos(pos.getX(), y - 1, pos.getZ())).getMaterial())) {
				y--;
			}
			this.precipitationHeightMap[column] = y;
		}
		cir.setReturnValue(new BlockPos(pos.getX(), this.precipitationHeightMap[column], pos.getZ()));
	}

	@Unique
	private static boolean versionextra$holdsRain(final Material material) {
		return material.blocksMovement() || material.isLiquid();
	}
}
