package com.urntt.versionextra.record;

import com.urntt.versionextra.VersionExtraMod;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

/** A music disc that jukeboxes play like 1.8.9's own. */
public final class ItemMusicDisc extends ItemRecord {
	/** 1.8.9 knows a disc by the name {@code records.} and this. */
	private static final String PREFIX = VersionExtraMod.MOD_ID + ".";

	private final MusicDisc disc;

	public ItemMusicDisc(final MusicDisc disc) {
		super(PREFIX + disc.song());
		this.disc = disc;
	}

	public MusicDisc disc() {
		return this.disc;
	}

	/** What a comparator beside a jukebox with {@code stack} gives, or {@code vanilla} for 1.8.9's own discs. */
	public static int signalOf(final ItemStack stack, final int vanilla) {
		return stack != null && stack.getItem() instanceof ItemMusicDisc ? ((ItemMusicDisc) stack.getItem()).disc.signal() : vanilla;
	}

	@Override
	public String getRecordNameLocal() {
		return StatCollector.translateToLocal(this.disc.titleKey());
	}

	@Override
	public ResourceLocation getRecordResource(final String name) {
		return new ResourceLocation(VersionExtraMod.MOD_ID, this.disc.sound());
	}

	@Override
	public EnumRarity getRarity(final ItemStack stack) {
		return this.disc.rarity();
	}
}
