package com.urntt.versionextra.record;

import com.urntt.versionextra.VersionExtraMod;
import java.util.Locale;
import net.minecraft.item.EnumRarity;

/** The music discs that 1.8.9 lacks ({@code JukeboxSongs}), with the signal that a comparator gives beside a jukebox. */
public enum MusicDisc {
	PIGSTEP(13, EnumRarity.RARE),
	OTHERSIDE(14, EnumRarity.RARE),
	FIVE("5", 15, EnumRarity.UNCOMMON),
	RELIC(14, EnumRarity.UNCOMMON),
	CREATOR(12, EnumRarity.RARE),
	CREATOR_MUSIC_BOX(11, EnumRarity.UNCOMMON),
	PRECIPICE(13, EnumRarity.UNCOMMON),
	TEARS(10, EnumRarity.UNCOMMON),
	LAVA_CHICKEN(9, EnumRarity.RARE),
	BOUNCE(8, EnumRarity.UNCOMMON),
	FLURRY(7, EnumRarity.UNCOMMON);

	private final String song;
	private final int signal;
	private final EnumRarity rarity;

	MusicDisc(final int signal, final EnumRarity rarity) {
		this.song = this.name().toLowerCase(Locale.ROOT);
		this.signal = signal;
		this.rarity = rarity;
	}

	MusicDisc(final String song, final int signal, final EnumRarity rarity) {
		this.song = song;
		this.signal = signal;
		this.rarity = rarity;
	}

	/** What the newer game calls the song in its files. */
	public String song() {
		return this.song;
	}

	/** The name of the item, without the mod's id. */
	public String item() {
		return "music_disc_" + this.song;
	}

	/** Under which key the names of the musician and the song are. */
	public String titleKey() {
		return "jukebox_song." + VersionExtraMod.MOD_ID + "." + this.song;
	}

	/** The sound event, without the mod's id. */
	public String sound() {
		return "music_disc." + this.song;
	}

	int signal() {
		return this.signal;
	}

	EnumRarity rarity() {
		return this.rarity;
	}
}
