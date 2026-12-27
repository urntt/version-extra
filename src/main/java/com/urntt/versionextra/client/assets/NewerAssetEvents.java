package com.urntt.versionextra.client.assets;

import com.urntt.versionextra.mixin.client.assets.MinecraftAccessor;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Connects {@link NewerAssets} to the game: its resource packs, its folders, and when the player is asked. */
public final class NewerAssetEvents {
	private final Minecraft minecraft;
	private final NewerAssets assets;
	private final DiscMusic music;
	/** Whether the title screen has been drawn since the game started. */
	private boolean titleDrawn;

	private NewerAssetEvents(final Minecraft minecraft, final NewerAssets assets) {
		this.minecraft = minecraft;
		this.assets = assets;
		this.music = new DiscMusic(minecraft, assets);
	}

	/** Looks for the files and adds them to the game's resources, before it loads them for the first time. */
	public static NewerAssetEvents create(final Minecraft minecraft) {
		NewerFiles files = NewerFiles.load();
		Path game = minecraft.mcDataDir.toPath();
		Path launcherAssets = ((MinecraftAccessor) minecraft).versionextra$launcherAssets().toPath();
		LocalMinecraft local = new LocalMinecraft(files.minecraftVersion(), launcherAssets, LocalMinecraft.folders(game,
				launcherAssets, Paths.get(System.getProperty("user.home")), System.getProperty("os.name"), System.getenv("APPDATA")));
		NewerAssets assets = new NewerAssets(files, new NewerFileStore(game, files.minecraftVersion()), local,
				new MojangServer(files.clientUrl(), files.objectsUrl(), minecraft.getProxy()));
		assets.findLocally();
		// After the mods' own packs, which it goes over, and before those the player chooses.
		((MinecraftAccessor) minecraft).versionextra$defaultResourcePacks().add(new NewerAssetPack(assets));
		return new NewerAssetEvents(minecraft, assets);
	}

	/** The screen to show when the title screen opens: first the question, if there is one. */
	private GuiScreen before(final GuiScreen next) {
		return this.assets.shouldAsk() ? new NewerAssetsScreen(next, this.assets).startIfAllowed() : next;
	}

	/** The screen about the files, which the button in Forge's list of mods opens. */
	public GuiScreen screen(final GuiScreen next) {
		return new NewerAssetsScreen(next, this.assets);
	}

	/** What gets the music of discs. */
	public DiscMusic music() {
		return this.music;
	}

	/** The files themselves, for the game test. */
	NewerAssets assets() {
		return this.assets;
	}

	@SubscribeEvent
	public void onScreenOpened(final GuiOpenEvent event) {
		if (this.titleDrawn && event.gui instanceof GuiMainMenu) {
			event.gui = this.before(event.gui);
		}
	}

	/**
	 * Asks at the start of the game, once the title screen has been drawn. Forge's loading screen ends right after the
	 * title screen opens and leaves the game with a different OpenGL context, in which textures are off although the game
	 * believes that they are on. Drawing the title screen happens to repair that; any other screen would stay white.
	 */
	@SubscribeEvent
	public void onFrameDrawn(final TickEvent.RenderTickEvent event) {
		GuiScreen title = this.minecraft.currentScreen;
		if (!this.titleDrawn && event.phase == TickEvent.Phase.END && title instanceof GuiMainMenu) {
			this.titleDrawn = true;
			GuiScreen first = this.before(title);
			if (first != title) {
				this.minecraft.displayGuiScreen(first);
			}
		}
	}
}
