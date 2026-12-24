package com.urntt.versionextra.sound;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.entity.Entity;

/** The sound events of the mod's content, by the names the newer game gives them. Everyone on the server knows them. */
public final class ExtraSounds {
	public static final String ELYTRA_EQUIP = VersionExtraMod.MOD_ID + ":item.armor.equip_elytra";
	public static final String ELYTRA_FLYING = VersionExtraMod.MOD_ID + ":item.elytra.flying";
	public static final String SHIELD_BLOCK = VersionExtraMod.MOD_ID + ":item.shield.block";
	public static final String SHIELD_BREAK = VersionExtraMod.MOD_ID + ":item.shield.break";
	public static final String TOTEM_USE = VersionExtraMod.MOD_ID + ":item.totem.use";
	private static final float LOWEST_PITCH = 0.8F;
	private static final float PITCHES = 0.4F;

	private ExtraSounds() {
	}

	/** Plays the sound event {@code name} where {@code entity} is, for everyone near on a server. */
	public static void play(final Entity entity, final String name, final float volume, final float pitch) {
		entity.worldObj.playSoundEffect(entity.posX, entity.posY, entity.posZ, name, volume, pitch);
	}

	/** The pitch of blocked hits and broken shields, which is another one each time. */
	public static float anyPitch(final Entity entity) {
		return LOWEST_PITCH + entity.worldObj.rand.nextFloat() * PITCHES;
	}
}
