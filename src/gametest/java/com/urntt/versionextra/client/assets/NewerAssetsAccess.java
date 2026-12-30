package com.urntt.versionextra.client.assets;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.client.ClientProxy;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.lwjgl.input.Keyboard;

/**
 * Lets the client game tests, which live in another package, see which of the newer release's files are there, and use
 * the screen about them. Call it on the client thread.
 */
public final class NewerAssetsAccess {
	private static final Map<String, NewerFile> REPLACED = new HashMap<>();

	private NewerAssetsAccess() {
	}

	private static NewerAssets assets() {
		return ClientProxy.newerAssets().assets();
	}

	/** Answers for the player, so that nothing asks during the other tests. */
	public static void allowDownloads(final boolean allowed) {
		assets().allow(allowed);
	}

	public static boolean areDownloadsAllowed() {
		return assets().isAllowed();
	}

	/** Makes it as if the player had never answered, in this session and before. */
	public static void forgetAnswer() {
		try {
			Files.deleteIfExists(Minecraft.getMinecraft().mcDataDir.toPath().resolve(NewerFileStore.FOLDER).resolve("download.json"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Makes it as if the game had just started: the player may be asked again unless they have answered. */
	public static void askAgain() {
		assets().setAsked(false);
	}

	/** The paths of the files that are missing. */
	public static List<String> missing() {
		List<String> paths = new ArrayList<>();
		for (NewerFile file : assets().missing()) {
			paths.add(file.path());
		}
		return paths;
	}

	/** Starts to download what is missing, without asking. */
	public static void startDownload() {
		assets().startDownload();
	}

	public static boolean isDownloadOver() {
		return assets().startDownload().isOver();
	}

	/** The mod's sound events with the files of the newer release that each chooses from. */
	public static Map<String, List<String>> soundEvents() {
		Map<String, List<String>> events = new TreeMap<>();
		for (String event : assets().files().soundEvents().keySet()) {
			events.put(event, filesOf(event));
		}
		return events;
	}

	/** The files each event of the newer release's sounds chooses from. */
	public static List<String> filesOf(final String event) {
		List<String> paths = new ArrayList<>();
		for (NewerFile file : assets().files().filesOf(event)) {
			paths.add(file.path());
		}
		return paths;
	}

	/** Lets a disc have the music that has {@code sha1}, wherever that is, until {@link #restoreMusic}. */
	public static void replaceMusic(final String song, final String sha1, final int size) {
		NewerFile replaced = music().put(song, new NewerFile("sounds/records/" + song + ".ogg", sha1, size, 0, 0));
		REPLACED.putIfAbsent(song, replaced);
	}

	/** Undoes {@link #replaceMusic}, with the files that the mod saved. */
	public static void restoreMusic() {
		REPLACED.forEach((song, music) -> {
			try {
				Files.deleteIfExists(assets().pathOf(music));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			music().put(song, music);
		});
		REPLACED.clear();
	}

	public static boolean hasMusic(final String song) {
		return assets().has(assets().files().music(song));
	}

	/** How many bytes the game reads to play {@code song}. */
	public static int sizeOfMusic(final String song) {
		try (InputStream stream = Minecraft.getMinecraft().getResourceManager()
				.getResource(new ResourceLocation(VersionExtraMod.MOD_ID, "sounds/records/" + song + ".ogg")).getInputStream()) {
			return IOUtils.toByteArray(stream).length;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@SuppressWarnings("unchecked")
	private static Map<String, NewerFile> music() {
		try {
			Field field = NewerFiles.class.getDeclaredField("music");
			field.setAccessible(true);
			return (Map<String, NewerFile>) field.get(assets().files());
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Presses the button with {@code caption}. */
	public static void press(final NewerAssetsScreen screen, final String caption) {
		for (GuiButton button : buttons(screen)) {
			if (button.displayString.equals(caption)) {
				screen.actionPerformed(button);
				return;
			}
		}
		throw new AssertionError("there is no button " + caption + " among " + captions(screen));
	}

	public static List<String> captions(final NewerAssetsScreen screen) {
		List<String> captions = new ArrayList<>();
		for (GuiButton button : buttons(screen)) {
			captions.add(button.displayString);
		}
		return captions;
	}

	private static List<GuiButton> buttons(final NewerAssetsScreen screen) {
		return screen.buttons();
	}

	public static void escape(final NewerAssetsScreen screen) throws IOException {
		screen.keyTyped('\0', Keyboard.KEY_ESCAPE);
	}

	/** How many pixels lie between the end of the text and the buttons; negative if they overlap. */
	public static int roomBelowText(final NewerAssetsScreen screen, final FontRenderer font) {
		return screen.buttons().get(0).yPosition - screen.textTop() - screen.lines().size() * font.FONT_HEIGHT;
	}
}
