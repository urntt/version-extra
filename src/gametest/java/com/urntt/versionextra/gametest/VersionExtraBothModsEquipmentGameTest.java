package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.NEWER;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.OLDER;
import static com.urntt.versionextra.gametest.VersionExtraBothModsGameTest.choose;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.client.gui.GrindstoneScreen;
import com.urntt.versionextra.item.ExtraItems;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fml.common.Loader;

/** Checks what the equipment gains from urntt/version-forge, if that mod is there too: newer numbers and sounds, curses, and lingering potions. */
final class VersionExtraBothModsEquipmentGameTest implements ClientGameTest {
	private static final String[] RULES = {"WEAPONS", "ARMOR", "ARMOR_SOUNDS", "TOOLTIP_ATTRIBUTES", "CURSES"};
	private static final String LINGERING = "LINGERING_POTIONS";
	private static final BlockPos STAND = new BlockPos(-6, GROUND, 6);
	private static final int BREATH = 3;
	private static final int SPLASH_HEALING = 16453;
	private static final double HEALTH = 100.0;
	private static final float HIT = 10.0F;
	private static final float PRECISION = 1.0E-3F;
	private static final int CHEST = 3;
	private static final int HEAD = 4;

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded("version")) {
			LOGGER.info("urntt/version-forge is not here, so there is nothing to check with it");
			return;
		}
		context.createWorld();
		TestWorld.moveToOrigin(context);
		// Four more than diamond's material adds to each kind of tool in 1.8.9, and one for the hand.
		checkNumbers(context, "9.0 8.0 7.0 6.0", 2.0F, HIT * (25 - 19) / 25.0F);
		checkCopper(context, "6.0 5.0 4.0 3.0");
		for (String rule : RULES) {
			choose(context, rule, NEWER);
		}
		TestWorld.waitForAnswer(context, 2);
		// 20 points with a toughness of 12 take off 20 - 10 / 5 of 25 parts, and 19 with one of 3 take off 19 - 10 / 2.75.
		checkNumbers(context, "8.0 10.0 6.0 6.5", HIT * (25 - 18) / 25.0F, HIT * (25.0F - 19.0F + 10.0F / 2.75F) / 25.0F);
		checkCopper(context, "5.0 9.0 3.0 3.5");
		checkTooltip(context);
		checkSound(context);
		checkCurses(context);
		checkElytra(context);
		checkBrewing(context);
		for (String rule : RULES) {
			choose(context, rule, OLDER);
		}
		context.leaveWorld();
	}

	/** Compares how much netherite tools hurt, and how much of a hit goes through the armor of a player and a horse. */
	private static void checkNumbers(final ClientGameTestContext context, final String damage, final float player, final float horse) {
		TestWorld.waitForAnswer(context, 2);
		String[] hurt = context.computeOnServer(server -> Arrays.stream(new Item[] {ExtraItems.NETHERITE_SWORD, ExtraItems.NETHERITE_AXE,
				ExtraItems.NETHERITE_PICKAXE, ExtraItems.NETHERITE_SHOVEL}).map(tool -> String.valueOf(hit(player(server), tool))).toArray(String[]::new));
		LOGGER.info("What a sword, an axe, a pickaxe, and a shovel of netherite take: {}", String.join(" ", hurt));
		check(String.join(" ", hurt).equals(damage), "netherite tools should take " + damage + ", not " + String.join(" ", hurt));
		float[] taken = context.computeOnServer(server -> {
			EntityPlayerMP wearer = player(server);
			Item[] armor = {ExtraItems.NETHERITE_BOOTS, ExtraItems.NETHERITE_LEGGINGS, ExtraItems.NETHERITE_CHESTPLATE, ExtraItems.NETHERITE_HELMET};
			for (int slot = 0; slot < armor.length; slot++) {
				wearer.inventory.armorInventory[slot] = new ItemStack(armor[slot]);
			}
			wearer.setHealth(wearer.getMaxHealth());
			wearer.hurtResistantTime = 0;
			wearer.attackEntityFrom(DamageSource.causeMobDamage(new EntityPig(world(server))), HIT);
			float left = wearer.getHealth();
			wearer.inventory.clear();
			wearer.setHealth(wearer.getMaxHealth());
			EntityHorse mount = new EntityHorse(world(server));
			mount.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
			mount.setHealth((float) HEALTH);
			mount.setHorseArmorStack(new ItemStack(ExtraItems.NETHERITE_HORSE_ARMOR));
			mount.attackEntityFrom(DamageSource.cactus, HIT);
			return new float[] {wearer.getMaxHealth() - left, (float) HEALTH - mount.getHealth()};
		});
		LOGGER.info("What a hit of {} takes from a player and a horse in netherite: {} and {}", HIT, taken[0], taken[1]);
		check(Math.abs(taken[0] - player) < PRECISION, "a player in netherite should take " + player + ", not " + taken[0]);
		check(Math.abs(taken[1] - horse) < PRECISION, "a horse in netherite should take " + horse + ", not " + taken[1]);
	}

	/** Copper follows version-forge's weapon damage as well. */
	private static void checkCopper(final ClientGameTestContext context, final String damage) {
		String hurt = context.computeOnServer(server -> Arrays.stream(new Item[] {ExtraItems.COPPER_SWORD, ExtraItems.COPPER_AXE,
				ExtraItems.COPPER_PICKAXE, ExtraItems.COPPER_SHOVEL}).map(tool -> String.valueOf(hit(player(server), tool)))
				.collect(Collectors.joining(" ")));
		LOGGER.info("What a sword, an axe, a pickaxe, and a shovel of copper take: {}", hurt);
		check(hurt.equals(damage), "copper tools should take " + damage + ", not " + hurt);
	}

	private static float hit(final EntityPlayerMP player, final Item tool) {
		player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(tool);
		// Lets the tool count, as the next tick would.
		player.onUpdateEntity();
		EntityPig pig = new EntityPig(player.worldObj);
		pig.setPosition(player.posX, player.posY, player.posZ + 1.0);
		pig.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		pig.setHealth((float) HEALTH);
		player.fallDistance = 0.0F;
		player.attackTargetEntityWithCurrentItem(pig);
		player.inventory.mainInventory[player.inventory.currentItem] = null;
		return (float) HEALTH - pig.getHealth();
	}

	private static void checkTooltip(final ClientGameTestContext context) {
		String lines = context.computeOnClient(client -> {
			List<String> tooltip = new ItemStack(ExtraItems.NETHERITE_CHESTPLATE).getTooltip(client.thePlayer, false);
			return tooltip.stream().map(EnumChatFormatting::getTextWithoutFormattingCodes).collect(Collectors.joining("|"));
		});
		LOGGER.info("The tooltip of a netherite chestplate: {}", lines);
		check(lines.equals("Netherite Chestplate||When on Chest:|+8 Armor|+3 Armor Toughness|+1 Knockback Resistance"), "the tooltip should have"
				+ " everything that the armor does, not " + lines);
	}

	private static void checkSound(final ClientGameTestContext context) {
		PlayedSounds.take(context);
		checkSound(context, CHEST, ExtraItems.NETHERITE_CHESTPLATE, "netherite");
		checkSound(context, CHEST, ExtraItems.COPPER_CHESTPLATE, "copper");
		checkSound(context, HEAD, ExtraItems.TURTLE_HELMET, "turtle");
	}

	private static void checkSound(final ClientGameTestContext context, final int slot, final Item armor, final String material) {
		context.runOnServer(server -> player(server).setCurrentItemOrArmor(slot, new ItemStack(armor)));
		TestWorld.waitForAnswer(context, 3);
		String heard = PlayedSounds.takeNames(context, "");
		check(heard.equals("item.armor.equip_" + material), "putting " + material + " on should have its own sound, not \"" + heard + "\"");
		context.runOnServer(server -> player(server).setCurrentItemOrArmor(slot, null));
		TestWorld.waitForAnswer(context, 3);
	}

	/** A grindstone leaves curses on, and asks an anvil for as much as they would have cost. */
	private static void checkCurses(final ClientGameTestContext context) {
		VersionExtraTablesGameTest.open(context, ExtraBlocks.GRINDSTONE, GrindstoneScreen.class);
		String single = grind(context, cursed(true, false), null);
		check(single.equals("vanishing_curse 1, repair cost 1"), "a grindstone should leave the curse, not " + single);
		String both = grind(context, cursed(true, false), cursed(true, true));
		check(both.equals("binding_curse 1, vanishing_curse 1, repair cost 3"), "a grindstone should leave the curses of both, not " + both);
		VersionExtraTablesGameTest.fill(context, null, null);
		VersionExtraTablesGameTest.close(context);
	}

	/** An elytra only takes the place of a chestplate that comes off. */
	private static void checkElytra(final ClientGameTestContext context) {
		String worn = context.computeOnServer(server -> worn(player(server), true) + " " + worn(player(server), false));
		LOGGER.info("What is worn after using an elytra with and without the Curse of Binding on the chestplate: {}", worn);
		check(worn.equals("chestplateIron elytra"), "the curse should keep the chestplate on, but only the curse, not: " + worn);
	}

	private static String worn(final EntityPlayerMP player, final boolean isBound) {
		ItemStack chestplate = new ItemStack(Items.iron_chestplate);
		if (isBound) {
			chestplate.addEnchantment(Enchantment.getEnchantmentByLocation("binding_curse"), 1);
		}
		player.inventory.armorInventory[CHEST - 1] = chestplate;
		player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(ExtraItems.ELYTRA));
		player.getHeldItem().useItemRightClick(player.worldObj, player);
		String worn = player.inventory.armorInventory[CHEST - 1].getUnlocalizedName();
		player.inventory.clear();
		return worn.substring(worn.lastIndexOf('.') + 1);
	}

	private static ItemStack cursed(final boolean vanishes, final boolean binds) {
		ItemStack helmet = new ItemStack(Items.iron_helmet);
		helmet.addEnchantment(Enchantment.protection, 2);
		if (vanishes) {
			helmet.addEnchantment(Enchantment.getEnchantmentByLocation("vanishing_curse"), 1);
		}
		if (binds) {
			helmet.addEnchantment(Enchantment.getEnchantmentByLocation("binding_curse"), 1);
		}
		return helmet;
	}

	private static String grind(final ClientGameTestContext context, final ItemStack first, final ItemStack second) {
		VersionExtraTablesGameTest.fill(context, first, second);
		return context.computeOnServer(server -> {
			ItemStack result = VersionExtraTablesGameTest.result(player(server));
			Map<String, Integer> enchantments = new TreeMap<>();
			EnchantmentHelper.getEnchantments(result).forEach((id, level) -> enchantments.put(name(id), level));
			return enchantments.entrySet().stream().map(entry -> entry.getKey() + " " + entry.getValue() + ", ").collect(Collectors.joining())
					+ "repair cost " + result.getRepairCost();
		});
	}

	private static String name(final int id) {
		return Enchantment.func_181077_c().stream().filter(name -> Enchantment.getEnchantmentByLocation(name.toString()).effectId == id)
				.findFirst().get().getResourcePath();
	}

	/** Dragon's breath makes splash potions linger while the other mod has them, and leaves its bottle. */
	private static void checkBrewing(final ClientGameTestContext context) {
		String without = brew(context, 1, null);
		check(without.equals("nothing"), "in 1.8.9, dragon's breath should do nothing, not " + without);
		choose(context, LINGERING, NEWER);
		TestWorld.waitForAnswer(context, 2);
		String last = brew(context, 1, null);
		check(last.equals("lingering, lingering, lingering, 1xitem.glassBottle, 0 dropped"), "the last dragon's breath should leave its bottle, not " + last);
		String more = brew(context, 2, null);
		check(more.equals("lingering, lingering, lingering, 1xitem.version-extra.dragon_breath, 1 dropped"), "the bottle should drop next to more"
				+ " dragon's breath, not " + more);
		ItemStack lingering = context.computeOnServer(server -> ((TileEntityBrewingStand) world(server).getTileEntity(STAND)).getStackInSlot(0).copy());
		String again = brew(context, 1, lingering);
		check(again.equals("nothing"), "what lingers already should stay as it is, not " + again);
		choose(context, LINGERING, OLDER);
	}

	private static String brew(final ClientGameTestContext context, final int breath, final ItemStack potion) {
		return context.computeOnServer(server -> {
			TileEntityBrewingStand before = (TileEntityBrewingStand) world(server).getTileEntity(STAND);
			if (before != null) {
				before.clear();
			}
			world(server).setBlockToAir(STAND);
			world(server).setBlockState(STAND, Blocks.brewing_stand.getDefaultState());
			TileEntityBrewingStand stand = (TileEntityBrewingStand) world(server).getTileEntity(STAND);
			for (int slot = 0; slot < BREATH; slot++) {
				stand.setInventorySlotContents(slot, potion == null ? new ItemStack(Items.potionitem, 1, SPLASH_HEALING) : potion.copy());
			}
			stand.setInventorySlotContents(BREATH, new ItemStack(ExtraItems.DRAGON_BREATH, breath));
			if (!(boolean) Internals.call(Internals.method(TileEntityBrewingStand.class, "canBrew"), stand)) {
				return "nothing";
			}
			Internals.call(Internals.method(TileEntityBrewingStand.class, "brewPotions"), stand);
			StringBuilder result = new StringBuilder();
			for (int slot = 0; slot < BREATH; slot++) {
				result.append(isLingering(stand.getStackInSlot(slot)) ? "lingering, " : "other, ");
			}
			ItemStack left = stand.getStackInSlot(BREATH);
			List<EntityItem> dropped = world(server).getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(STAND, STAND.add(1, 1, 1)),
					item -> item.getEntityItem().getItem() == Items.glass_bottle);
			dropped.forEach(EntityItem::setDead);
			return result + (left == null ? "-" : left.stackSize + "x" + left.getUnlocalizedName()) + ", " + dropped.size() + " dropped";
		});
	}

	private static boolean isLingering(final ItemStack potion) {
		try {
			return (boolean) Class.forName("com.urntt.version.potion.PotionItems").getMethod("isLingering", ItemStack.class).invoke(null, potion);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}
}
