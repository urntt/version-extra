package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.ItemModelMesher;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

/** Checks that Forge loads the mod with its metadata, and that the tests can measure the game exactly. */
final class VersionExtraClientGameTest implements ClientGameTest {
	/** The highest a player jumps in vanilla 1.8.9, where the vertical speed becomes 0 below 0.005 blocks per tick. */
	private static final double JUMP_HEIGHT_1_8_9 = 1.24919;
	private static final double PRECISION = 1.0E-5;
	/** Longer than a jump, which takes 12 ticks. */
	private static final int JUMP_TICKS = 20;

	@Override
	public void run(final ClientGameTestContext context) {
		checkMetadata();
		context.runOnClient(VersionExtraClientGameTest::checkNamesAndModels);
		context.createWorld();
		checkJumpHeight(context);
		context.takeScreenshot("version-extra-world");
		context.leaveWorld();
	}

	private static void checkMetadata() {
		ModContainer mod = Loader.instance().getIndexedModList().get(VersionExtraMod.MOD_ID);
		check(mod != null, "Forge should have loaded the mod");
		LOGGER.info("Loaded {} {}: {}", mod.getName(), mod.getVersion(), mod.getMetadata().description);
		check(mod.getVersion().endsWith("+" + Loader.MC_VERSION), "the mod's version should name the Minecraft version, but is "
				+ mod.getVersion());
		check(mod.getVersion().equals(mod.getMetadata().version), "mcmod.info and version.properties should name the same version");
	}

	/** Everything needs a name, a model, and textures. */
	private static void checkNamesAndModels(final Minecraft client) {
		ItemModelMesher models = client.getRenderItem().getItemModelMesher();
		String missingTexture = client.getTextureMapBlocks().getMissingSprite().getIconName();
		int count = 0;
		for (Item item : Item.itemRegistry) {
			if (!VersionExtraMod.MOD_ID.equals(Item.itemRegistry.getNameForObject(item).getResourceDomain())) {
				continue;
			}
			List<ItemStack> stacks = new ArrayList<>();
			item.getSubItems(item, null, stacks);
			for (ItemStack stack : stacks) {
				count++;
				check(StatCollector.canTranslate(stack.getUnlocalizedName() + ".name"), stack + " should have a name");
				IBakedModel model = models.getItemModel(stack);
				check(model != models.getModelManager().getMissingModel(), stack + " should have a model");
				check(!model.getParticleTexture().getIconName().equals(missingTexture), stack + " should have a texture");
			}
		}
		LOGGER.info("{} items have names, models, and textures", count);
		check(count > 0, "there should be items");
		BlockModelShapes shapes = client.getBlockRendererDispatcher().getBlockModelShapes();
		int states = 0;
		for (Block block : ExtraBlocks.all().values()) {
			for (IBlockState state : block.getBlockState().getValidStates()) {
				states++;
				IBakedModel model = shapes.getModelForState(state);
				check(model != models.getModelManager().getMissingModel(), state + " should have a model");
				check(!model.getParticleTexture().getIconName().equals(missingTexture), state + " should have a texture");
			}
		}
		LOGGER.info("{} states of blocks have models and textures", states);
	}

	private static void checkJumpHeight(final ClientGameTestContext context) {
		double ground = context.computeOnClient(client -> client.thePlayer.posY);
		double highest = ground;
		context.holdKey(settings -> settings.keyBindJump);
		for (int tick = 0; tick < JUMP_TICKS; tick++) {
			context.waitTick();
			context.releaseKey(settings -> settings.keyBindJump);
			highest = Math.max(highest, context.computeOnClient(client -> client.thePlayer.posY));
		}
		LOGGER.info("Highest jump: {} blocks", highest - ground);
		check(Math.abs(highest - ground - JUMP_HEIGHT_1_8_9) < PRECISION, "the highest jump should be " + JUMP_HEIGHT_1_8_9
				+ " blocks, but was " + (highest - ground));
	}
}
