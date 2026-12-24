package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;
import static com.urntt.versionextra.gametest.VersionExtraShieldGameTest.craft;

import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.item.ExtraItems;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.AnimalChest;
import net.minecraft.inventory.ContainerHorseInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** Checks netherite: how it is made, how good its tools and armor are, and that fire does nothing to it. */
final class VersionExtraNetheriteGameTest implements ClientGameTest {
	private static final BlockPos LAVA = new BlockPos(6, 4, 6);
	private static final int LAVA_DEPTH = 3;
	private static final int ITEM_TICKS = 200;
	private static final double PRECISION = 1.0E-4;
	private static final int HORSE_ARMOR_SLOT = 1;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runCommand("gamerule naturalRegeneration false");
		checkRecipes(context);
		checkTools(context);
		checkArmor(context);
		checkBlocks(context);
		checkResistance(context);
		checkLava(context);
		checkWear(context);
		checkHorse(context);
		checkLooks(context);
		context.leaveWorld();
	}

	private static void checkRecipes(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			ItemStack debris = new ItemStack(ExtraBlocks.ANCIENT_DEBRIS);
			ItemStack scrap = new ItemStack(ExtraItems.NETHERITE_SCRAP);
			ItemStack gold = new ItemStack(Items.gold_ingot);
			ItemStack ingot = new ItemStack(ExtraItems.NETHERITE_INGOT);
			ItemStack smelted = FurnaceRecipes.instance().getSmeltingResult(debris);
			check(smelted != null && smelted.getItem() == ExtraItems.NETHERITE_SCRAP && FurnaceRecipes.instance().getSmeltingExperience(smelted) == 2.0F,
					"ancient debris should smelt to scrap");
			checkMade(craft(server, gold, scrap, gold, scrap, gold, scrap, gold, scrap), ExtraItems.NETHERITE_INGOT, 1);
			check(craft(server, scrap, scrap, scrap, scrap) == null, "scrap without gold should make nothing");
			checkMade(craft(server, ingot, ingot, ingot, ingot, ingot, ingot, ingot, ingot, ingot), Item.getItemFromBlock(ExtraBlocks.NETHERITE_BLOCK), 1);
			checkMade(craft(server, new ItemStack(ExtraBlocks.NETHERITE_BLOCK)), ExtraItems.NETHERITE_INGOT, 9);
			ItemStack planks = new ItemStack(Blocks.planks, 1, 2);
			ItemStack iron = new ItemStack(Items.iron_ingot);
			ItemStack stick = new ItemStack(Items.stick);
			checkMade(craft(server, iron, iron, null, planks, planks, null, planks, planks), Item.getItemFromBlock(ExtraBlocks.SMITHING_TABLE), 1);
			checkMade(craft(server, stick, new ItemStack(Blocks.stone_slab), stick, planks, null, planks), Item.getItemFromBlock(ExtraBlocks.GRINDSTONE), 1);
			ItemStack diamond = new ItemStack(Items.diamond);
			ItemStack upgrade = new ItemStack(ExtraItems.NETHERITE_UPGRADE);
			checkMade(craft(server, diamond, upgrade, diamond, diamond, new ItemStack(Blocks.netherrack), diamond, diamond, diamond, diamond),
					ExtraItems.NETHERITE_UPGRADE, 2);
		});
	}

	private static void checkMade(final ItemStack made, final Item item, final int count) {
		check(made != null && made.getItem() == item && made.stackSize == count, item.getUnlocalizedName() + " should be made, not " + made);
	}

	private static void checkTools(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			StringBuilder tools = new StringBuilder();
			for (Item item : new Item[] {ExtraItems.NETHERITE_SWORD, ExtraItems.NETHERITE_SHOVEL, ExtraItems.NETHERITE_PICKAXE,
					ExtraItems.NETHERITE_AXE, ExtraItems.NETHERITE_HOE}) {
				ItemStack stack = new ItemStack(item);
				double damage = stack.getAttributeModifiers().get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName()).stream()
						.mapToDouble(modifier -> modifier.getAmount()).sum();
				tools.append(String.format(Locale.ROOT, "%d %.0f %d; ", stack.getMaxDamage(), damage, item.getItemEnchantability(stack)));
				check(item.getIsRepairable(stack, new ItemStack(ExtraItems.NETHERITE_INGOT)) && !item.getIsRepairable(stack, new ItemStack(Items.diamond))
						|| item == ExtraItems.NETHERITE_HOE, "netherite should repair " + item.getUnlocalizedName());
			}
			LOGGER.info("How long netherite tools last, hurt, and take enchantments: {}", tools);
			// A point more than diamond each. Hoes cannot be enchanted in 1.8.9.
			check(tools.toString().equals("2031 8 15; 2031 5 15; 2031 6 15; 2031 7 15; 2031 0 0; "), "the tools are " + tools);
			ItemStack pickaxe = new ItemStack(ExtraItems.NETHERITE_PICKAXE);
			check(pickaxe.getStrVsBlock(Blocks.stone) == 9.0F && new ItemStack(ExtraItems.NETHERITE_AXE).getStrVsBlock(Blocks.log) == 9.0F
					&& new ItemStack(ExtraItems.NETHERITE_SHOVEL).getStrVsBlock(Blocks.dirt) == 9.0F, "the tools should be faster than diamond");
			check(pickaxe.canHarvestBlock(Blocks.obsidian), "a netherite pickaxe should break obsidian");
		});
	}

	private static void checkArmor(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			StringBuilder pieces = new StringBuilder();
			for (Item item : armor()) {
				ItemStack stack = new ItemStack(item);
				pieces.append(stack.getMaxDamage()).append(' ').append(((ItemArmor) item).damageReduceAmount).append("; ");
				check(item.getIsRepairable(stack, new ItemStack(ExtraItems.NETHERITE_INGOT)) && item.getItemEnchantability(stack) == 15,
						"netherite should repair " + item.getUnlocalizedName());
			}
			check(pieces.toString().equals("481 3; 555 6; 592 8; 407 3; "), "the pieces last and protect: " + pieces);
		});
	}

	/** The pieces from the feet up. */
	private static Item[] armor() {
		return new Item[] {ExtraItems.NETHERITE_BOOTS, ExtraItems.NETHERITE_LEGGINGS, ExtraItems.NETHERITE_CHESTPLATE, ExtraItems.NETHERITE_HELMET};
	}

	private static void checkBlocks(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			BlockPos pos = new BlockPos(3, 4, 3);
			EntityPlayerMP player = player(server);
			for (Block block : new Block[] {ExtraBlocks.ANCIENT_DEBRIS, ExtraBlocks.NETHERITE_BLOCK}) {
				world(server).setBlockState(pos, block.getDefaultState());
				check(block.getBlockHardness(world(server), pos) == (block == ExtraBlocks.ANCIENT_DEBRIS ? 30.0F : 50.0F)
						&& Math.abs(block.getExplosionResistance(null) - 1200.0F) < 0.01F, block.getUnlocalizedName() + " should be hard");
				player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.iron_pickaxe));
				check(!block.canHarvestBlock(world(server), pos, player), "an iron pickaxe should not get " + block.getUnlocalizedName());
				player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.diamond_pickaxe));
				check(block.canHarvestBlock(world(server), pos, player), "a diamond pickaxe should");
			}
			check(ExtraBlocks.NETHERITE_BLOCK.isBeaconBase(world(server), pos, pos) && !ExtraBlocks.ANCIENT_DEBRIS.isBeaconBase(world(server), pos, pos),
					"beacons should stand on netherite");
			check(ExtraItems.NETHERITE_INGOT.isBeaconPayment(new ItemStack(ExtraItems.NETHERITE_INGOT)), "and take it");
			world(server).setBlockToAir(pos);
			player.inventory.clear();
		});
	}

	/** Each piece that someone wears takes a tenth off every push. */
	private static void checkResistance(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityZombie zombie = new EntityZombie(world(server));
			zombie.setPosition(4.0, 4.0, 4.0);
			check(resistance(zombie) == 0.0, "a zombie without armor should resist nothing");
			Item[] armor = armor();
			for (int piece = 0; piece < armor.length; piece++) {
				zombie.setCurrentItemOrArmor(piece + 1, new ItemStack(armor[piece]));
				double resistance = resistance(zombie);
				check(Math.abs(resistance - 0.1 * (piece + 1)) < PRECISION, (piece + 1) + " pieces should resist, not " + resistance);
			}
			for (int slot = 1; slot <= armor.length; slot++) {
				zombie.setCurrentItemOrArmor(slot, null);
			}
			zombie.setCurrentItemOrArmor(0, new ItemStack(ExtraItems.NETHERITE_CHESTPLATE));
			check(resistance(zombie) == 0.0, "armor in the hand should not count");
			EntityPlayerMP player = player(server);
			player.inventory.armorInventory[2] = new ItemStack(ExtraItems.NETHERITE_CHESTPLATE);
			player.inventory.armorInventory[1] = new ItemStack(Items.diamond_leggings);
			player.onUpdateEntity();
			double players = player.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue();
			check(Math.abs(players - 0.1) < PRECISION, "a player's chestplate should resist, not " + players);
			player.inventory.clear();
		});
	}

	private static double resistance(final EntityLivingBase entity) {
		entity.onUpdate();
		return entity.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue();
	}

	private static void checkLava(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			World world = world(server);
			for (BlockPos pos : BlockPos.getAllInBox(LAVA.add(-1, 0, -1), LAVA.add(1, LAVA_DEPTH, 1))) {
				boolean isEdge = pos.getX() != LAVA.getX() || pos.getZ() != LAVA.getZ();
				world.setBlockState(pos, isEdge ? Blocks.stone.getDefaultState() : pos.getY() < LAVA.getY() + LAVA_DEPTH
						? Blocks.lava.getDefaultState() : Blocks.air.getDefaultState(), 2);
			}
		});
		String left = context.computeOnServer(server -> {
			World world = world(server);
			StringBuilder places = new StringBuilder();
			for (ItemStack stack : new ItemStack[] {new ItemStack(Items.iron_ingot), new ItemStack(ExtraItems.NETHERITE_INGOT),
					new ItemStack(ExtraItems.NETHERITE_SWORD), new ItemStack(ExtraBlocks.ANCIENT_DEBRIS)}) {
				EntityItem item = new EntityItem(world, LAVA.getX() + 0.5, LAVA.getY() + 0.5, LAVA.getZ() + 0.5, stack);
				item.motionX = 0.0;
				item.motionY = 0.0;
				item.motionZ = 0.0;
				for (int tick = 0; tick < ITEM_TICKS && !item.isDead; tick++) {
					item.onUpdate();
				}
				places.append(item.isDead ? "gone" : String.format(Locale.ROOT, "%.1f%s", item.posY - LAVA.getY(), item.isBurning() ? " burning" : ""))
						.append("; ");
			}
			return places.toString();
		});
		LOGGER.info("What becomes of an iron ingot, a netherite ingot, a sword, and debris in lava three blocks deep: {}", left);
		check(left.matches("gone; (2\\.[789]; ){3}"), "only netherite should last in lava, and rise to its surface, but it is " + left);
		context.runOnServer(server -> {
			EntityItem item = new EntityItem(world(server), 0.5, 10.0, 0.5, new ItemStack(ExtraItems.NETHERITE_SCRAP));
			check(!item.attackEntityFrom(DamageSource.inFire, 100.0F) && !item.isDead, "fire should not destroy scrap");
			check(item.attackEntityFrom(DamageSource.cactus, 100.0F) || item.isDead, "but a cactus should");
			for (BlockPos pos : BlockPos.getAllInBox(LAVA.add(-1, 0, -1), LAVA.add(1, LAVA_DEPTH, 1))) {
				world(server).setBlockState(pos, Blocks.air.getDefaultState(), 2);
			}
		});
	}

	/** Fire wears out iron armor, but not that of netherite. Everything else does. */
	private static void checkWear(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			StringBuilder worn = new StringBuilder();
			for (DamageSource source : new DamageSource[] {DamageSource.lava, DamageSource.cactus}) {
				player.inventory.armorInventory[3] = new ItemStack(ExtraItems.NETHERITE_HELMET);
				player.inventory.armorInventory[0] = new ItemStack(Items.iron_boots);
				player.setHealth(player.getMaxHealth());
				player.hurtResistantTime = 0;
				player.attackEntityFrom(source, 8.0F);
				worn.append(player.inventory.armorInventory[3].getItemDamage()).append(' ')
						.append(player.inventory.armorInventory[0].getItemDamage()).append("; ");
			}
			player.inventory.clear();
			player.setHealth(player.getMaxHealth());
			check(worn.toString().equals("0 1; 1 1; "), "lava and a cactus wear a netherite helmet and iron boots: " + worn);
		});
	}

	private static void checkHorse(final ClientGameTestContext context) {
		int id = context.computeOnServer(server -> {
			EntityHorse horse = new EntityHorse(world(server));
			horse.setPosition(0.5, 4.0, 3.5);
			horse.setHorseType(0);
			horse.setHorseVariant(0);
			horse.setGrowingAge(0);
			world(server).spawnEntityInWorld(horse);
			EntityPlayerMP player = player(server);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(ExtraItems.NETHERITE_HORSE_ARMOR));
			check(horse.interact(player) && !(player.openContainer instanceof ContainerHorseInventory), "a wild horse should not take the armor");
			horse.setTamedBy(player);
			check(horse.interact(player) && player.openContainer instanceof ContainerHorseInventory, "a tame horse should open its window for the armor");
			check(player.openContainer.getSlot(HORSE_ARMOR_SLOT).isItemValid(new ItemStack(ExtraItems.NETHERITE_HORSE_ARMOR)), "where the armor fits");
			check(horse.getTotalArmorValue() == 0, "a horse without armor");
			player.openContainer.getSlot(HORSE_ARMOR_SLOT).putStack(new ItemStack(ExtraItems.NETHERITE_HORSE_ARMOR));
			horse.onUpdate();
			check(horse.getTotalArmorValue() == 19, "the armor should protect with 19 points, not " + horse.getTotalArmorValue());
			check(Math.abs(horse.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue() - 0.1) < PRECISION, "and resist");
			AnimalChest chest = (AnimalChest) Internals.get(horse, EntityHorse.class, "horseChest");
			check(chest.getStackInSlot(HORSE_ARMOR_SLOT).getItem() == ExtraItems.NETHERITE_HORSE_ARMOR, "the armor should be in the horse's inventory");
			player.closeScreen();
			player.inventory.clear();
			horse.tasks.taskEntries.clear();
			return horse.getEntityId();
		});
		TestWorld.waitForAnswer(context, 5);
		context.waitFor("the horse's armor", client -> client.theWorld.getEntityByID(id) != null
				&& ((EntityHorse) client.theWorld.getEntityByID(id)).getTotalArmorValue() == 19);
		context.setScreen(() -> null);
		context.waitForFrames(3);
		context.takeScreenshot("version-extra-netherite-horse");
		context.runOnClient(client -> {
			EntityHorse horse = (EntityHorse) client.theWorld.getEntityByID(id);
			ResourceLocation armor = new ResourceLocation(horse.getVariantTexturePaths()[2]);
			check(armor.getResourcePath().equals("textures/entity/horse/armor/horse_armor_netherite.png"), "the horse should look armored, not " + armor);
			try {
				check(TextureUtil.readImageData(client.getResourceManager(), armor).length > 0, "the texture should exist");
			} catch (IOException e) {
				throw new AssertionError(e);
			}
			render(client.getRenderManager(), horse);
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
			check(textures.stream().filter(name -> name.equals("textures/entity/equipment/humanoid/netherite.png")).count() == 3
					&& textures.contains("textures/entity/equipment/humanoid_leggings/netherite.png"), "the player should wear netherite, not " + textures);
			for (Item item : new Item[] {ExtraItems.NETHERITE_SWORD, ExtraItems.NETHERITE_HOE, Item.getItemFromBlock(ExtraBlocks.GRINDSTONE),
					Item.getItemFromBlock(ExtraBlocks.ANCIENT_DEBRIS), ExtraItems.NETHERITE_UPGRADE, ExtraItems.DRAGON_BREATH}) {
				check(client.getRenderItem().getItemModelMesher().getItemModel(new ItemStack(item))
						!= client.getRenderItem().getItemModelMesher().getModelManager().getMissingModel(), item.getUnlocalizedName() + " should have a model");
			}
		});
		context.runOnServer(server -> player(server).inventory.clear());
	}
}
