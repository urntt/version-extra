package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.checkSmelted;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.trim.Trimming;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;

/** Checks the equipment made of copper, and raw ores: what the ores drop, how both are made, and how they look. */
final class VersionExtraCopperGameTest implements ClientGameTest {
	private static final BlockPos ORE = new BlockPos(4, 6, 4);
	private static final int DROPS = 3000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraCopperGameTest::checkRecipes);
		context.runOnServer(VersionExtraCopperGameTest::checkRawRecipes);
		checkTools(context);
		checkArmor(context);
		checkDrops(context);
		checkBlocks(context);
		checkHorse(context);
		checkLooks(context);
		context.leaveWorld();
	}

	private static void checkRecipes(final MinecraftServer server) {
		ItemStack ingot = new ItemStack(ExtraItems.COPPER_INGOT);
		ItemStack nugget = new ItemStack(ExtraItems.COPPER_NUGGET);
		ItemStack stick = new ItemStack(Items.stick);
		checkMade(craft(server, ingot), ExtraItems.COPPER_NUGGET, 9);
		checkMade(craft(server, nugget, nugget, nugget, nugget, nugget, nugget, nugget, nugget, nugget), ExtraItems.COPPER_INGOT, 1);
		checkMade(craft(server, null, ingot, null, null, ingot, null, null, stick), ExtraItems.COPPER_SWORD, 1);
		checkMade(craft(server, null, ingot, null, null, stick, null, null, stick), ExtraItems.COPPER_SHOVEL, 1);
		checkMade(craft(server, ingot, ingot, ingot, null, stick, null, null, stick), ExtraItems.COPPER_PICKAXE, 1);
		checkMade(craft(server, ingot, ingot, null, ingot, stick, null, null, stick), ExtraItems.COPPER_AXE, 1);
		checkMade(craft(server, ingot, ingot, null, null, stick, null, null, stick), ExtraItems.COPPER_HOE, 1);
		checkMade(craft(server, ingot, ingot, ingot, ingot, null, ingot), ExtraItems.COPPER_HELMET, 1);
		checkMade(craft(server, ingot, null, ingot, ingot, ingot, ingot, ingot, ingot, ingot), ExtraItems.COPPER_CHESTPLATE, 1);
		checkMade(craft(server, ingot, ingot, ingot, ingot, null, ingot, ingot, null, ingot), ExtraItems.COPPER_LEGGINGS, 1);
		checkMade(craft(server, ingot, null, ingot, ingot, null, ingot), ExtraItems.COPPER_BOOTS, 1);
		// However worn it is.
		for (Item item : new Item[] {ExtraItems.COPPER_SWORD, ExtraItems.COPPER_SHOVEL, ExtraItems.COPPER_PICKAXE, ExtraItems.COPPER_AXE,
				ExtraItems.COPPER_HOE, ExtraItems.COPPER_HELMET, ExtraItems.COPPER_CHESTPLATE, ExtraItems.COPPER_LEGGINGS, ExtraItems.COPPER_BOOTS}) {
			checkSmelted(new ItemStack(item, 1, 30), ExtraItems.COPPER_NUGGET, 0.1F);
		}
		checkSmelted(new ItemStack(ExtraItems.COPPER_HORSE_ARMOR), ExtraItems.COPPER_NUGGET, 0.1F);
	}

	private static void checkRawRecipes(final MinecraftServer server) {
		checkRaw(server, ExtraItems.RAW_IRON, ExtraBlocks.RAW_IRON_BLOCK, Items.iron_ingot, 0.7F);
		checkRaw(server, ExtraItems.RAW_COPPER, ExtraBlocks.RAW_COPPER_BLOCK, ExtraItems.COPPER_INGOT, 0.7F);
		checkRaw(server, ExtraItems.RAW_GOLD, ExtraBlocks.RAW_GOLD_BLOCK, Items.gold_ingot, 1.0F);
		// The ores themselves still smelt.
		checkSmelted(new ItemStack(Blocks.iron_ore), Items.iron_ingot, 0.7F);
		checkSmelted(new ItemStack(Blocks.gold_ore), Items.gold_ingot, 1.0F);
	}

	private static void checkRaw(final MinecraftServer server, final Item raw, final Block block, final Item ingot, final float experience) {
		ItemStack one = new ItemStack(raw);
		checkMade(craft(server, one, one, one, one, one, one, one, one, one), Item.getItemFromBlock(block), 1);
		checkMade(craft(server, new ItemStack(block)), raw, 9);
		checkSmelted(one, ingot, experience);
	}

	private static void checkTools(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			StringBuilder tools = new StringBuilder();
			for (Item item : new Item[] {ExtraItems.COPPER_SWORD, ExtraItems.COPPER_SHOVEL, ExtraItems.COPPER_PICKAXE, ExtraItems.COPPER_AXE,
					ExtraItems.COPPER_HOE}) {
				ItemStack stack = new ItemStack(item);
				double damage = stack.getAttributeModifiers().get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName()).stream()
						.mapToDouble(modifier -> modifier.getAmount()).sum();
				tools.append(String.format(Locale.ROOT, "%d %.0f %d; ", stack.getMaxDamage(), damage, item.getItemEnchantability(stack)));
				check(item == ExtraItems.COPPER_HOE || item.getIsRepairable(stack, new ItemStack(ExtraItems.COPPER_INGOT)),
						"copper should repair " + item.getUnlocalizedName());
			}
			LOGGER.info("How long copper tools last, hurt, and take enchantments: {}", tools);
			// They hurt as those of stone. Hoes cannot be enchanted in 1.8.9.
			check(tools.toString().equals("190 5 13; 190 2 13; 190 3 13; 190 4 13; 190 0 0; "), "the tools are " + tools);
			ItemStack pickaxe = new ItemStack(ExtraItems.COPPER_PICKAXE);
			check(pickaxe.getStrVsBlock(Blocks.stone) == 5.0F && new ItemStack(ExtraItems.COPPER_AXE).getStrVsBlock(Blocks.log) == 5.0F
					&& new ItemStack(ExtraItems.COPPER_SHOVEL).getStrVsBlock(Blocks.dirt) == 5.0F, "the tools should be faster than stone");
			check(digs(player(server), pickaxe, Blocks.iron_ore) && digs(player(server), pickaxe, Blocks.lapis_ore)
					&& !digs(player(server), pickaxe, Blocks.gold_ore) && !digs(player(server), pickaxe, Blocks.diamond_ore), "copper should dig what stone does");
		});
	}

	private static boolean digs(final EntityPlayerMP player, final ItemStack pickaxe, final Block block) {
		player.worldObj.setBlockState(ORE, block.getDefaultState());
		player.inventory.setInventorySlotContents(player.inventory.currentItem, pickaxe);
		boolean digs = block.canHarvestBlock(player.worldObj, ORE, player);
		player.worldObj.setBlockToAir(ORE);
		player.inventory.clear();
		return digs;
	}

	private static void checkArmor(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			StringBuilder pieces = new StringBuilder();
			for (Item item : armor()) {
				ItemStack stack = new ItemStack(item);
				pieces.append(stack.getMaxDamage()).append(' ').append(((ItemArmor) item).damageReduceAmount).append("; ");
				check(item.getIsRepairable(stack, new ItemStack(ExtraItems.COPPER_INGOT)) && item.getItemEnchantability(stack) == 8,
						"copper should repair " + item.getUnlocalizedName());
				check(Trimming.isTrimmable(stack), item.getUnlocalizedName() + " should take trims");
				player(server).inventory.armorInventory[3 - ((ItemArmor) item).armorType] = stack;
			}
			check(pieces.toString().equals("143 1; 165 3; 176 4; 121 2; "), "the pieces last and protect: " + pieces);
			check(player(server).getTotalArmorValue() == 10, "all of them should protect with 10 points, not " + player(server).getTotalArmorValue());
			player(server).inventory.clear();
		});
	}

	/** The pieces from the feet up. */
	private static Item[] armor() {
		return new Item[] {ExtraItems.COPPER_BOOTS, ExtraItems.COPPER_LEGGINGS, ExtraItems.COPPER_CHESTPLATE, ExtraItems.COPPER_HELMET};
	}

	/** What the ores drop when a player mines them, and how much Fortune III adds: as with coal, 2.2 times as much on average. */
	private static void checkDrops(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (Block ore : new Block[] {Blocks.iron_ore, Blocks.gold_ore}) {
				Item raw = ore == Blocks.iron_ore ? ExtraItems.RAW_IRON : ExtraItems.RAW_GOLD;
				String name = ore.getUnlocalizedName();
				Map<String, Integer> plain = mined(server, ore, false);
				Map<String, Integer> silk = mined(server, ore, true);
				LOGGER.info("{} drops {}, and {} with Silk Touch", name, plain, silk);
				check(plain.toString().equals("{" + raw.getUnlocalizedName() + "=1}"), name + " should drop raw metal, not " + plain);
				check(silk.toString().equals("{" + Item.getItemFromBlock(ore).getUnlocalizedName() + "=1}"), "and itself with Silk Touch, not " + silk);
				int sum = 0;
				int most = 0;
				for (int time = 0; time < DROPS; time++) {
					int dropped = ore.quantityDroppedWithBonus(3, world(server).rand);
					sum += dropped;
					most = Math.max(most, dropped);
				}
				double average = (double) sum / DROPS;
				LOGGER.info("With Fortune III, {} drops {} on average, and {} at the most", name, average, most);
				check(most == 4 && Math.abs(average - 2.2) < 0.15, "Fortune III should give up to 4, 2.2 on average, not " + average + " and " + most);
				check(ore.getExpDrop(world(server), ORE, 0) == 0, "and no experience");
			}
			check(mined(server, Blocks.diamond_ore, false).toString().equals("{item.diamond=1}"), "diamond ore should stay as it is");
		});
	}

	/** Lets a player mine {@code ore}, and returns what lies there then. */
	private static Map<String, Integer> mined(final MinecraftServer server, final Block ore, final boolean isSilky) {
		EntityPlayerMP player = player(server);
		ItemStack pickaxe = new ItemStack(Items.diamond_pickaxe);
		if (isSilky) {
			pickaxe.addEnchantment(Enchantment.silkTouch, 1);
		}
		player.inventory.setInventorySlotContents(player.inventory.currentItem, pickaxe);
		world(server).setBlockState(ORE, ore.getDefaultState());
		player.theItemInWorldManager.tryHarvestBlock(ORE);
		check(world(server).isAirBlock(ORE), "the ore should be gone");
		player.inventory.clear();
		Map<String, Integer> found = new TreeMap<>();
		for (EntityItem item : world(server).getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(ORE, ORE.add(1, 1, 1)).expand(1.0, 1.0, 1.0))) {
			// Those of earlier calls are only taken out of the world at the end of the tick.
			if (item.isEntityAlive()) {
				found.merge(item.getEntityItem().getUnlocalizedName(), item.getEntityItem().stackSize, Integer::sum);
				item.setDead();
			}
		}
		return found;
	}

	private static void checkBlocks(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (Block block : new Block[] {ExtraBlocks.RAW_IRON_BLOCK, ExtraBlocks.RAW_COPPER_BLOCK, ExtraBlocks.RAW_GOLD_BLOCK}) {
				check(block.getBlockHardness(world(server), ORE) == 5.0F && Math.abs(block.getExplosionResistance(null) - 6.0F) < 0.01F,
						block.getUnlocalizedName() + " should be as hard as a block of iron");
				boolean isGold = block == ExtraBlocks.RAW_GOLD_BLOCK;
				check(!digs(player(server), new ItemStack(Items.wooden_pickaxe), block), "wood should not get " + block.getUnlocalizedName());
				check(digs(player(server), new ItemStack(Items.stone_pickaxe), block) != isGold, "stone should get all but gold");
				check(digs(player(server), new ItemStack(Items.iron_pickaxe), block), "iron should get all");
			}
		});
	}

	private static void checkHorse(final ClientGameTestContext context) {
		int id = context.computeOnServer(server -> {
			EntityHorse horse = new EntityHorse(world(server));
			horse.setPosition(0.5, 4.0, 3.5);
			horse.setHorseType(0);
			horse.setGrowingAge(0);
			horse.setHorseArmorStack(new ItemStack(ExtraItems.COPPER_HORSE_ARMOR));
			world(server).spawnEntityInWorld(horse);
			check(horse.getTotalArmorValue() == 4, "the armor should protect with 4 points, not " + horse.getTotalArmorValue());
			horse.setHorseArmorStack(new ItemStack(ExtraItems.NETHERITE_HORSE_ARMOR));
			check(horse.getTotalArmorValue() == 19, "netherite should still protect with 19 points, not " + horse.getTotalArmorValue());
			horse.setHorseArmorStack(new ItemStack(ExtraItems.COPPER_HORSE_ARMOR));
			horse.tasks.taskEntries.clear();
			return horse.getEntityId();
		});
		context.waitFor("the horse's armor", client -> client.theWorld.getEntityByID(id) != null
				&& ((EntityHorse) client.theWorld.getEntityByID(id)).getTotalArmorValue() == 4);
		context.runOnClient(client -> {
			EntityHorse horse = (EntityHorse) client.theWorld.getEntityByID(id);
			ResourceLocation armor = new ResourceLocation(horse.getVariantTexturePaths()[2]);
			check(armor.getResourcePath().equals("textures/entity/horse/armor/horse_armor_copper.png"), "the horse should look armored, not " + armor);
			try {
				int reddest = 0;
				for (int color : TextureUtil.readImageData(client.getResourceManager(), armor)) {
					reddest = Math.max(reddest, (color >> 16 & 0xFF) - (color & 0xFF));
				}
				check(reddest > 0x50, "the texture should be made of copper");
			} catch (IOException e) {
				throw new AssertionError(e);
			}
		});
		context.runOnServer(server -> world(server).getEntityByID(id).setDead());
	}

	private static void render(final RenderManager manager, final Entity entity) {
		manager.renderEntityWithPosYaw(entity, 0.0, 0.0, 0.0, 0.0F, 1.0F);
	}

	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			Item[] armor = armor();
			for (int piece = 0; piece < armor.length; piece++) {
				player(server).inventory.armorInventory[piece] = new ItemStack(armor[piece]);
			}
		});
		context.waitFor("the armor", client -> client.thePlayer.getCurrentArmor(0) != null && client.thePlayer.getCurrentArmor(3) != null);
		context.runOnClient(client -> {
			List<String> textures = DrawnTextures.of(() -> render(client.getRenderManager(), client.thePlayer));
			check(textures.stream().filter(name -> name.equals("textures/entity/equipment/humanoid/copper.png")).count() == 3
					&& textures.contains("textures/entity/equipment/humanoid_leggings/copper.png"), "the player should wear copper, not " + textures);
		});
		context.runOnServer(server -> player(server).inventory.clear());
	}
}
