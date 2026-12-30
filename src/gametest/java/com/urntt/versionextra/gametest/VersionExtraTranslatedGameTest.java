package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.arrow.EntitySpectralArrow;
import com.urntt.versionextra.block.Dyes;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.translated.OriginalItems;
import com.urntt.versionextra.crossbow.CrossbowLoad;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.shield.ShieldDecoration;
import com.urntt.versionextra.trident.EntityTrident;
import com.urntt.versionextra.trim.ArmorTrim;
import com.urntt.versionextra.wind.EntityWindCharge;
import io.netty.buffer.Unpooled;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fml.common.Loader;

/**
 * On a newer server that is joined with ViaForge, the player sees the items that ViaBackwards and ViaRewind have turned into
 * others as what they are, and wind charges and thrown tridents too.
 */
final class VersionExtraTranslatedGameTest implements ClientGameTest {
	private static final String VIAFORGE = "viaforge";
	private static final String SERVER_PROPERTY = "version-extra.gametest.newerServer";
	private static final String JAVA_PROPERTY = "version-extra.gametest.newerJava";
	private static final String SERVER_VERSION = "1.21.11";
	private static final String OWN_VERSION = "1.8.x";
	/** What came after the server's version. */
	private static final List<String> NEWER = Arrays.asList("music_disc_bounce", "music_disc_flurry");
	private static final int SETTLE_TICKS = 10;
	/** Within these, bullets and skulls get faster than the slowest wind charges. */
	private static final int FASTER_TICKS = 25;
	/** A block that tells whether the client is up to date. */
	private static final BlockPos MARK = new BlockPos(-8, -50, 8);
	private static final int FIRST_SLOT = 9;
	private static final int SLOTS = 27;
	/** The slots of the inventory behind those of the hotbar. */
	private static final List<Integer> SLOT_NUMBERS = IntStream.range(FIRST_SLOT, FIRST_SLOT + SLOTS).boxed().collect(Collectors.toList());
	private static final String GROUND = "-60";

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded(VIAFORGE)) {
			return;
		}
		File directory = context.computeOnClient(client -> client.mcDataDir);
		context.runOnClient(client -> ViaForgeConnections.chooseVersion(SERVER_VERSION));
		try (DedicatedServer server = DedicatedServer.start(directory, "server-translated", new File(System.getProperty(SERVER_PROPERTY)),
				new File(System.getProperty(JAVA_PROPERTY)))) {
			context.joinServer(server.address());
			String player = context.computeOnClient(client -> client.thePlayer.getName());
			server.run("gamemode creative " + player, "game mode");
			server.run("tp " + player + " 0.5 " + GROUND + " 0.5 0 0", "Teleported " + player);
			checkAllItems(context, server, player);
			checkDetails(context, server, player);
			checkOwnLooks(context, server, player);
			checkOthers(context, server);
			checkEntities(context, server);
			context.leaveServer();
			server.checkNoErrors();
		}
		context.runOnClient(client -> ViaForgeConnections.chooseVersion(OWN_VERSION));
	}

	/** The names that the newer game has for all that the mod adds. */
	private static List<String> names() {
		List<String> names = new ArrayList<>(ExtraItems.all().keySet());
		ExtraBlocks.all().forEach((name, block) -> {
			if (Item.getItemFromBlock(block) == null) {
				return;
			}
			if (ExtraBlocks.isColored(block)) {
				Arrays.stream(EnumDyeColor.values()).forEach(color -> names.add(Dyes.newerName(color) + "_" + name));
			} else {
				names.add(name);
			}
		});
		names.removeAll(NEWER);
		return names.stream().distinct().collect(Collectors.toList());
	}

	private static void checkAllItems(final ClientGameTestContext context, final DedicatedServer server, final String player) {
		List<String> names = names();
		List<String> wrong = new ArrayList<>();
		for (int from = 0; from < names.size(); from += SLOTS) {
			List<String> some = names.subList(from, Math.min(from + SLOTS, names.size()));
			server.run("clear " + player, player);
			context.waitFor("empty slots", client -> SLOT_NUMBERS.stream().allMatch(slot -> client.thePlayer.inventory.getStackInSlot(slot) == null));
			for (int slot = 0; slot < some.size(); slot++) {
				server.run("item replace entity " + player + " inventory." + slot + " with minecraft:" + some.get(slot), "Replaced a slot on " + player);
			}
			context.waitFor("the items", client -> SLOT_NUMBERS.stream().limit(some.size())
					.allMatch(slot -> client.thePlayer.inventory.getStackInSlot(slot) != null));
			context.runOnClient(client -> {
				for (int slot = 0; slot < some.size(); slot++) {
					ItemStack stack = client.thePlayer.inventory.getStackInSlot(FIRST_SLOT + slot);
					String seen = stack == null ? "nothing" : name(OriginalItems.shown(stack));
					String text = stack == null ? "" : stack.getDisplayName();
					if (!seen.equals(some.get(slot)) || stack.hasDisplayName() || !text.equals(OriginalItems.shown(stack).getItem()
							.getItemStackDisplayName(OriginalItems.shown(stack))) || stack.getItem() == OriginalItems.shown(stack).getItem()) {
						wrong.add(some.get(slot) + " is " + seen + " called " + text + ", sent as " + stack);
					}
				}
			});
		}
		LOGGER.info("Of {} items of the newer server, these are not shown as what they are: {}", names.size(), wrong);
		check(names.size() > 150 && wrong.isEmpty(), "all " + names.size() + " items should be shown as what they are, except " + wrong);
	}

	private static String name(final ItemStack stack) {
		String name = Item.itemRegistry.getNameForObject(stack.getItem()).toString();
		String prefix = VersionExtraMod.MOD_ID + ":";
		if (!name.startsWith(prefix)) {
			return name;
		}
		name = name.substring(prefix.length());
		return ExtraBlocks.isColored(ExtraBlocks.all().get(name)) ? Dyes.newerName(EnumDyeColor.byMetadata(stack.getMetadata())) + "_" + name : name;
	}

	/** Gives the player one item and returns what they see of it. */
	private static ItemStack give(final ClientGameTestContext context, final DedicatedServer server, final String player, final String item) {
		server.run("clear " + player, player);
		context.waitFor("empty hands", client -> client.thePlayer.inventory.getStackInSlot(0) == null);
		server.run("item replace entity " + player + " hotbar.0 with minecraft:" + item, "Replaced a slot on " + player);
		context.waitFor("the item", client -> client.thePlayer.inventory.getStackInSlot(0) != null);
		return context.computeOnClient(client -> OriginalItems.shown(client.thePlayer.inventory.getStackInSlot(0)));
	}

	private static String text(final ClientGameTestContext context, final ItemStack stack) {
		return context.computeOnClient(client -> EnumChatFormatting.getTextWithoutFormattingCodes(String.join(" | ", stack.getTooltip(client.thePlayer, false))));
	}

	/** The wear, the enchantments, the player's own name, and what is in or on the item. */
	private static void checkDetails(final ClientGameTestContext context, final DedicatedServer server, final String player) {
		ItemStack trident = give(context, server, player,
				"trident[damage=100,enchantments={loyalty:3,unbreaking:2,channeling:1},lore=[\"mine\"]]");
		String seen = text(context, trident);
		LOGGER.info("The trident: {}, {}", trident, seen);
		check(name(trident).equals("trident") && trident.getItemDamage() == 100, "the trident should be worn by 100, not " + trident);
		check(ExtraEnchantment.LOYALTY.level(trident) == 3 && ExtraEnchantment.CHANNELING.level(trident) == 1
				&& EnchantmentHelper.getEnchantments(trident).size() == 3 && seen.contains("mine") && seen.indexOf("Loyalty") == seen.lastIndexOf("Loyalty"),
				"the trident should have its three enchantments, each once, and its lore, not " + seen);

		ItemStack mace = give(context, server, player, "mace[custom_name=\"My Mace\",enchantments={density:5}]");
		seen = text(context, mace);
		LOGGER.info("The mace: {}", seen);
		check(name(mace).equals("mace") && mace.getDisplayName().equals("My Mace") && ExtraEnchantment.DENSITY.level(mace) == 5
				&& EnchantmentHelper.getEnchantments(mace).size() == 1, "the mace should have its own name and only Density V, not " + seen);

		ItemStack elytra = give(context, server, player, "elytra[damage=431]");
		check(name(elytra).equals("elytra") && elytra.getItemDamage() == 431, "the elytra should be broken, not " + elytra);

		ItemStack shield = give(context, server, player,
				"shield[damage=50,base_color=\"red\",banner_patterns=[{pattern:\"creeper\",color:\"white\"}]]");
		LOGGER.info("The shield: {} {}", shield, shield.getTagCompound());
		check(shield.getItemDamage() == 50 && ShieldDecoration.color(shield) == EnumDyeColor.RED && ShieldDecoration.patterns(shield).tagCount() == 1,
				"the shield should be worn by 50, and red with a pattern, not " + shield + shield.getTagCompound());

		ItemStack crossbow = give(context, server, player, "crossbow[charged_projectiles=[{id:\"minecraft:arrow\"}]]");
		check(name(crossbow).equals("crossbow") && CrossbowLoad.isLoaded(crossbow), "the crossbow should be loaded, not " + crossbow.getTagCompound());

		// ViaBackwards keeps the pattern of 1.19.4 where it is, and puts aside that of 1.20.
		for (String pattern : Arrays.asList("coast", "host")) {
			ItemStack helmet = give(context, server, player, "netherite_helmet[trim={material:\"minecraft:gold\",pattern:\"minecraft:" + pattern + "\"}]");
			check(name(helmet).equals("netherite_helmet") && ArmorTrim.of(helmet) != null,
					"the helmet should have the trim " + pattern + ", not " + helmet.getTagCompound());
		}

		ItemStack bundle = give(context, server, player,
				"bundle[bundle_contents=[{id:\"minecraft:trident\"},{id:\"minecraft:red_wool\",count:3},{id:\"minecraft:blue_concrete\",count:2}]]");
		seen = com.urntt.versionextra.bundle.BundleContents.of(bundle).stacks().stream().map(VersionExtraTranslatedGameTest::describe)
				.collect(Collectors.joining(", "));
		LOGGER.info("In the bundle: {}", seen);
		check(seen.equals("1 trident, 3 minecraft:wool:14, 2 blue_concrete"), "a trident, 3 red wool, and 2 blue concrete should be in the bundle, not " + seen);

		ItemStack potion = give(context, server, player, "splash_potion[potion_contents={potion:\"minecraft:long_turtle_master\"}]");
		List<PotionEffect> effects = net.minecraft.init.Items.potionitem.getEffects(potion);
		seen = potion.getDisplayName() + " " + effects;
		LOGGER.info("The potion: {}", seen);
		check(potion.getItem() == net.minecraft.init.Items.potionitem && effects != null && effects.size() == 2
				&& net.minecraft.item.ItemPotion.isSplash(potion.getMetadata()), "the splash potion should have its two effects, not " + seen);

		ItemStack book = give(context, server, player, "enchanted_book[stored_enchantments={riptide:3,sharpness:2}]");
		seen = text(context, book);
		LOGGER.info("The book: {}", seen);
		check(EnchantmentHelper.getEnchantments(book).size() == 2 && seen.contains("Riptide III") && seen.contains("Sharpness II"),
				"the book should have two enchantments, not " + seen);

		ItemStack sword = give(context, server, player, "diamond_sword");
		seen = text(context, sword);
		LOGGER.info("The sword: {} {}", sword.getTagCompound(), seen);
		ItemStack held = context.computeOnClient(client -> client.thePlayer.inventory.getStackInSlot(0));
		check(sword == held && sword.getItem() == net.minecraft.init.Items.diamond_sword, "a sword of both games should stay itself, not " + sword);
	}

	private static String describe(final ItemStack stack) {
		String name = name(stack);
		return stack.stackSize + " " + name + (name.startsWith(VersionExtraMod.MOD_ID) || !name.contains(":") ? "" : ":" + stack.getMetadata());
	}

	/** What the player holds and wears themselves, for which the server's item stays in the inventory. */
	private static void checkOwnLooks(final ClientGameTestContext context, final DedicatedServer server, final String player) {
		give(context, server, player, "trident");
		server.run("item replace entity " + player + " armor.chest with minecraft:elytra", "Replaced a slot on " + player);
		server.run("item replace entity " + player + " armor.head with minecraft:turtle_helmet", "Replaced a slot on " + player);
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		context.waitFor("the armor", client -> client.thePlayer.inventory.armorItemInSlot(3) != null && client.thePlayer.inventory.armorItemInSlot(2) != null);
		context.waitTicks(2 * SETTLE_TICKS);
		context.runOnClient(client -> {
			ItemStack held = client.thePlayer.getHeldItem();
			ItemStack drawn = (ItemStack) Internals.get(client.getItemRenderer(), ItemRenderer.class, "itemToRender");
			check(name(held).equals("minecraft:diamond_sword") && name(drawn).equals("trident"),
					"the player should still hold the server's sword, drawn as a trident, not " + held + " drawn as " + drawn);
			check(com.urntt.versionextra.client.glide.WingsLayer.isWorn(client.thePlayer), "the player should be seen with wings");
			checkSent(held, OriginalItems.shown(held));
			checkOwnBody(client, held);
			client.gameSettings.thirdPersonView = 1;
		});
		context.waitForFrames(2);
		context.takeScreenshot("version-extra-translated-own");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
		context.waitForFrames(2);
		context.takeScreenshot("version-extra-translated-inventory");
		context.setScreen(() -> null);
	}

	/** What windows draw, what the player's head wears, and how the arm holds the item, which could block if it were the server's sword. */
	private static void checkOwnBody(final Minecraft client, final ItemStack held) {
		String drawn = DrawnItems.of(() -> client.getRenderItem().renderItemIntoGUI(held, 0, 0)).stream().map(item -> name(item.stack))
				.collect(Collectors.joining(" "));
		check(drawn.equals("trident"), "windows should draw a trident, not " + drawn);
		RenderPlayer renderer = (RenderPlayer) client.getRenderManager().<AbstractClientPlayer>getEntityRenderObject(client.thePlayer);
		ItemStack helmet = new LayerBipedArmor(renderer).getCurrentArmor(client.thePlayer, 4);
		check(name(helmet).equals("turtle_helmet"), "the player should be seen with a turtle shell, not " + helmet);
		client.thePlayer.setItemInUse(held, 100);
		renderer.renderRightArm(client.thePlayer);
		client.thePlayer.clearItemInUse();
		LOGGER.info("The arm that uses the item has the pose {}", renderer.getMainModel().heldItemRight);
		check(renderer.getMainModel().heldItemRight == 1, "the arm should not block with the trident");
	}

	/** Servers only get to hear about their own item. */
	private static void checkSent(final ItemStack received, final ItemStack shown) {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeItemStackToBuffer(shown);
		try {
			ItemStack sent = buffer.readItemStackFromBuffer();
			check(ItemStack.areItemStacksEqual(sent, received), "the server should be told of " + received + received.getTagCompound() + ", not "
					+ sent + sent.getTagCompound());
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static void checkOthers(final ClientGameTestContext context, final DedicatedServer server) {
		server.run("summon armor_stand 2.5 " + GROUND + " 4.5 {ShowArms:1b,Rotation:[180f,0f],equipment:{mainhand:{id:\"mace\"},"
				+ "chest:{id:\"elytra\"},head:{id:\"copper_helmet\"}}}", "Summoned new Armor Stand");
		server.run("summon item -1.5 " + GROUND + " 4.5 {Item:{id:\"amethyst_shard\",count:3},PickupDelay:32767}", "Summoned new");
		server.run("setblock 0 -58 6 stone", "Changed the block");
		server.run("summon item_frame 0 -58 5 {Facing:2b,Pos:[0.5d,-57.5d,5.5d],block_pos:[I;0,-58,5],Item:{id:\"spyglass\"}}", "Summoned new Item Frame");
		context.waitFor("the armor stand", client -> find(client, net.minecraft.entity.item.EntityArmorStand.class) != null);
		waitUntilTold(context, server);
		context.waitTicks(SETTLE_TICKS);
		String seen = context.computeOnClient(client -> {
			EntityLivingBase stand = find(client, net.minecraft.entity.item.EntityArmorStand.class);
			EntityItem item = find(client, EntityItem.class);
			EntityItemFrame frame = find(client, EntityItemFrame.class);
			return name(stand.getHeldItem()) + " " + name(stand.getEquipmentInSlot(3)) + " " + name(stand.getEquipmentInSlot(4)) + " "
					+ describe(item.getEntityItem()) + " " + name(frame.getDisplayedItem());
		});
		context.takeScreenshot("version-extra-translated-others");
		LOGGER.info("Others hold, wear, and are: {}", seen);
		check(seen.equals("mace elytra copper_helmet 3 amethyst_shard spyglass"),
				"others should hold, wear, and be mace elytra copper_helmet 3 amethyst_shard spyglass, not " + seen);
	}

	private static void checkEntities(final ClientGameTestContext context, final DedicatedServer server) {
		String at = " " + GROUND + ".0 8.5 ";
		// Bullets that aim at nobody fall, and skulls get faster by themselves.
		checkNoWindCharge(context, server, "shulker_bullet", "Motion:[0.0,0.15,0.0]");
		checkNoWindCharge(context, server, "wither_skull", "Motion:[0.0,0.1,0.0]");
		server.run("summon wither 0.5 " + GROUND + ".0 16.5 {NoAI:1b,Silent:1b,UUID:[I;1,2,3,6]}", "Summoned new Wither");
		waitUntilTold(context, server);
		checkNoWindCharge(context, server, "wither_skull", "Owner:[I;1,2,3,6],Motion:[0.0,1.5,0.0]");
		checkWindCharge(context, server, "breeze_wind_charge", 0.7, "");
		context.takeScreenshot("version-extra-translated-wind-charge");
		checkWindCharge(context, server, "wind_charge", 1.5, "");

		server.run("summon zombie 5.5" + at + "{NoAI:1b,Silent:1b,UUID:[I;1,2,3,4],equipment:{mainhand:{id:\"trident\","
				+ "components:{enchantments:{loyalty:2}}}}}", "Summoned new Zombie");
		waitUntilTold(context, server);
		checkWindCharge(context, server, "wind_charge", 1.5, ",Owner:[I;1,2,3,4]");
		server.run("summon zombie -5.5" + at + "{NoAI:1b,Silent:1b,UUID:[I;1,2,3,5],equipment:{mainhand:{id:\"bow\"}}}", "Summoned new Zombie");
		waitUntilTold(context, server);
		server.run("summon arrow -5.5 -50.0 8.5 {Owner:[I;1,2,3,5],NoGravity:1b,Motion:[0.0,0.05,0.0]}", "Summoned new Arrow");
		server.run("summon trident 5.5 -50.0 8.5 {Owner:[I;1,2,3,4],NoGravity:1b,Motion:[0.0,0.05,0.0]}", "Summoned new Trident");
		waitUntilTold(context, server);
		String seen = context.computeOnClient(client -> client.theWorld.loadedEntityList.stream().filter(entity -> entity instanceof EntityArrow)
				.map(entity -> entity.getClass().getSimpleName() + (entity instanceof EntityTrident && ((EntityTrident) entity).isGlinting() ? " glinting" : "")
						+ (entity.posX > 0.0 ? " right" : " left")).sorted().collect(Collectors.joining(", ")));
		LOGGER.info("In flight: {}", seen);
		check(seen.equals("EntityArrow left, EntityTrident glinting right"),
				"an arrow and a glinting trident should be in flight, not " + seen);
		check(context.computeOnClient(client -> find(client, EntitySpectralArrow.class) == null), "no arrow should be a spectral one");
	}

	/** One that starts with a speed, and may be a lot faster after a while. */
	private static void checkNoWindCharge(final ClientGameTestContext context, final DedicatedServer server, final String kind, final String data) {
		server.run("summon " + kind + " 3.5 -50 8.5 {" + data + "}", "Summoned new");
		Set<String> seen = new TreeSet<>();
		for (int tick = 0; tick < FASTER_TICKS; tick++) {
			context.waitTick();
			context.runOnClient(client -> client.theWorld.loadedEntityList.stream()
					.filter(entity -> entity instanceof EntityWindCharge || entity instanceof EntityWitherSkull)
					.forEach(entity -> seen.add(entity.getClass().getSimpleName())));
		}
		LOGGER.info("A {} with {} is {}", kind, data, seen);
		check(!seen.contains("EntityWindCharge") && (seen.contains("EntityWitherSkull") || !kind.equals("wither_skull")),
				"a " + kind + " with " + data + " should not become " + seen);
		server.run("kill @e[type=" + kind + "]", "");
	}

	/** One that flies straight up, where nothing is in the way, and does not get faster, like those that players throw. */
	private static void checkWindCharge(final ClientGameTestContext context, final DedicatedServer server, final String kind, final double speed, final String more) {
		server.run("kill @e[type=!player,type=!armor_stand,type=!item_frame,type=!item,type=!zombie]", "");
		context.waitFor("no wind charge", client -> find(client, EntityWindCharge.class) == null);
		server.run("summon " + kind + " 3.5 -56.0 8.5 {Motion:[0.0," + speed + ",0.0],acceleration_power:0.0" + more + "}", "Summoned new");
		context.waitFor("a " + kind + " with a speed of " + speed, client -> find(client, EntityWindCharge.class) != null);
		double shown = context.computeOnClient(client -> find(client, EntityWindCharge.class).motionY);
		LOGGER.info("The {} with a speed of {} rises with a speed of {}", kind, speed, shown);
		check(Math.abs(shown - speed) < 0.001, "the " + kind + " should rise " + speed + " blocks in a tick, not " + shown);
		double before = context.computeOnClient(client -> find(client, EntityWindCharge.class).posY);
		context.waitFor("the " + kind + " to rise", client -> find(client, EntityWindCharge.class).posY > before + speed);
	}

	/** Waits for something that the server does after all that it was told to do before, and then until its entities are up to date. */
	private static void waitUntilTold(final ClientGameTestContext context, final DedicatedServer server) {
		boolean isStone = context.computeOnClient(client -> client.theWorld.getBlockState(MARK).getBlock() == Blocks.stone);
		server.run("setblock " + MARK.getX() + " " + MARK.getY() + " " + MARK.getZ() + (isStone ? " gold_block" : " stone"), "Changed the block");
		context.waitFor("the mark", client -> client.theWorld.getBlockState(MARK).getBlock() == (isStone ? Blocks.gold_block : Blocks.stone));
		context.waitTicks(SETTLE_TICKS);
	}

	private static <T extends Entity> T find(final Minecraft client, final Class<T> kind) {
		for (Entity entity : new ArrayList<>(client.theWorld.loadedEntityList)) {
			if (kind.isInstance(entity) && !entity.isDead) {
				return kind.cast(entity);
			}
		}
		return null;
	}
}
