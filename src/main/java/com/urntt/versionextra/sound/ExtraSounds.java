package com.urntt.versionextra.sound;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlockSounds;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** The sound events of the mod's content, by the names the newer game gives them. Everyone on the server knows them. */
public final class ExtraSounds {
	public static final String ELYTRA_EQUIP = VersionExtraMod.MOD_ID + ":item.armor.equip_elytra";
	/** Only heard with urntt/version-forge, which has the sounds of armor. */
	public static final String NETHERITE_EQUIP = VersionExtraMod.MOD_ID + ":item.armor.equip_netherite";
	public static final String ELYTRA_FLYING = VersionExtraMod.MOD_ID + ":item.elytra.flying";
	public static final String SHIELD_BLOCK = VersionExtraMod.MOD_ID + ":item.shield.block";
	public static final String SHIELD_BREAK = VersionExtraMod.MOD_ID + ":item.shield.break";
	public static final String GRINDSTONE_USE = VersionExtraMod.MOD_ID + ":block.grindstone.use";
	public static final String SMITHING_TABLE_USE = VersionExtraMod.MOD_ID + ":block.smithing_table.use";
	public static final Block.SoundType ANCIENT_DEBRIS_BLOCK = new ExtraBlockSounds(VersionExtraMod.MOD_ID + ":block.ancient_debris");
	public static final Block.SoundType NETHERITE_BLOCK = new ExtraBlockSounds(VersionExtraMod.MOD_ID + ":block.netherite_block");
	public static final String TOTEM_USE = VersionExtraMod.MOD_ID + ":item.totem.use";
	private static final float LOWEST_PITCH = 0.8F;
	private static final float PITCHES = 0.4F;
	private static final float LOWEST_BLOCK_PITCH = 0.9F;
	private static final float BLOCK_PITCHES = 0.1F;

	private ExtraSounds() {
	}

	/** Plays the sound event {@code name} where {@code entity} is, for everyone near on a server. */
	public static void play(final Entity entity, final String name, final float volume, final float pitch) {
		entity.worldObj.playSoundEffect(entity.posX, entity.posY, entity.posZ, name, volume, pitch);
	}

	/** Plays the sound event {@code name} of a block that is used at {@code pos}. */
	public static void playUse(final World world, final BlockPos pos, final String name) {
		world.playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, name, 1.0F,
				LOWEST_BLOCK_PITCH + world.rand.nextFloat() * BLOCK_PITCHES);
	}

	/** The pitch of blocked hits and broken shields, which is another one each time. */
	public static float anyPitch(final Entity entity) {
		return LOWEST_PITCH + entity.worldObj.rand.nextFloat() * PITCHES;
	}
}
