package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.Brewing.brew;
import static com.urntt.versionextra.gametest.Brewing.describe;
import static com.urntt.versionextra.gametest.Brewing.expect;
import static com.urntt.versionextra.gametest.Brewing.potion;
import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.potion.ExtraPotion;
import com.urntt.versionextra.trim.Trimming;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;

/** Checks turtle shells, and the potion of the turtle master that they make. */
final class VersionExtraTurtleGameTest implements ClientGameTest {
	private static final int HEAD = 3;
	private static final int AIR = 300;
	private static final int BREATH = 200;
	private static final int WATER = 0;
	private static final int AWKWARD = 16;
	private static final int THICK = 32;
	private static final int THROWN_AWKWARD = 16 | 16384;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraTurtleGameTest::checkHelmet);
		checkBreath(context);
		checkLooks(context);
		context.runOnServer(VersionExtraTurtleGameTest::checkBrewing);
		checkEffects(context);
		checkNames(context);
		checkCreative(context);
		context.leaveWorld();
	}

	private static void checkHelmet(final MinecraftServer server) {
		ItemStack scute = new ItemStack(ExtraItems.TURTLE_SCUTE);
		ItemStack helmet = craft(server, scute, scute, scute, scute, null, scute);
		checkMade(helmet, ExtraItems.TURTLE_HELMET, 1);
		ItemArmor armor = (ItemArmor) helmet.getItem();
		String numbers = helmet.getMaxDamage() + " " + armor.damageReduceAmount + " " + armor.getItemEnchantability(helmet) + " " + armor.armorType;
		LOGGER.info("How long a turtle shell lasts, protects, and takes enchantments, and where it is worn: {}", numbers);
		check(numbers.equals("275 2 9 0"), "the numbers of a turtle shell are " + numbers);
		check(armor.getIsRepairable(helmet, scute) && !armor.getIsRepairable(helmet, new ItemStack(Items.leather)), "only scutes should repair it");
		check(Trimming.isTrimmable(helmet), "it should take trims");
	}

	/** On land, it always gives air for ten more seconds, which run out under water, and only then does the player hold their breath. */
	private static void checkBreath(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).inventory.armorInventory[HEAD] = new ItemStack(ExtraItems.TURTLE_HELMET));
		TestWorld.waitForServer(context, 30);
		String effect = context.computeOnServer(server -> breath(player(server)));
		check(effect.equals("I for " + BREATH) || effect.equals("I for " + (BREATH - 1)), "on land, the player should have the whole time left, not " + effect);
		check(context.computeOnClient(client -> !client.thePlayer.getActivePotionEffect(Potion.waterBreathing).getIsShowParticles()),
				"the effect should have no swirls");
		fill(context, true);
		TestWorld.waitForServer(context, 40);
		int[] left = context.computeOnServer(server -> new int[] {
				player(server).getActivePotionEffect(Potion.waterBreathing).getDuration(), player(server).getAir()});
		LOGGER.info("After 2 seconds under water, a turtle shell gives air for {} more ticks, and the player has {}", left[0], left[1]);
		check(left[0] <= BREATH - 30 && left[0] >= BREATH - 45, "the time should run out under water, but " + left[0] + " ticks are left");
		check(left[1] == AIR, "the player should not hold their breath yet, but " + left[1] + " is left");
		context.runOnServer(server -> player(server).removePotionEffect(Potion.waterBreathing.id));
		TestWorld.waitForServer(context, 20);
		int air = context.computeOnServer(server -> {
			check(!player(server).isPotionActive(Potion.waterBreathing), "the time should not start again under water");
			return player(server).getAir();
		});
		check(air < AIR - 15, "without the effect, the player should hold their breath, but " + air + " is left");
		fill(context, false);
		TestWorld.waitForServer(context, 5);
		check(context.computeOnServer(server -> breath(player(server))).startsWith("I for "), "it should start again on land");
		context.runOnServer(server -> {
			player(server).inventory.clear();
			player(server).clearActivePotions();
		});
		TestWorld.waitForServer(context, 5);
		check(context.computeOnServer(server -> breath(player(server))).equals("-"), "without a turtle shell, there should be no effect");
	}

	private static String breath(final EntityPlayerMP player) {
		PotionEffect effect = player.getActivePotionEffect(Potion.waterBreathing);
		return effect == null ? "-" : (effect.getAmplifier() == 0 ? "I" : "more than I") + " for " + effect.getDuration();
	}

	/** Puts still water around the player, or takes it away. */
	private static void fill(final ClientGameTestContext context, final boolean isWater) {
		context.runOnServer(server -> {
			BlockPos feet = new BlockPos(player(server));
			for (BlockPos pos : BlockPos.getAllInBox(feet.add(-2, 0, -2), feet.add(2, 3, 2))) {
				// Without telling the blocks around, so that it does not flow.
				world(server).setBlockState(pos, (isWater ? Blocks.water : Blocks.air).getDefaultState(), 2);
			}
		});
	}

	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnServer(server -> player(server).inventory.armorInventory[HEAD] = new ItemStack(ExtraItems.TURTLE_HELMET));
		context.waitFor("the helmet", client -> client.thePlayer.getCurrentArmor(HEAD) != null);
		context.runOnClient(client -> {
			List<String> textures = DrawnTextures.of(() -> render(client.getRenderManager(), client.thePlayer));
			check(textures.contains("textures/entity/equipment/humanoid/turtle_scute.png"), "the player should wear a turtle shell, not " + textures);
			client.gameSettings.thirdPersonView = 2;
		});
		context.waitForFrames(3);
		context.takeScreenshot("version-extra-turtle-shell");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		context.runOnServer(server -> player(server).inventory.clear());
	}

	private static void render(final RenderManager manager, final Entity entity) {
		manager.renderEntityWithPosYaw(entity, 0.0, 0.0, 0.0, 0.0F, 1.0F);
	}

	/** What a brewing stand makes of potions, one step after the other. */
	private static void checkBrewing(final MinecraftServer server) {
		ItemStack helmet = new ItemStack(ExtraItems.TURTLE_HELMET);
		ItemStack redstone = new ItemStack(Items.redstone);
		ItemStack glowstone = new ItemStack(Items.glowstone_dust);
		ItemStack gunpowder = new ItemStack(Items.gunpowder);
		for (int other : new int[] {WATER, THICK}) {
			check(brew(server, potion(other), helmet) == null, "only awkward potions should become ones of the turtle master, not " + other);
		}
		ItemStack plain = brew(server, potion(AWKWARD), helmet);
		expect("a turtle shell in an awkward potion", plain, "drink: slowness 4 for 400, resistance 3 for 400");
		expect("a turtle shell in a thrown awkward potion", brew(server, potion(THROWN_AWKWARD), helmet),
				"throw: slowness 4 for 400, resistance 3 for 400");
		ItemStack longer = brew(server, plain, redstone);
		expect("redstone in it", longer, "drink: slowness 4 for 800, resistance 3 for 800");
		ItemStack stronger = brew(server, plain, glowstone);
		expect("glowstone dust in it", stronger, "drink: slowness 6 for 400, resistance 4 for 400");
		expect("gunpowder in it", brew(server, plain, gunpowder), "throw: slowness 4 for 400, resistance 3 for 400");
		expect("gunpowder in the longer one", brew(server, longer, gunpowder), "throw: slowness 4 for 800, resistance 3 for 800");
		expect("gunpowder in the stronger one", brew(server, stronger, gunpowder), "throw: slowness 6 for 400, resistance 4 for 400");
		// 1.8.9 lets the two take each other's place in all of its potions.
		expect("glowstone dust in the longer one", brew(server, longer, glowstone), "drink: slowness 6 for 400, resistance 4 for 400");
		expect("redstone in the stronger one", brew(server, stronger, redstone), "drink: slowness 4 for 800, resistance 3 for 800");
		List<String> others = new ArrayList<>();
		for (Item item : Item.itemRegistry) {
			ItemStack ingredient = new ItemStack(item);
			if (item != Items.redstone && item != Items.glowstone_dust && item != Items.gunpowder && brew(server, plain, ingredient) != null) {
				others.add(item.getUnlocalizedName());
			}
		}
		check(others.isEmpty(), "nothing else should change the potion, but these do: " + others);
	}

	/** What happens to who drinks it. */
	private static void checkEffects(final ClientGameTestContext context) {
		String drunk = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			ItemStack potion = potion(ExtraPotion.TURTLE_MASTER.brew(AWKWARD));
			player.clearActivePotions();
			ItemStack left = potion.getItem().onItemUseFinish(potion, player.worldObj, player);
			check(left.getItem() == Items.glass_bottle, "the bottle should be left, not " + left);
			String effects = describe(player.getActivePotionEffects().stream()
					.sorted((first, second) -> first.getPotionID() - second.getPotionID()).collect(Collectors.toList()));
			player.clearActivePotions();
			return effects;
		});
		check(drunk.equals("slowness 4 for 400, resistance 3 for 400"), "whoever drinks it should have its effects, not " + drunk);
	}

	private static void checkNames(final ClientGameTestContext context) {
		checkNames(context, "Potion of the Turtle Master|Slowness IV (0:20)|Resistance III (0:20)|When Applied:|-60% Speed",
				"Splash Potion of the Turtle Master");
		context.switchLanguage("zh_CN");
		checkNames(context, "神龟药水|缓慢 IV (0:20)|抗性提升 III (0:20)|当饮用后：|速度 -60%", "喷溅型 神龟药水");
		context.switchLanguage("en_US");
	}

	private static void checkNames(final ClientGameTestContext context, final String expected, final String expectedThrown) {
		String[] texts = context.computeOnClient(client -> new String[] {
				potion(ExtraPotion.TURTLE_MASTER.brew(AWKWARD)).getTooltip(client.thePlayer, false).stream()
						.map(EnumChatFormatting::getTextWithoutFormattingCodes).map(String::trim).filter(line -> !line.isEmpty())
						.collect(Collectors.joining("|")),
				potion(ExtraPotion.TURTLE_MASTER.brew(THROWN_AWKWARD)).getDisplayName()});
		LOGGER.info("The potion's tooltip: {}; thrown: {}", texts[0], texts[1]);
		check(texts[0].equals(expected), "the tooltip should be " + expected + ", not " + texts[0]);
		check(texts[1].equals(expectedThrown), "what is thrown should be a " + expectedThrown + ", not " + texts[1]);
	}

	/** The creative inventory has all six, each once, however often it is opened. */
	private static void checkCreative(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (int time = 0; time < 2; time++) {
				List<ItemStack> listed = new ArrayList<>();
				Items.potionitem.getSubItems(Items.potionitem, null, listed);
				List<String> own = listed.stream().filter(stack -> ExtraPotion.of(stack.getMetadata()) == ExtraPotion.TURTLE_MASTER)
						.map(Brewing::describe).sorted().collect(Collectors.toList());
				check(own.size() == 6 && own.stream().distinct().count() == 6, "the creative inventory should have six of it, not " + own);
				check(listed.size() - own.size() > 50, "and still have the others, not " + listed.size());
			}
		});
	}
}
