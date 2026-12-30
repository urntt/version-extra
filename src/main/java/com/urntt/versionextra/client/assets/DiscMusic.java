package com.urntt.versionextra.client.assets;

import com.urntt.versionextra.record.ItemMusicDisc;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemRecord;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/**
 * The music of the newer discs. Each piece has up to three megabytes, so the mod only gets it when a jukebox is about to
 * play it for the first time: from the player's own copy of the newer release or, unless the player declined downloads,
 * from Mojang's servers. Only used on the client's thread.
 */
public final class DiscMusic {
	/** What a jukebox plays once its music is there. */
	private static final class Jukebox {
		private final World world;
		private final String record;

		private Jukebox(final World world, final String record) {
			this.world = world;
			this.record = record;
		}
	}

	private final Minecraft client;
	private final NewerAssets assets;
	private final Map<BlockPos, Jukebox> waiting = new HashMap<>();
	private final Set<NewerFile> searching = new HashSet<>();

	DiscMusic(final Minecraft client, final NewerAssets assets) {
		this.client = client;
		this.assets = assets;
	}

	/**
	 * Called when the jukebox at {@code pos} is about to play {@code record}, or to stop if that is {@code null}. Returns
	 * whether the music is not there yet. Then the jukebox plays it as soon as it is, unless someone takes the disc out.
	 */
	public boolean playsLater(final String record, final BlockPos pos) {
		this.waiting.remove(pos);
		NewerFile music = this.musicOf(record);
		if (music == null || this.assets.has(music)) {
			return false;
		}
		// Ends what it still plays.
		this.client.renderGlobal.playRecord(null, pos);
		this.waiting.put(pos, new Jukebox(this.client.theWorld, record));
		this.show("record.version-extra.search", record);
		if (this.searching.add(music)) {
			Thread thread = new Thread(() -> {
				NewerAssets.Search result = this.assets.search(music);
				this.client.addScheduledTask(() -> this.finish(music, result));
			}, "Music of " + music);
			thread.setDaemon(true);
			thread.start();
		}
		return true;
	}

	/** The sound of the disc that 1.8.9 knows by the name {@code sound}, or {@code sound} if that is none of the mod's. */
	public static ResourceLocation soundOf(final ResourceLocation sound) {
		ItemRecord disc = ItemRecord.getRecord(sound.getResourcePath());
		return disc instanceof ItemMusicDisc ? disc.getRecordResource(sound.getResourcePath()) : sound;
	}

	/** The file that {@code record} plays, or {@code null} if it is none of the mod's. */
	private NewerFile musicOf(final String record) {
		ItemRecord item = record == null ? null : ItemRecord.getRecord(record);
		return item instanceof ItemMusicDisc ? this.assets.files().music(((ItemMusicDisc) item).disc().song()) : null;
	}

	private void finish(final NewerFile music, final NewerAssets.Search result) {
		this.searching.remove(music);
		this.waiting.values().removeIf(jukebox -> jukebox.world != this.client.theWorld);
		List<BlockPos> places = new ArrayList<>();
		this.waiting.forEach((pos, jukebox) -> {
			if (this.musicOf(jukebox.record) == music) {
				places.add(pos);
			}
		});
		for (BlockPos pos : places) {
			String record = this.waiting.remove(pos).record;
			if (result == NewerAssets.Search.FOUND) {
				this.client.renderGlobal.playRecord(record, pos);
			} else {
				this.show(result == NewerAssets.Search.DECLINED ? "record.version-extra.declined" : "record.version-extra.failed", record);
			}
		}
	}

	/** Writes above the hotbar, where the game shows the name of a disc. */
	private void show(final String key, final String record) {
		this.client.ingameGUI.setRecordPlaying(I18n.format(key, ItemRecord.getRecord(record).getRecordNameLocal()), false);
	}
}
