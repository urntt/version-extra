package com.urntt.versionextra.mixin.height;

import com.urntt.versionextra.height.HeightRange;
import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.height.Sections;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives chunks more sections for blocks and entities. {@link Sections} tells their order. */
@Mixin(Chunk.class)
public abstract class TallChunkMixin {
	@Unique
	private static final String versionextra$SECTIONS =
			"Lnet/minecraft/world/chunk/Chunk;storageArrays:[Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;";
	@Unique
	private static final String versionextra$ENTITIES = "Lnet/minecraft/world/chunk/Chunk;entityLists:[Lnet/minecraft/util/ClassInheritanceMultiMap;";

	@Shadow
	@Final
	@Mutable
	private ExtendedBlockStorage[] storageArrays;
	@Shadow
	@Final
	@Mutable
	private ClassInheritanceMultiMap<Entity>[] entityLists;
	@Shadow
	@Final
	private World worldObj;

	@Shadow
	public abstract void generateSkylightMap();

	@SuppressWarnings("unchecked")
	@Inject(method = "<init>(Lnet/minecraft/world/World;II)V", at = @At("RETURN"))
	private void versionextra$makeRoom(final CallbackInfo ci) {
		if (this.worldObj == null || !Heights.isTall(this.worldObj)) {
			return;
		}
		int count = Sections.count(this.worldObj);
		this.storageArrays = new ExtendedBlockStorage[count];
		this.entityLists = new ClassInheritanceMultiMap[count];
		for (int index = 0; index < count; index++) {
			this.entityLists[index] = new ClassInheritanceMultiMap<>(Entity.class);
		}
	}

	@Redirect(method = "getBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;getY()I"))
	private int versionextra$storedState(final BlockPos pos) {
		return Heights.stored(this.worldObj, pos.getY());
	}

	@ModifyVariable(method = "getBlock0", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int versionextra$storedBlock(final int y) {
		return Heights.stored(this.worldObj, y);
	}

	@Redirect(method = {"setBlockState", "getLightFor", "setLightFor", "getLightSubtracted", "getBlockMetadata(III)I"},
			at = @At(value = "FIELD", target = versionextra$SECTIONS, args = "array=get"))
	private ExtendedBlockStorage versionextra$section(final ExtendedBlockStorage[] sections, final int section) {
		return sections[Sections.index(this.worldObj, section)];
	}

	/** Where the game would add one itself, it does not know the section's place. */
	@Inject(method = "setBlockState", at = @At("HEAD"))
	private void versionextra$addSectionForBlock(final BlockPos pos, final IBlockState state, final CallbackInfoReturnable<IBlockState> cir) {
		if (state.getBlock() != Blocks.air) {
			this.versionextra$addSection(pos.getY());
		}
	}

	@Inject(method = "setLightFor", at = @At("HEAD"))
	private void versionextra$addSectionForLight(final EnumSkyBlock kind, final BlockPos pos, final int light, final CallbackInfo ci) {
		this.versionextra$addSection(pos.getY());
	}

	@Unique
	private void versionextra$addSection(final int y) {
		if (!Heights.isTall(this.worldObj) || !Heights.isInside(this.worldObj, y)) {
			return;
		}
		int index = Sections.index(this.worldObj, y >> Sections.BITS);
		if (this.storageArrays[index] == null) {
			this.storageArrays[index] = new ExtendedBlockStorage(y & -Sections.SIZE, !this.worldObj.provider.getHasNoSky());
			this.generateSkylightMap();
		}
	}

	/** What the game reads from its own files, and other mods from theirs, has the sections of 1.8.9. */
	@Inject(method = "setStorageArrays", at = @At("HEAD"), cancellable = true)
	private void versionextra$setOldSections(final ExtendedBlockStorage[] sections, final CallbackInfo ci) {
		if (sections.length < this.storageArrays.length && sections.length == HeightRange.OLD.top() >> Sections.BITS) {
			System.arraycopy(sections, 0, this.storageArrays, 0, sections.length);
			ci.cancel();
		}
	}

	/** The highest one, as the ones below 0 come last. */
	@Inject(method = "getTopFilledSegment", at = @At("HEAD"), cancellable = true)
	private void versionextra$topSection(final CallbackInfoReturnable<Integer> cir) {
		if (Heights.isTall(this.worldObj)) {
			int top = 0;
			for (ExtendedBlockStorage section : this.storageArrays) {
				if (section != null) {
					top = Math.max(top, section.getYLocation());
				}
			}
			cir.setReturnValue(top);
		}
	}

	@Inject(method = "getAreLevelsEmpty", at = @At("HEAD"), cancellable = true)
	private void versionextra$areEmpty(final int from, final int to, final CallbackInfoReturnable<Boolean> cir) {
		if (!Heights.isTall(this.worldObj)) {
			return;
		}
		int last = Math.min(to, Heights.top(this.worldObj) - 1) >> Sections.BITS;
		for (int number = Math.max(from, Heights.bottom(this.worldObj)) >> Sections.BITS; number <= last; number++) {
			ExtendedBlockStorage section = this.versionextra$section(this.storageArrays, number);
			if (section != null && !section.isEmpty()) {
				cir.setReturnValue(false);
				return;
			}
		}
		cir.setReturnValue(true);
	}

	@Unique
	private int versionextra$entitySection(final int section) {
		return MathHelper.clamp_int(section, Heights.bottom(this.worldObj) >> Sections.BITS, (Heights.top(this.worldObj) >> Sections.BITS) - 1);
	}

	@Redirect(method = "addEntity", at = @At(value = "INVOKE", ordinal = 2, target = "Lnet/minecraft/util/MathHelper;floor_double(D)I"))
	private int versionextra$addToSection(final double section) {
		return Sections.index(this.worldObj, this.versionextra$entitySection(MathHelper.floor_double(section)));
	}

	@Inject(method = "addEntity", at = @At("RETURN"))
	private void versionextra$rememberSection(final Entity entity, final CallbackInfo ci) {
		entity.chunkCoordY = this.versionextra$entitySection(MathHelper.floor_double(entity.posY / Sections.SIZE));
	}

	@ModifyVariable(method = "removeEntityAtIndex", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int versionextra$removeFromSection(final int section) {
		return Sections.index(this.worldObj, this.versionextra$entitySection(section));
	}

	@Redirect(method = {"getEntitiesWithinAABBForEntity", "getEntitiesOfTypeWithinAAAB"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/MathHelper;clamp_int(III)I"))
	private int versionextra$searchSection(final int section, final int lowest, final int highest) {
		return this.versionextra$entitySection(section);
	}

	@Redirect(method = {"getEntitiesWithinAABBForEntity", "getEntitiesOfTypeWithinAAAB"},
			at = @At(value = "FIELD", target = versionextra$ENTITIES, args = "array=get"))
	private ClassInheritanceMultiMap<Entity> versionextra$entities(final ClassInheritanceMultiMap<Entity>[] lists, final int section) {
		return lists[Sections.index(this.worldObj, section)];
	}
}
