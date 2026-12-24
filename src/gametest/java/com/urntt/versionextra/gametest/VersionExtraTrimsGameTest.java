package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.VersionExtraShieldGameTest.craft;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.trim.WornTrims;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.trim.ArmorTrim;
import com.urntt.versionextra.trim.TrimMaterial;
import com.urntt.versionextra.trim.TrimPattern;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IPerspectiveAwareModel;

/** Checks the smithing templates, and how trims look on armor, on its icon, and in its tooltip. */
final class VersionExtraTrimsGameTest implements ClientGameTest {
	private static final int CHEST = 2;
	private static final int LEGS = 1;
	private static final int OPAQUE = 0xFF;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		checkTemplates(context);
		checkTooltip(context);
		checkIcons(context);
		checkWorn(context);
		context.leaveWorld();
	}

	private static ItemStack trimmed(final Item armor, final TrimMaterial material, final TrimPattern pattern) {
		ItemStack stack = new ItemStack(armor);
		new ArmorTrim(material, pattern).putOn(stack);
		return stack;
	}

	private static void checkTemplates(final ClientGameTestContext context) {
		String copied = context.computeOnServer(server -> Arrays.stream(TrimPattern.values()).filter(pattern -> {
			ItemStack diamond = new ItemStack(Items.diamond);
			ItemStack template = new ItemStack(ExtraItems.trimTemplate(pattern));
			for (Item block : new Item[] {Item.getItemFromBlock(Blocks.cobblestone), Item.getItemFromBlock(Blocks.sandstone),
					Item.getItemFromBlock(Blocks.end_stone), Item.getItemFromBlock(Blocks.hardened_clay), Item.getItemFromBlock(Blocks.netherrack),
					Item.getItemFromBlock(Blocks.prismarine), Item.getItemFromBlock(Blocks.mossy_cobblestone)}) {
				ItemStack made = craft(server, diamond, template, diamond, diamond, new ItemStack(block), diamond, diamond, diamond, diamond);
				if (made != null) {
					check(made.getItem() == template.getItem() && made.stackSize == 2, "a template should become two, not " + made);
					return true;
				}
			}
			return false;
		}).map(TrimPattern::id).collect(Collectors.joining(" ")));
		check(copied.equals("sentry vex wild coast dune wayfinder raiser shaper host tide rib eye"), "these templates can be copied: " + copied);
		context.runOnClient(client -> {
			ItemStack silence = new ItemStack(ExtraItems.trimTemplate(TrimPattern.SILENCE));
			List<String> lines = plain(silence.getTooltip(client.thePlayer, false));
			LOGGER.info("The tooltip of a template: {}", lines);
			check(lines.equals(Arrays.asList("Silence Armor Trim", "Smithing Template", "", "Applies to:", " Armor", "Ingredients:", " Ingots & Crystals"))
					&& silence.getRarity() == EnumRarity.EPIC, "the tooltip of a template should be the newer game's");
			lines = plain(new ItemStack(ExtraItems.NETHERITE_UPGRADE).getTooltip(client.thePlayer, false));
			check(lines.equals(Arrays.asList("Netherite Upgrade", "Smithing Template", "", "Applies to:", " Diamond Equipment", "Ingredients:",
					" Netherite Ingot")), "and that of the upgrade, not " + lines);
		});
	}

	private static List<String> plain(final List<String> lines) {
		return lines.stream().map(EnumChatFormatting::getTextWithoutFormattingCodes).collect(Collectors.toList());
	}

	/** A screen that shows the tooltip of an item. */
	private static final class TooltipScreen extends GuiScreen {
		private final ItemStack stack;

		private TooltipScreen(final ItemStack stack) {
			this.stack = stack;
		}

		@Override
		public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
			this.drawDefaultBackground();
			this.renderToolTip(this.stack, 100, 100);
		}
	}

	private static void checkTooltip(final ClientGameTestContext context) {
		ItemStack helmet = trimmed(Items.iron_helmet, TrimMaterial.AMETHYST, TrimPattern.COAST);
		helmet.addEnchantment(Enchantment.protection, 2);
		context.setScreen(() -> new TooltipScreen(helmet));
		context.waitForFrames(2);
		context.takeScreenshot("version-extra-trim-tooltip");
		context.runOnClient(client -> {
			List<DrawnTexts.DrawnText> lines = DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 0.0F));
			String texts = lines.stream().map(line -> String.format("%s %06x", line.text, line.color)).collect(Collectors.joining("; "));
			LOGGER.info("The tooltip of a trimmed helmet: {}", texts);
			check(texts.startsWith("Iron Helmet ffffff; Upgrade:  ffffff;  Coast Armor Trim 9a5cc6;  Amethyst Material 9a5cc6; Protection II ffffff"),
					"the trim should be below the name, in the color of its material, not " + texts);
			check(lines.stream().noneMatch(line -> line.formatted.contains("#")), "the mark of the color should not be drawn");
			// The game's own drawing leaves the marks out, too, and they take no room.
			String marked = helmet.getTooltip(client.thePlayer, false).get(2);
			check(client.fontRendererObj.getStringWidth(marked) == client.fontRendererObj.getStringWidth(" Coast Armor Trim"), "the mark should take no room");
			ItemStack hidden = helmet.copy();
			hidden.getTagCompound().setInteger("HideFlags", 128);
			check(!plain(hidden.getTooltip(client.thePlayer, false)).contains("Upgrade: "), "a hidden trim should not be listed");
			check(!plain(new ItemStack(Items.iron_helmet).getTooltip(client.thePlayer, false)).contains("Upgrade: "), "nor one that is not there");
		});
		context.setScreen(() -> null);
	}

	private static void checkIcons(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			check(sprite(client, new ItemStack(Items.iron_helmet)) == null, "armor without a trim should look as always");
			String[] expected = {"helmet_trim_quartz", "chestplate_trim_iron_darker", "leggings_trim_diamond_darker", "boots_trim_netherite_darker",
					"boots_trim_iron", "chestplate_trim_redstone"};
			ItemStack[] stacks = {trimmed(Items.chainmail_helmet, TrimMaterial.QUARTZ, TrimPattern.EYE),
				trimmed(Items.iron_chestplate, TrimMaterial.IRON, TrimPattern.EYE), trimmed(Items.diamond_leggings, TrimMaterial.DIAMOND, TrimPattern.RIB),
				trimmed(ExtraItems.NETHERITE_BOOTS, TrimMaterial.NETHERITE, TrimPattern.WARD), trimmed(Items.golden_boots, TrimMaterial.IRON, TrimPattern.FLOW),
				trimmed(Items.leather_chestplate, TrimMaterial.REDSTONE, TrimPattern.VEX)};
			for (int index = 0; index < stacks.length; index++) {
				String sprite = sprite(client, stacks[index]);
				check(("version-extra:trims/items/" + expected[index]).equals(sprite), "the icon should have the trim " + expected[index] + ", not " + sprite);
			}
			// Everything else about the model stays, such as how a hand holds it.
			IPerspectiveAwareModel plain = (IPerspectiveAwareModel) model(client, new ItemStack(Items.leather_chestplate));
			IPerspectiveAwareModel worn = (IPerspectiveAwareModel) model(client, stacks[5]);
			for (ItemCameraTransforms.TransformType place : ItemCameraTransforms.TransformType.values()) {
				check(String.valueOf(worn.handlePerspective(place).getRight()).equals(String.valueOf(plain.handlePerspective(place).getRight())),
						"the trim should not change how the item is held");
			}
			check(worn.getGeneralQuads().containsAll(plain.getGeneralQuads()), "nor what is below it");
			check(stacks[5].getItem().getColorFromItemStack(stacks[5], extra(client, stacks[5]).get(0).getTintIndex()) == 0xFFFFFF, "leather should not color it");
		});
		context.setScreen(() -> new IconScreen());
		context.waitForFrames(2);
		context.takeScreenshot("version-extra-trim-icons");
		context.setScreen(() -> null);
	}

	/** Shows armor with every material. */
	private static final class IconScreen extends GuiScreen {
		private static final int SIZE = 24;

		@Override
		public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
			this.drawDefaultBackground();
			Item[] armor = {Items.iron_helmet, Items.golden_chestplate, Items.diamond_leggings, ExtraItems.NETHERITE_BOOTS, Items.leather_chestplate};
			RenderHelper.enableGUIStandardItemLighting();
			for (TrimMaterial material : TrimMaterial.values()) {
				for (int row = 0; row < armor.length; row++) {
					this.itemRender.renderItemIntoGUI(trimmed(armor[row], material, TrimPattern.COAST), 40 + material.ordinal() * SIZE, 40 + row * SIZE);
				}
			}
		}
	}

	private static IBakedModel model(final Minecraft client, final ItemStack stack) {
		return client.getRenderItem().getItemModelMesher().getItemModel(stack);
	}

	/** What the model of {@code stack} has more than that of the same item without data. */
	private static List<BakedQuad> extra(final Minecraft client, final ItemStack stack) {
		List<BakedQuad> quads = new ArrayList<>(model(client, stack).getGeneralQuads());
		quads.removeAll(model(client, new ItemStack(stack.getItem())).getGeneralQuads());
		return quads;
	}

	/** The name of the sprite of the additional quads, or {@code null} without some. */
	private static String sprite(final Minecraft client, final ItemStack stack) {
		List<BakedQuad> extra = extra(client, stack);
		if (extra.isEmpty()) {
			return null;
		}
		// The first corner's place on the sheet of all sprites, as the game packs it into the vertex.
		float u = Float.intBitsToFloat(extra.get(0).getVertexData()[4]);
		float v = Float.intBitsToFloat(extra.get(0).getVertexData()[5]);
		@SuppressWarnings("unchecked")
		Map<String, TextureAtlasSprite> sprites = (Map<String, TextureAtlasSprite>)
				Internals.get(client.getTextureMapBlocks(), TextureMap.class, "mapUploadedSprites");
		return sprites.values().stream().filter(sprite -> u >= sprite.getMinU() && u <= sprite.getMaxU() && v >= sprite.getMinV() && v <= sprite.getMaxV()
				&& sprite.getIconName().contains("trims/items")).map(TextureAtlasSprite::getIconName)
				.findFirst().orElse("another one");
	}

	private static void checkWorn(final ClientGameTestContext context) {
		ItemStack chestplate = trimmed(Items.iron_chestplate, TrimMaterial.LAPIS, TrimPattern.SENTRY);
		chestplate.addEnchantment(Enchantment.protection, 1);
		ItemStack leggings = trimmed(Items.golden_leggings, TrimMaterial.GOLD, TrimPattern.WILD);
		context.runOnServer(server -> {
			player(server).inventory.armorInventory[CHEST] = chestplate.copy();
			player(server).inventory.armorInventory[LEGS] = leggings.copy();
		});
		context.waitFor("the armor", client -> ItemStack.areItemStacksEqual(client.thePlayer.getCurrentArmor(CHEST), chestplate)
				&& ItemStack.areItemStacksEqual(client.thePlayer.getCurrentArmor(LEGS), leggings));
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 2);
		context.waitForFrames(3);
		context.takeScreenshot("version-extra-trims-worn");
		context.runOnClient(client -> {
			client.gameSettings.thirdPersonView = 0;
			List<String> textures = armorTextures(client);
			LOGGER.info("A player in trimmed armor is drawn with {}", textures);
			check(textures.equals(Arrays.asList("textures/models/armor/iron_layer_1.png", "trims/entity/humanoid/sentry_lapis",
					"textures/misc/enchanted_item_glint.png", "textures/models/armor/gold_layer_2.png", "trims/entity/humanoid_leggings/wild_gold_darker")),
					"each trim should be drawn over its armor and below the glint");
			checkColors(client, chestplate, "lapis");
			checkColors(client, leggings, "gold_darker");
			ItemStack netherite = trimmed(ExtraItems.NETHERITE_CHESTPLATE, TrimMaterial.QUARTZ, TrimPattern.SENTRY);
			check(WornTrims.get().texture(netherite) != null && WornTrims.get().texture(new ItemStack(Items.iron_chestplate)) == null,
					"netherite should have trims, too, and other armor only what it was given");
			client.refreshResources();
			check(((Map<?, ?>) Internals.get(WornTrims.get(), WornTrims.class, "textures")).isEmpty(), "other resource packs should give other textures");
			check(armorTextures(client).equals(textures), "and the armor should look the same after that");
			check(sprite(client, trimmed(Items.chainmail_helmet, TrimMaterial.QUARTZ, TrimPattern.EYE)).endsWith("helmet_trim_quartz"), "and the icons");
		});
		context.runOnServer(server -> player(server).inventory.clear());
		check(context.computeOnServer(server -> ArmorTrim.of(new ItemStack(ExtraBlocks.GRINDSTONE)) == null), "a block has no trim");
	}

	private static List<String> armorTextures(final Minecraft client) {
		// Vanilla takes the texture of the glint once, and draws with it twice.
		return DrawnTextures.of(() -> client.getRenderManager().renderEntityWithPosYaw(client.thePlayer, 0.0, 0.0, 0.0, 0.0F, 1.0F)).stream()
				.filter(name -> name.contains("armor") || name.contains("trims") || name.contains("glint")).distinct().collect(Collectors.toList());
	}

	/** The trim should consist of its material's colors only, and have some. */
	private static void checkColors(final Minecraft client, final ItemStack stack, final String palette) {
		try {
			BufferedImage colors = TextureUtil.readBufferedImage(client.getResourceManager()
					.getResource(new ResourceLocation("version-extra", "textures/palettes/trim/" + palette + ".png")).getInputStream());
			Set<Integer> allowed = new HashSet<>();
			for (int x = 0; x < colors.getWidth(); x++) {
				allowed.add(colors.getRGB(x, 0));
			}
			Set<Integer> used = new HashSet<>();
			for (int color : ((DynamicTexture) client.getTextureManager().getTexture(WornTrims.get().texture(stack))).getTextureData()) {
				if (color >>> 24 == OPAQUE) {
					used.add(color);
				}
			}
			LOGGER.info("The trim {} has {} colors", palette, used.size());
			check(used.size() > 1 && allowed.containsAll(used), "the trim should have the colors " + palette + ", not " + used);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}
}
