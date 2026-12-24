package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;

import com.urntt.versionextra.client.assets.NewerAssetsAccess;
import com.urntt.versionextra.client.assets.NewerAssetsScreen;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiMainMenu;

/**
 * Checks that a player who lacks the newer release's files is asked about them as the game starts, and sees the question. No
 * later test can check that: Forge's loading screen changes OpenGL's state just as the title screen opens.
 */
final class StartQuestion {
	/** The question has 62 colors; without textures, only 7 of its shapes' and texts' own colors are left. */
	private static final int MIN_COLORS = 30;

	private StartQuestion() {
	}

	/** Runs before every other test, and answers the question with "no" for them. */
	static void check(final ClientGameTestContext context) {
		if (context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty()) {
			LOGGER.info("A launcher on this computer has the newer release's files, so nothing asks about them");
		} else {
			context.waitFor("the question at the start of the game", client -> client.currentScreen instanceof NewerAssetsScreen);
			int colors = colorsIn(context.takeScreenshot("version-extra-newer-assets-start"));
			LOGGER.info("The question at the start of the game has {} colors", colors);
			ClientGameTestContext.check(colors > MIN_COLORS, "the question at the start of the game should be visible, but it has "
					+ colors + " colors");
		}
		context.runOnClient(client -> NewerAssetsAccess.allowDownloads(false));
		context.setScreen(GuiMainMenu::new);
	}

	private static int colorsIn(final File screenshot) {
		BufferedImage image;
		try {
			image = ImageIO.read(screenshot);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Set<Integer> colors = new HashSet<>();
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				colors.add(image.getRGB(x, y));
			}
		}
		return colors.size();
	}
}
