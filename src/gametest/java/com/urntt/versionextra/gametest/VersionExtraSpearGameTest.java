package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.client.item.FrameTime;
import com.urntt.versionextra.client.spear.SpearJolts;
import com.urntt.versionextra.enchantment.ExtraEnchantment;
import com.urntt.versionextra.glide.Gliding;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.mixin.entity.EntityAccessor;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.smithing.SmithingRecipes;
import com.urntt.versionextra.spear.Momentum;
import com.urntt.versionextra.spear.Recovery;
import com.urntt.versionextra.spear.SpearKind;
import com.urntt.versionextra.spear.Stab;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.FoodStats;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldSettings.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.util.vector.Matrix4f;

/** Checks spears: whom they stab, what they do to them while their holder moves, how Lunge throws the holder, and how they look. */
final class VersionExtraSpearGameTest implements ClientGameTest {
	private static final double HEALTH = 1000.0;
	private static final double EYES = GROUND + 1.62;
	private static final int ALL_TICKS = 72000;
	private static final float SCALE = 0.0625F;
	private static final double PRECISION = 1.0E-3;
	/** The middle of the shape and of one side of it, at the point of the spear, and its other end. */
	private static final double[][] POINTS = {{-0.5, 0.5, 0.0}, {0.5, -0.5, 0.0}, {-0.5, 0.5, 0.5}};
	/** Where these are, worked out with the formulas of 26.4.1: after how much of a stab or how many ticks, and three points. */
	private static final float[][] OWN_STABS = {
			{0.00F, 0.1956F, 1.0721F, -0.1589F, 0.1956F, -0.8221F, 0.1751F, 0.5356F, 1.0721F, -0.1589F},
			{0.03F, 0.2611F, 0.5842F, -0.4541F, 0.2611F, -0.4965F, 1.1370F, 0.6011F, 0.5842F, -0.4541F},
			{0.15F, 0.1867F, 0.3982F, -1.0265F, 0.1867F, 0.0642F, 0.8676F, 0.5267F, 0.3982F, -1.0265F},
			{0.30F, 0.1956F, 0.3773F, -0.9762F, 0.1956F, 0.0433F, 0.9179F, 0.5356F, 0.3773F, -0.9762F},
			{0.70F, 0.1956F, 0.8213F, -0.6426F, 0.1956F, -0.5387F, 0.7174F, 0.5356F, 0.8213F, -0.6426F},
			{0.90F, 0.1956F, 1.0707F, -0.1641F, 0.1956F, -0.8213F, 0.1813F, 0.5356F, 1.0707F, -0.1641F}
	};
	private static final float[][] OWN_USES = {
			{4.0F, 0.2456F, 1.0538F, -0.0768F, 0.2456F, -0.8547F, 0.1622F, 0.5856F, 1.0538F, -0.0768F},
			{9.0F, 0.1036F, 0.3718F, -0.8862F, 0.4376F, -0.2299F, 0.9098F, 0.1036F, 0.0494F, -0.9942F},
			{12.0F, 0.0911F, 0.4695F, -0.9003F, 0.4251F, -0.3310F, 0.8164F, 0.0911F, 0.1613F, -1.0440F},
			{55.0F, 0.1296F, 0.3664F, -0.9507F, 0.3146F, -0.1971F, 0.8789F, 0.4126F, 0.1963F, -1.0317F},
			{62.0F, 0.2164F, 0.3730F, -0.9407F, 0.1933F, -0.0974F, 0.9241F, 0.5556F, 0.3944F, -0.9311F},
			{120.0F, 0.2138F, 0.3696F, -0.9382F, 0.1936F, -0.1288F, 0.9194F, 0.5532F, 0.3882F, -0.9295F},
			{150.0F, 0.1851F, -0.2271F, -0.9343F, 0.1967F, 0.4313F, 0.8728F, 0.5248F, -0.2388F, -0.9322F},
			{232.0F, 0.2166F, -0.2184F, -0.9154F, 0.1933F, 0.4658F, 0.8820F, 0.5558F, -0.1952F, -0.9198F},
			{240.0F, 0.1956F, 1.0721F, -0.1589F, 0.1956F, -0.8221F, 0.1751F, 0.5356F, 1.0721F, -0.1589F}
	};
	private static final float[] OWN_JOLT = {0.0911F, 0.3088F, -0.5557F, 0.4251F, -0.4917F, 1.1610F, 0.0911F, 0.0006F, -0.6994F};
	private static final float[][] STABS = {
			{0.00F, 0.0000F, 1.3271F, 0.1250F, 0.0000F, -1.0771F, 0.1250F, -0.4250F, 1.3271F, 0.1250F},
			{0.03F, 0.0000F, 1.3271F, 0.1250F, 0.0000F, -1.0771F, 0.1250F, -0.4250F, 1.3271F, 0.1250F},
			{0.15F, 0.0000F, 1.2628F, -0.7126F, 0.0000F, -0.7955F, 0.5297F, -0.4250F, 1.2628F, -0.7126F},
			{0.30F, 0.0000F, 0.5016F, -1.5966F, 0.0000F, -0.3207F, 0.6626F, -0.4250F, 0.5016F, -1.5966F},
			{0.70F, 0.0000F, 1.2201F, -0.8169F, 0.0000F, -0.7493F, 0.5621F, -0.4250F, 1.2201F, -0.8169F},
			{0.90F, 0.0000F, 1.3289F, 0.1163F, 0.0000F, -1.0752F, 0.1307F, -0.4250F, 1.3289F, 0.1163F}
	};
	private static final float[][] USES = {
			{4.0F, 0.0000F, 1.2160F, -0.3792F, 0.0000F, -0.9915F, 0.5731F, -0.3681F, 1.3002F, -0.1841F},
			{9.0F, 0.0000F, 0.7956F, -1.0220F, 0.0000F, -0.6679F, 0.8853F, -0.1626F, 1.1072F, -0.7830F},
			{12.0F, 0.0000F, 0.4333F, -1.5314F, 0.0000F, -0.3889F, 0.7278F, 0.0000F, 0.8327F, -1.3861F},
			{55.0F, 0.0000F, 0.4333F, -1.5314F, 0.0000F, -0.3889F, 0.7278F, -0.3624F, 0.6420F, -1.4555F},
			{62.0F, 0.0000F, 0.4333F, -1.5314F, 0.0000F, -0.3889F, 0.7278F, -0.4250F, 0.4333F, -1.5314F},
			{120.0F, 0.0000F, 0.4333F, -1.5314F, 0.0000F, -0.3889F, 0.7278F, -0.4250F, 0.4333F, -1.5314F},
			{150.0F, 0.0000F, 0.4333F, -1.5314F, 0.0000F, -0.3889F, 0.7278F, -0.4250F, 0.4333F, -1.5314F},
			{232.0F, 0.0000F, 0.4333F, -1.5314F, 0.0000F, -0.3889F, 0.7278F, -0.4250F, 0.4333F, -1.5314F},
			{240.0F, 0.0000F, 1.3271F, 0.1250F, 0.0000F, -1.0771F, 0.1250F, -0.4250F, 1.3271F, 0.1250F}
	};
	private static final float[] JOLT = {0.0000F, 0.2812F, -1.1512F, 0.0000F, -0.5410F, 1.1080F, 0.0000F, 0.6806F, -1.0059F};
	/** How the arm turns with the head at 0.25 down and 0.5 to the side. */
	private static final float[][] ARM_USES = {
			{0.00F, -0.5208F, 0.4000F, 0.1000F},
			{4.0F, -0.9862F, 0.4000F, 0.1000F},
			{9.0F, -0.7826F, 0.4000F, 0.1000F},
			{12.0F, -1.0444F, 0.4000F, 0.1000F},
			{55.0F, -1.0655F, 0.4306F, 0.1176F},
			{62.0F, -1.0029F, 0.3395F, 0.0654F},
			{120.0F, -1.0081F, 0.4000F, 0.0698F},
			{150.0F, -0.7160F, 0.4000F, 0.1175F},
			{232.0F, -0.6535F, 0.3395F, 0.0651F},
			{240.0F, -0.5208F, 0.4000F, 0.1000F}
	};
	private static final float[][] ARM_STABS = {
			{0.03F, 0.5073F, 0.4000F, 0.1000F},
			{0.15F, 0.1192F, 0.4000F, 0.1000F},
			{0.30F, -1.0444F, 0.4000F, 0.1000F},
			{0.70F, -0.7826F, 0.4000F, 0.1000F},
			{0.90F, -0.5234F, 0.4000F, 0.1000F}
	};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraSpearGameTest::checkKinds);
		context.runOnServer(VersionExtraSpearGameTest::checkMaking);
		context.runOnServer(VersionExtraSpearGameTest::checkEnchantments);
		context.runOnServer(VersionExtraSpearGameTest::checkRecovery);
		context.runOnServer(VersionExtraSpearGameTest::checkReach);
		context.runOnServer(VersionExtraSpearGameTest::checkStabs);
		context.runOnServer(VersionExtraSpearGameTest::checkEffects);
		context.runOnServer(VersionExtraSpearGameTest::checkRefusals);
		context.runOnServer(VersionExtraSpearGameTest::checkStages);
		context.runOnServer(VersionExtraSpearGameTest::checkSpeeds);
		context.runOnServer(VersionExtraSpearGameTest::checkAgain);
		context.runOnServer(VersionExtraSpearGameTest::checkLunge);
		checkClicks(context);
		checkBlocks(context);
		checkRun(context);
		checkLungeOnClient(context);
		checkOthers(context);
		checkLooks(context);
		context.leaveWorld();
	}

	private static ItemStack spear(final SpearKind kind, final Object... enchantments) {
		ItemStack spear = new ItemStack(ExtraItems.spear(kind));
		for (int index = 0; index < enchantments.length; index += 2) {
			spear.addEnchantment((Enchantment) enchantments[index], (int) enchantments[index + 1]);
		}
		return spear;
	}

	private static <T extends EntityLiving> T put(final T mob, final double x, final double y, final double z) {
		mob.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
		mob.lastTickPosX = x;
		mob.lastTickPosY = y;
		mob.lastTickPosZ = z;
		mob.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.0);
		mob.setHealth((float) HEALTH);
		mob.worldObj.spawnEntityInWorld(mob);
		return mob;
	}

	/** A pig that the player's eyes look at the middle of, {@code z} blocks ahead of them. */
	private static EntityPig pig(final EntityPlayerMP player, final double x, final double z) {
		return put(new EntityPig(player.worldObj), 0.5 + x, EYES - 0.45, 0.5 + z);
	}

	private static double hurt(final EntityLivingBase entity) {
		return Math.round((entity.getMaxHealth() - entity.getHealth()) * 100.0F) / 100.0;
	}

	private static void look(final EntityPlayerMP player, final float yaw, final float pitch) {
		player.setPositionAndRotation(0.5, GROUND, 0.5, yaw, pitch);
	}

	/** Lets {@code ticks} of the player pass for their spear. */
	private static void recover(final EntityPlayerMP player, final int ticks) {
		Recovery.Clock clock = new Recovery.Clock();
		for (int tick = 0; tick < ticks; tick++) {
			clock.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
		}
	}

	private static void hold(final EntityPlayerMP player, final ItemStack spear) {
		player.inventory.setInventorySlotContents(player.inventory.currentItem, spear);
	}

	/** Lets {@code player} stab with {@code spear}, {@code ticks} after the last time. */
	private static void stab(final EntityPlayerMP player, final ItemStack spear, final int ticks) {
		hold(player, null);
		recover(player, 1);
		hold(player, spear);
		// The first one only notices that this is another item.
		recover(player, ticks + 1);
		player.getAttributeMap().applyAttributeModifiers(spear.getAttributeModifiers());
		Stab.attack(player);
		player.getAttributeMap().removeAttributeModifiers(spear.getAttributeModifiers());
	}

	private static void stab(final EntityPlayerMP player, final ItemStack spear) {
		stab(player, spear, 40);
	}

	private static void move(final EntityPlayerMP player, final double speed) {
		Internals.set(player.playerNetServerHandler, NetHandlerPlayServer.class, "versionextra$motion", new Vec3(0.0, 0.0, speed));
	}

	/** A cart at eye level that stands still, or moves ahead at {@code speed} blocks a second. */
	private static EntityMinecartEmpty cart(final EntityPlayerMP player, final double z, final double speed) {
		EntityMinecartEmpty cart = new EntityMinecartEmpty(player.worldObj, 0.5, EYES - 0.9, z);
		cart.lastTickPosX = cart.posX;
		cart.lastTickPosY = cart.posY;
		cart.lastTickPosZ = cart.posZ - speed / 20.0;
		return cart;
	}

	/** Has {@code player} hold out {@code spear}, and does what happens after {@code used} ticks. */
	private static void charge(final EntityPlayerMP player, final ItemStack spear, final int used) {
		hold(player, spear);
		spear.useItemRightClick(player.worldObj, player);
		check(player.getItemInUse() == spear && spear.getMaxItemUseDuration() == ALL_TICKS, "it should be in use");
		player.clearItemInUse();
		spear.getItem().onUsingTick(spear, player, ALL_TICKS - used);
	}

	private static float needed(final EntityPlayerMP player, final SpearKind kind) {
		return (float) Internals.call(Internals.method(Recovery.class, "needed", EntityPlayer.class, SpearKind.class), null, player, kind);
	}

	private static void checkKinds(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		StringBuilder found = new StringBuilder();
		for (SpearKind kind : SpearKind.values()) {
			ItemStack spear = spear(kind);
			double damage = spear.getAttributeModifiers().values().iterator().next().getAmount();
			int ticks = 0;
			while (ticks / needed(player, kind) < 1.0F) {
				ticks++;
			}
			found.append(kind.item()).append(' ').append(damage).append(' ').append(spear.getMaxDamage()).append(' ').append(spear.getItem().getItemEnchantability())
					.append(' ').append(spear.getMaxStackSize()).append(' ').append(kind.swingTicks()).append(' ').append(ticks).append("; ");
		}
		LOGGER.info("Damage, uses, enchantability, how many are in a slot, and for how long each spear stabs and recovers: {}", found);
		check(found.toString().equals("wooden_spear 0.0 59 15 1 13 13; stone_spear 1.0 131 5 1 15 15; copper_spear 1.0 190 13 1 17 18; "
				+ "iron_spear 2.0 250 14 1 19 19; golden_spear 0.0 32 22 1 19 19; diamond_spear 3.0 1561 10 1 21 21; netherite_spear 4.0 2031 15 1 23 23; "),
				"the spears should not be like " + found);
		player.addPotionEffect(new PotionEffect(Potion.digSpeed.id, 100, 1));
		double hasty = needed(player, SpearKind.IRON);
		player.removePotionEffect(Potion.digSpeed.id);
		player.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, 100, 0));
		double tired = needed(player, SpearKind.IRON);
		player.removePotionEffect(Potion.digSlowdown.id);
		check(Math.abs(hasty - 19.0 / 1.2) < 1.0E-3 && Math.abs(tired - 19.0 / 0.9) < 1.0E-3, "effects should change it, but not to " + hasty + " and " + tired);
	}

	private static void checkMaking(final MinecraftServer server) {
		ItemStack stick = new ItemStack(Items.stick);
		ItemStack[] materials = {new ItemStack(Blocks.planks, 1, 3), new ItemStack(Blocks.cobblestone), new ItemStack(ExtraItems.COPPER_INGOT),
				new ItemStack(Items.iron_ingot), new ItemStack(Items.gold_ingot), new ItemStack(Items.diamond)};
		for (int index = 0; index < materials.length; index++) {
			ItemStack material = materials[index];
			Item spear = ExtraItems.spear(SpearKind.values()[index]);
			Crafting.checkMade(Crafting.craft(server, null, null, material, null, stick, null, stick, null, null), spear, 1);
			ItemStack straight = Crafting.craft(server, null, material, null, null, stick, null, null, stick, null);
			check(straight == null || straight.getItem() != spear, "it should not be made upright");
			check(spear.getIsRepairable(new ItemStack(spear), material) && !spear.getIsRepairable(new ItemStack(spear), stick), "its material should repair it");
		}
		ItemStack diamond = spear(SpearKind.DIAMOND, Enchantment.sharpness, 3);
		diamond.setItemDamage(7);
		ItemStack upgraded = (ItemStack) Internals.call(Internals.method(SmithingRecipes.class, "result", ItemStack.class, ItemStack.class, ItemStack.class), null,
				new ItemStack(ExtraItems.NETHERITE_UPGRADE), diamond, new ItemStack(ExtraItems.NETHERITE_INGOT));
		check(upgraded != null && upgraded.getItem() == ExtraItems.spear(SpearKind.NETHERITE) && upgraded.getItemDamage() == 7
				&& EnchantmentHelper.getEnchantmentLevel(Enchantment.sharpness.effectId, upgraded) == 3, "a smithing table should turn it into " + upgraded);
		check(Netherite.isFireproof(upgraded) && !Netherite.isFireproof(diamond), "only that of netherite should survive fire");
		Crafting.checkSmelted(spear(SpearKind.COPPER), ExtraItems.COPPER_NUGGET, 0.1F);
		String fuel = TileEntityFurnace.getItemBurnTime(spear(SpearKind.WOODEN)) + " " + TileEntityFurnace.getItemBurnTime(spear(SpearKind.STONE)) + " "
				+ TileEntityFurnace.getItemBurnTime(new ItemStack(ExtraItems.CROSSBOW));
		check(fuel.equals("200 0 300"), "a wooden and a stone spear and a crossbow should not burn for " + fuel);
	}

	private static void checkEnchantments(final MinecraftServer server) {
		TreeSet<String> found = new TreeSet<>();
		for (int round = 0; round < 6000; round++) {
			List<EnchantmentData> list = EnchantmentHelper.buildEnchantmentList(world(server).rand, spear(SpearKind.GOLDEN), 1 + round % 30);
			if (list != null) {
				list.forEach(data -> found.add(data.enchantmentobj.getName().replaceAll(".*[.:]", "")));
			}
		}
		LOGGER.info("What enchanting tables offer for spears: {}", found);
		check(found.containsAll(Arrays.asList("all", "undead", "arthropods", "knockback", "fire", "lootBonus", "durability", "lunge"))
				&& found.stream().allMatch(name -> name.matches("all|undead|arthropods|knockback|fire|lootBonus|durability|lunge|mending|vanishing_curse")),
				"it should not offer " + found);
		ExtraEnchantment lunge = ExtraEnchantment.LUNGE;
		String numbers = lunge.getWeight() + " " + lunge.getMaxLevel() + " " + lunge.getMinEnchantability(1) + " " + lunge.getMinEnchantability(3) + " "
				+ lunge.getMaxEnchantability(1) + " " + lunge.getMaxEnchantability(3);
		check(numbers.equals("5 3 5 21 25 41"), "the levels and costs of Lunge should not be " + numbers);
		check(!lunge.canApply(new ItemStack(Items.diamond_sword)) && lunge.canApply(spear(SpearKind.IRON)), "only spears should take it");
	}

	/** A spear stabs only once it has recovered, and up to 5 ticks earlier with less strength, as the server may be late. */
	private static void checkRecovery(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		StringBuilder found = new StringBuilder();
		for (int ticks : new int[] {13, 14, 17, 18, 19}) {
			EntityPig pig = pig(player, 0.0, 3.0);
			stab(player, spear(SpearKind.IRON), ticks);
			found.append(hurt(pig)).append(' ');
			pig.setDead();
		}
		LOGGER.info("What an iron spear does 13, 14, 17, 18, and 19 ticks after the last stab: {}", found);
		// 3 * (0.2 + 0.8 * ((ticks + 0.5) / 19)^2)
		check(found.toString().equals("0.0 2.0 2.64 2.88 3.0 "), "it should not hurt by " + found);
		EntityPig pig = pig(player, 0.0, 3.0);
		ItemStack spear = spear(SpearKind.IRON);
		stab(player, spear);
		pig.hurtResistantTime = 0;
		Stab.attack(player);
		check(hurt(pig) == 3.0, "it should not stab again at once");
		pig.setDead();
		hold(player, null);
	}

	/** Everyone from 2 to 4.5 blocks away in a line that is a quarter of a block thick, up to the next block. */
	private static void checkReach(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		StringBuilder found = new StringBuilder();
		for (double[] place : new double[][] {{0.0, 1.5}, {0.0, 1.6}, {0.0, 5.05}, {0.0, 5.1}, {0.57, 3.0}, {0.58, 3.0}, {0.0, 7.05}, {0.0, 7.1}}) {
			for (GameType mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
				player.theItemInWorldManager.setGameType(mode);
				EntityPig pig = pig(player, place[0], place[1]);
				stab(player, spear(SpearKind.IRON));
				found.append(hurt(pig) > 0.0 ? '1' : '0');
				pig.setDead();
			}
			found.append(' ');
		}
		player.theItemInWorldManager.setGameType(GameType.SURVIVAL);
		LOGGER.info("Which places a spear reaches in survival and creative mode: {}", found);
		check(found.toString().equals("00 11 11 01 11 00 01 00 "), "it should not reach " + found);

		List<EntityPig> row = Arrays.asList(pig(player, 0.0, 2.2), pig(player, 0.1, 3.4), pig(player, -0.1, 4.6));
		ItemStack worn = spear(SpearKind.IRON);
		stab(player, worn);
		check(row.stream().allMatch(pig -> hurt(pig) == 3.0) && worn.getItemDamage() == 3, "it should hurt everyone in the line, and wear off for each");
		reset(row);
		BlockPos wall = new BlockPos(0, (int) EYES, 4);
		world(server).setBlockState(wall, Blocks.stone.getDefaultState());
		stab(player, spear(SpearKind.IRON));
		String behind = row.stream().map(pig -> hurt(pig) > 0.0 ? "1" : "0").collect(Collectors.joining());
		world(server).setBlockToAir(wall);
		reset(row);
		wall = wall.north(2);
		world(server).setBlockState(wall, Blocks.stone.getDefaultState());
		stab(player, spear(SpearKind.IRON));
		String near = row.stream().map(pig -> hurt(pig) > 0.0 ? "1" : "0").collect(Collectors.joining());
		world(server).setBlockToAir(wall);
		check(behind.equals("110") && near.equals("000"), "a wall behind two pigs and one before the point of the spear should not leave " + behind + " and " + near);
		row.forEach(Entity::setDead);

		// Beside an open trapdoor, whose near side is closer to the line than the pig behind it.
		found.setLength(0);
		player.setPositionAndRotation(0.7, GROUND, 0.5, 0.0F, 0.0F);
		for (boolean isShut : new boolean[] {false, true}) {
			for (int z = 1; z < 5; z++) {
				world(server).setBlockState(new BlockPos(0, (int) EYES, z), !isShut ? Blocks.air.getDefaultState() : Blocks.trapdoor.getDefaultState()
						.withProperty(BlockTrapDoor.OPEN, true).withProperty(BlockTrapDoor.FACING, EnumFacing.WEST), 2);
			}
			EntityPig pig = pig(player, 0.765, 3.0);
			stab(player, spear(SpearKind.IRON));
			found.append(hurt(pig) > 0.0).append(' ');
			pig.setDead();
		}
		for (int z = 1; z < 5; z++) {
			world(server).setBlockState(new BlockPos(0, (int) EYES, z), Blocks.air.getDefaultState(), 2);
		}
		check(found.toString().equals("true false "), "only without a trapdoor in between, it should reach a bit to the side, not " + found);

		look(player, 0.0F, 0.0F);
		found.setLength(0);
		for (double speed : new double[] {-1.0, 1.0}) {
			move(player, speed);
			EntityPig pig = pig(player, 0.0, 6.0);
			stab(player, spear(SpearKind.IRON));
			found.append(hurt(pig) > 0.0).append(' ');
			pig.setDead();
		}
		move(player, 0.0);
		check(found.toString().equals("false true "), "running ahead should make it reach further, not " + found);
		hold(player, null);
	}

	private static void reset(final List<EntityPig> pigs) {
		pigs.forEach(pig -> {
			pig.setHealth((float) HEALTH);
			pig.hurtResistantTime = 0;
			pig.motionX = 0.0;
			pig.motionY = 0.0;
			pig.motionZ = 0.0;
		});
	}

	private static String motion(final Entity entity) {
		return String.format(Locale.ROOT, "%.2f %.2f %.2f", entity.motionX + 0.0, entity.motionY + 0.0, entity.motionZ + 0.0).replace("-0.00", "0.00");
	}

	/** What each kind does, also with enchantments. The push is that of 1.8.9's attacks, but in the direction of the look. */
	private static void checkStabs(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		StringBuilder found = new StringBuilder();
		for (SpearKind kind : SpearKind.values()) {
			EntityPig pig = pig(player, 0.3, 3.0);
			stab(player, spear(kind));
			found.append(hurt(pig)).append(' ');
			check(motion(pig).equals("0.00 0.40 0.40"), "it should push ahead, not by " + motion(pig));
			check(pig.getAITarget() == player && player.getLastAttacker() == pig, "the pig should know who it was");
			pig.setDead();
		}
		LOGGER.info("What a stab with each spear does: {}", found);
		check(found.toString().equals("1.0 2.0 2.0 3.0 1.0 4.0 5.0 "), "they should not hurt by " + found);

		found.setLength(0);
		player.setSprinting(true);
		player.fallDistance = 2.0F;
		boolean wasOnGround = player.onGround;
		player.onGround = false;
		EntityPig pig = pig(player, 0.0, 3.0);
		ItemStack strong = spear(SpearKind.IRON, Enchantment.sharpness, 5, Enchantment.knockback, 2, Enchantment.fireAspect, 1);
		stab(player, strong);
		found.append(hurt(pig)).append(' ').append(motion(pig)).append(' ').append(pig.isBurning()).append(' ').append(player.isSprinting());
		player.fallDistance = 0.0F;
		player.onGround = wasOnGround;
		LOGGER.info("What a falling and sprinting player does with Sharpness V, Knockback II, and Fire Aspect: {}", found);
		// Neither a critical hit nor a further push for sprinting.
		check(found.toString().equals("9.25 0.00 0.50 1.40 true false"), "it should not do " + found);
		pig.setDead();
		hold(player, null);
	}

	private static float exhaustion(final EntityPlayerMP player) {
		return (float) Internals.get(player.getFoodStats(), FoodStats.class, "foodExhaustionLevel");
	}

	private static void checkEffects(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		float before = exhaustion(player);
		EntityPig ridden = pig(player, 0.0, 3.0);
		EntityZombie rider = put(new EntityZombie(world(server)), 0.5, EYES, 3.5);
		rider.mountEntity(ridden);
		rider.setPosition(0.5, EYES - 0.5, 3.5);
		stab(player, spear(SpearKind.IRON));
		check(hurt(rider) > 0.0 && hurt(ridden) == 3.0 && rider.ridingEntity == ridden, "a stab should not throw anyone off");
		check(Math.abs(exhaustion(player) - before - 0.2F) < 1.0E-4, "it should cost a bit of hunger for each, not " + (exhaustion(player) - before));
		rider.setDead();
		ridden.setDead();

		List<EntityPig> row = Arrays.asList(pig(player, 0.0, 2.2), pig(player, 0.0, 3.4));
		ItemStack last = spear(SpearKind.IRON);
		last.setItemDamage(250);
		stab(player, last);
		check(player.getHeldItem() == null && row.stream().filter(pig -> hurt(pig) > 0.0).count() == 1, "it should break at the first one");
		row.forEach(Entity::setDead);

		EntityLargeFireball fireball = new EntityLargeFireball(world(server));
		fireball.setLocationAndAngles(0.5, EYES - 0.5, 3.5, 0.0F, 0.0F);
		fireball.motionZ = -0.5;
		world(server).spawnEntityInWorld(fireball);
		stab(player, spear(SpearKind.WOODEN));
		check(fireball.motionZ > 0.9 && fireball.shootingEntity == player, "it should throw a fireball back, not at " + motion(fireball));
		fireball.setDead();

		EntityZombie prickly = put(new EntityZombie(world(server)), 0.5, GROUND, 3.5);
		ItemStack thorns = new ItemStack(Items.diamond_chestplate);
		// The chance is 15 % for each level, for 1 to 4 damage.
		thorns.addEnchantment(Enchantment.thorns, 10);
		prickly.setCurrentItemOrArmor(3, thorns);
		player.hurtResistantTime = 0;
		float health = player.getHealth();
		stab(player, spear(SpearKind.IRON));
		check(player.getHealth() < health, "thorns should hurt back");
		player.setHealth(player.getMaxHealth());
		prickly.setDead();
		hold(player, null);
	}

	/** Lets someone forbid every attack. */
	public static final class Forbidding {
		@SubscribeEvent
		public void onAttack(final AttackEntityEvent event) {
			event.setCanceled(true);
		}
	}

	private static void checkRefusals(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		EntityPig pig = pig(player, 0.0, 3.0);
		Forbidding forbidding = new Forbidding();
		MinecraftForge.EVENT_BUS.register(forbidding);
		stab(player, spear(SpearKind.IRON));
		MinecraftForge.EVENT_BUS.unregister(forbidding);
		check(hurt(pig) == 0.0 && pig.motionZ == 0.0, "other mods should be able to forbid it");
		player.theItemInWorldManager.setGameType(GameType.SPECTATOR);
		stab(player, spear(SpearKind.IRON));
		player.theItemInWorldManager.setGameType(GameType.SURVIVAL);
		check(hurt(pig) == 0.0, "spectators should not stab");
		stab(player, new ItemStack(Items.diamond_sword));
		check(hurt(pig) == 0.0, "a sword should not stab");
		ItemStack spear = spear(SpearKind.IRON);
		hold(player, spear);
		player.attackTargetEntityWithCurrentItem(pig);
		check(hurt(pig) == 0.0, "nobody should attack with a spear as with other weapons");
		player.mountEntity(pig);
		player.setPosition(0.5, GROUND, 0.5);
		stab(player, spear);
		player.mountEntity(null);
		check(hurt(pig) == 0.0, "a rider should not hit what they ride");
		look(player, 0.0F, 0.0F);
		pig.setDead();
		hold(player, null);
	}

	/** In which ticks each spear unseats, pushes, and hurts at 20 blocks a second, and by how much. */
	private static void checkStages(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		move(player, 1.0);
		StringBuilder found = new StringBuilder();
		for (SpearKind kind : SpearKind.values()) {
			int[] first = {-1, -1, -1};
			int[] last = new int[3];
			double damage = 0.0;
			EntityMinecartEmpty cart = cart(player, 3.5, 0.0);
			// Clients could hardly draw a pig for each tick.
			EntityPig pig = pig(player, 0.0, 3.0);
			for (int used = 0; used < 330; used++) {
				pig.setHealth((float) HEALTH);
				pig.hurtResistantTime = 0;
				pig.motionZ = 0.0;
				pig.ridingEntity = cart;
				charge(player, spear(kind), used);
				boolean[] done = {pig.ridingEntity == null, pig.motionZ > 0.0, hurt(pig) > 0.0};
				for (int part = 0; part < done.length; part++) {
					if (done[part]) {
						first[part] = first[part] < 0 ? used : first[part];
						last[part] = used;
					}
				}
				damage = Math.max(damage, hurt(pig));
			}
			pig.ridingEntity = null;
			pig.setDead();
			found.append(kind.item()).append(' ').append(first[0]).append(' ').append(first[1]).append(' ').append(first[2]).append(' ').append(last[0]).append(' ')
					.append(last[1]).append(' ').append(last[2]).append(' ').append(damage).append("; ");
		}
		LOGGER.info("From and up to which tick each spear unseats, pushes, and hurts, and by how much: {}", found);
		check(found.toString().equals("wooden_spear 15 15 15 115 215 315 14.0; stone_spear 14 14 14 104 194 289 17.0; copper_spear 13 13 13 93 178 263 17.0; "
				+ "iron_spear 12 12 12 62 147 237 19.0; golden_spear 14 14 14 84 184 289 14.0; diamond_spear 10 10 10 70 140 210 22.0; "
				+ "netherite_spear 8 8 8 58 118 183 25.0; "), "that should not be " + found);
		move(player, 0.0);
		hold(player, null);
	}

	/** How fast an iron spear has to be for each, and that its victims can run away from being hurt. */
	private static void checkSpeeds(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		StringBuilder found = new StringBuilder();
		for (double[] speeds : new double[][] {{4.5, 0.0}, {4.7, 0.0}, {5.0, 0.0}, {5.2, 0.0}, {10.9, 0.0}, {11.1, 0.0}, {12.0, 6.0}, {12.0, 10.0}, {0.0, -6.0}, {-12.0, 0.0}}) {
			move(player, speeds[0] / 20.0);
			EntityPig pig = pig(player, 0.0, 3.0);
			pig.lastTickPosZ = pig.posZ - speeds[1] / 20.0;
			pig.ridingEntity = cart(player, 3.5, speeds[1]);
			charge(player, spear(SpearKind.IRON, Enchantment.sharpness, 1), 20);
			found.append(hurt(pig)).append(pig.motionZ > 0.0 ? " pushed" : "").append(pig.ridingEntity == null ? " unseated" : "").append("; ");
			pig.ridingEntity = null;
			pig.setDead();
		}
		LOGGER.info("What an iron spear with Sharpness I does at different speeds: {}", found);
		// 1 for the player, 1.25 for the enchantment, and 0.95 for each block a second, rounded down.
		check(found.toString().equals("0.0; 6.25; 6.25; 6.25 pushed; 12.25 pushed; 12.25 pushed unseated; 7.25 pushed unseated; 0.0 pushed unseated; 7.25; 0.0; "),
				"it should not do " + found);
		move(player, 0.0);
		player.ridingEntity = cart(player, 0.5, 8.0);
		EntityPig pig = pig(player, 0.0, 3.0);
		charge(player, spear(SpearKind.IRON), 20);
		player.ridingEntity = null;
		check(hurt(pig) == 8.0, "riding at 8 blocks a second should count, and not hurt by " + hurt(pig));
		pig.setDead();
		hold(player, null);
	}

	/** Nobody is hit twice in 10 ticks, also if the first time did nothing. */
	private static void checkAgain(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		look(player, 0.0F, 0.0F);
		EntityPig pig = pig(player, 0.0, 3.0);
		ItemStack spear = spear(SpearKind.IRON);
		charge(player, spear, 20);
		check(hurt(pig) == 0.0, "standing still should do nothing");
		move(player, 0.5);
		long now = pig.worldObj.getTotalWorldTime();
		StringBuilder found = new StringBuilder();
		for (int later : new int[] {9, 10, 19, 20}) {
			pig.worldObj.getWorldInfo().setWorldTotalTime(now + later);
			pig.hurtResistantTime = 0;
			spear.getItem().onUsingTick(spear, player, ALL_TICKS - 20);
			found.append(hurt(pig)).append(' ');
		}
		check(found.toString().equals("0.0 10.0 10.0 20.0 ") && spear.getItemDamage() == 2, "it should hit every 10 ticks, not " + found);
		charge(player, spear, 20);
		check(hurt(pig) == 20.0, "a hurt pig should be safe for a moment");
		pig.hurtResistantTime = 0;
		charge(player, spear, 20);
		check(hurt(pig) == 30.0, "holding it out again should start anew");
		pig.worldObj.getWorldInfo().setWorldTotalTime(now);
		pig.setDead();
		move(player, 0.0);
		hold(player, null);
	}

	private static Map<EntityPlayer, Vec3> momentum() {
		@SuppressWarnings("unchecked")
		Map<EntityPlayer, Vec3> all = (Map<EntityPlayer, Vec3>) Internals.get(null, Momentum.class, "ALL");
		return all;
	}

	/** How fast Lunge throws the player ahead, and what keeps it from doing so. */
	private static void checkLunge(final MinecraftServer server) {
		EntityPlayerMP player = player(server);
		StringBuilder found = new StringBuilder();
		for (int level = 1; level <= 3; level++) {
			look(player, level == 2 ? 90.0F : 0.0F, level == 3 ? 60.0F : 0.0F);
			momentum().remove(player);
			// There is an upper limit.
			Internals.set(player.getFoodStats(), FoodStats.class, "foodExhaustionLevel", 0.0F);
			ItemStack spear = spear(SpearKind.IRON, ExtraEnchantment.LUNGE, level);
			stab(player, spear);
			Vec3 motion = momentum().get(player);
			found.append(String.format(Locale.ROOT, "%.3f %.3f %.3f %d %.1f; ", motion.xCoord, motion.yCoord, motion.zCoord, spear.getItemDamage(), exhaustion(player))
					.replace("-0.000", "0.000"));
		}
		LOGGER.info("How each level of Lunge throws a player ahead, to the west, and while they look down, and what it costs: {}", found);
		check(found.toString().equals("0.000 0.000 0.458 1 4.0; -0.916 0.000 0.000 1 8.0; 0.000 0.000 0.687 1 12.0; "), "it should not be " + found);
		look(player, 0.0F, 0.0F);
		ItemStack spear = spear(SpearKind.IRON, ExtraEnchantment.LUNGE, 1);
		found.setLength(0);
		for (String state : new String[] {"fed", "hungry", "creative", "riding", "wet", "gliding", "last"}) {
			momentum().remove(player);
			player.getFoodStats().setFoodLevel(state.equals("fed") ? 7 : state.equals("hungry") || state.equals("creative") ? 6 : 20);
			player.capabilities.isCreativeMode = state.equals("creative");
			player.ridingEntity = state.equals("riding") ? new EntityMinecartEmpty(world(server), 0.5, GROUND, 0.5) : null;
			Internals.set(player, Entity.class, "inWater", state.equals("wet"));
			Gliding.set(player, state.equals("gliding"));
			if (state.equals("last")) {
				spear.setItemDamage(250);
			}
			stab(player, spear);
			found.append(state).append(momentum().containsKey(player) ? " 1 " : " 0 ");
		}
		check(found.toString().equals("fed 1 hungry 0 creative 1 riding 0 wet 0 gliding 0 last 1 ") && player.getHeldItem() == null, "it should not depend on that: " + found);
		player.getFoodStats().setFoodLevel(20);
		momentum().remove(player);
	}

	private static void give(final ClientGameTestContext context, final ItemStack stack) {
		context.runOnServer(server -> {
			player(server).playerNetServerHandler.setPlayerLocation(0.5, GROUND, 0.5, 0.0F, 0.0F);
			player(server).inventory.setInventorySlotContents(0, stack);
		});
		TestWorld.waitForAnswer(context, 45);
		PlayedSounds.take(context);
	}

	private static void click(final ClientGameTestContext context) {
		context.pressKey(context.computeOnClient(client -> client.gameSettings.keyBindAttack));
		TestWorld.waitForAnswer(context, 2);
	}

	/** Clicks stab further than others hit, but nobody who stands close, and only once the spear has recovered. */
	private static void checkClicks(final ClientGameTestContext context) {
		int[] ids = context.computeOnServer(server -> DoubleStream.of(5.0, 2.0).mapToInt(z -> {
			EntityVillager villager = put(new EntityVillager(world(server)), 0.5, GROUND, z);
			// The first stab would throw them out of reach.
			villager.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0);
			return villager.getEntityId();
		}).toArray());
		give(context, spear(SpearKind.IRON));
		click(context);
		check(context.computeOnClient(client -> client.thePlayer.isSwingInProgress), "the arm should swing");
		String heard = PlayedSounds.takeNames(context, "item.spear.");
		double[] once = hurt(context, ids);
		click(context);
		double[] soon = hurt(context, ids);
		context.waitTicks(20);
		String quiet = PlayedSounds.takeNames(context, "item.spear.");
		click(context);
		double[] again = hurt(context, ids);
		LOGGER.info("What clicks do to someone 4.5 blocks away and to someone 1.5 blocks away: {}, soon after {}, and later {}, and what is heard: {}",
				Arrays.toString(once), Arrays.toString(soon), Arrays.toString(again), heard);
		check(once[0] == 3.0 && once[1] == 0.0 && soon[0] == 3.0 && again[0] == 6.0 && again[1] == 0.0, "only the one further away should be hurt, and not at once again");
		check(Arrays.asList(heard.split(" ")).containsAll(Arrays.asList("attack", "hit")) && heard.split(" ").length == 2, "a stab should not sound like \"" + heard + "\"");
		check(quiet.isEmpty(), "a click that does nothing should not be heard, but there was \"" + quiet + "\"");
		context.runOnServer(server -> Arrays.stream(ids).forEach(id -> world(server).getEntityByID(id).setDead()));
		PlayedSounds.take(context);
		give(context, spear(SpearKind.WOODEN));
		click(context);
		heard = PlayedSounds.takeNames(context, "item.spear_wood.");
		check(heard.equals("attack"), "wood should not sound like \"" + heard + "\"");
	}

	private static double[] hurt(final ClientGameTestContext context, final int[] ids) {
		return context.computeOnServer(server -> Arrays.stream(ids).mapToDouble(id -> hurt((EntityLivingBase) world(server).getEntityByID(id))).toArray());
	}

	/** Neither a held key nor creative mode breaks blocks, but another item does. */
	private static void checkBlocks(final ClientGameTestContext context) {
		BlockPos pos = new BlockPos(0, (int) EYES, 2);
		StringBuilder found = new StringBuilder();
		for (GameType mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
			for (ItemStack held : new ItemStack[] {spear(SpearKind.IRON), new ItemStack(Items.stick)}) {
				context.runOnServer(server -> {
					player(server).setGameType(mode);
					world(server).setBlockState(pos, Blocks.dirt.getDefaultState());
				});
				give(context, held);
				context.runOnClient(client -> WindowFocus.pretend(client, true));
				context.holdKey(settings -> settings.keyBindAttack);
				context.waitTicks(30);
				context.releaseKey(settings -> settings.keyBindAttack);
				context.runOnClient(client -> WindowFocus.pretend(client, false));
				TestWorld.waitForAnswer(context, 2);
				found.append(context.<Boolean>computeOnServer(server -> world(server).isAirBlock(pos)) ? "gone " : "there ");
			}
		}
		context.runOnServer(server -> {
			player(server).setGameType(GameType.SURVIVAL);
			world(server).setBlockToAir(pos);
		});
		LOGGER.info("What becomes of dirt under a spear and a stick, in survival and creative mode: {}", found);
		check(found.toString().equals("there gone there gone "), "the dirt should not be " + found);
	}

	/** Players run as fast as ever while they hold one out, and run others over. */
	private static void checkRun(final ClientGameTestContext context) {
		double[] speeds = new double[3];
		ItemStack[] held = {null, spear(SpearKind.IRON), new ItemStack(Items.iron_sword)};
		for (int index = 0; index < held.length; index++) {
			give(context, held[index]);
			context.holdKey(settings -> settings.keyBindSprint);
			context.holdKey(settings -> settings.keyBindForward);
			context.holdKey(settings -> settings.keyBindUseItem);
			context.waitTicks(20);
			boolean isRight = index == 0 || context.<Boolean>computeOnClient(client -> client.thePlayer.isUsingItem());
			speeds[index] = context.computeOnClient(client -> client.thePlayer.posZ - client.thePlayer.prevPosZ);
			context.releaseKey(settings -> settings.keyBindSprint);
			context.releaseKey(settings -> settings.keyBindForward);
			context.releaseKey(settings -> settings.keyBindUseItem);
			check(isRight, "the item should be in use");
		}
		LOGGER.info("How fast players run with nothing, with a spear, and with a blocking sword: {}", Arrays.toString(speeds));
		check(speeds[0] > 0.27 && Math.abs(speeds[0] - speeds[1]) < 1.0E-3 && speeds[2] < 0.1, "only the sword should slow them down");
		int id = context.computeOnServer(server -> put(new EntityVillager(world(server)), 0.5, GROUND, 10.0).getEntityId());
		give(context, spear(SpearKind.IRON));
		context.holdKey(settings -> settings.keyBindSprint);
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindUseItem);
		int ticks = 0;
		double hurt = 0.0;
		while (hurt == 0.0 && ticks++ < 60) {
			context.waitTicks(1);
			hurt = hurt(context, new int[] {id})[0];
		}
		context.releaseKey(settings -> settings.keyBindForward);
		context.releaseKey(settings -> settings.keyBindSprint);
		TestWorld.waitForAnswer(context, 2);
		float jolt = context.computeOnClient(client -> {
			Map<?, ?> starts = (Map<?, ?>) Internals.get(null, SpearJolts.class, "STARTS");
			return starts.containsKey(client.thePlayer) ? 1.0F : 0.0F;
		});
		context.releaseKey(settings -> settings.keyBindUseItem);
		String heard = PlayedSounds.takeNames(context, "item.spear.");
		LOGGER.info("Running into someone hurt them by {} after {} ticks and was heard: {}", hurt, ticks, heard);
		// 1 and 0.95 for each of 5.6 blocks a second.
		check(hurt == 6.0 && heard.equals("use hit") && jolt == 1.0F, "that should not happen when running into someone");
		context.runOnServer(server -> {
			world(server).getEntityByID(id).setDead();
			player(server).inventory.clear();
		});
	}

	/** The client's own motion is gone, also that of a fall. */
	private static void checkLungeOnClient(final ClientGameTestContext context) {
		give(context, spear(SpearKind.IRON, ExtraEnchantment.LUNGE, 2));
		context.runOnServer(server -> {
			momentum().remove(player(server));
			player(server).playerNetServerHandler.setPlayerLocation(0.5, GROUND + 20.0, 0.5, 0.0F, 0.0F);
		});
		context.waitFor("a fall", client -> client.thePlayer.posY > GROUND + 5.0 && client.thePlayer.motionY < -0.6);
		context.runOnClient(client -> KeyBinding.onTick(client.gameSettings.keyBindAttack.getKeyCode()));
		double fastest = 0.0;
		double slowestFall = -10.0;
		double before = context.computeOnClient(client -> client.thePlayer.motionY);
		for (int tick = 0; tick < 8; tick++) {
			double[] motion = context.computeOnClient(client -> new double[] {client.thePlayer.posZ - client.thePlayer.prevPosZ, client.thePlayer.motionY});
			fastest = Math.max(fastest, motion[0]);
			slowestFall = Math.max(slowestFall, motion[1]);
			context.waitTicks(1);
		}
		String heard = PlayedSounds.takeNames(context, "item.spear.");
		LOGGER.info("Lunge II throws a player who falls at {} ahead by {} in a tick, who then falls at {} and hears: {}", before, fastest, slowestFall, heard);
		check(Math.abs(fastest - 0.916) < 0.03 && slowestFall > -0.2 && slowestFall <= 0.0 && heard.equals("attack lunge_2"),
				"Lunge should throw the player ahead and stop the fall");
		double jumped = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			momentum().remove(player);
			player.setSprinting(true);
			player.rotationYaw = -90.0F;
			player.jump();
			player.setSprinting(false);
			Vec3 motion = momentum().get(player);
			check(Math.abs(motion.xCoord - 0.2) < 1.0E-3 && Math.abs(motion.yCoord - 0.42) < 1.0E-6, "a jump should be remembered, not as " + motion);
			new Momentum.Clock().onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
			double left = momentum().get(player).yCoord;
			momentum().remove(player);
			return left;
		});
		check(Math.abs(jumped - 0.42 * 0.98) < 1.0E-6, "it should fade slowly, not to " + jumped);
		context.runOnServer(server -> player(server).inventory.clear());
		TestWorld.waitForAnswer(context, 30);
	}

	/** Others see the arm for as long as a stab takes. Spears respect whom players may attack. */
	private static void checkOthers(final ClientGameTestContext context) {
		int id = SecondPlayer.join(context, other -> {
			other.setPositionAndRotation(0.5, GROUND, 3.5, 180.0F, 0.0F);
			other.inventory.setInventorySlotContents(0, spear(SpearKind.NETHERITE));
		});
		TestWorld.waitForAnswer(context, 10);
		String result = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			EntityPlayerMP other = SecondPlayer.get(server, id);
			look(player, 0.0F, 0.0F);
			StringBuilder hurt = new StringBuilder();
			for (boolean isAllowed : new boolean[] {false, true}) {
				server.setAllowPvp(isAllowed);
				other.setHealth(20.0F);
				Internals.set(other, EntityPlayerMP.class, "respawnInvulnerabilityTicks", 0);
				other.motionZ = 0.0;
				stab(player, spear(SpearKind.IRON));
				hurt.append(20.0F - other.getHealth()).append(' ').append(motion(other)).append("; ");
			}
			hold(player, null);
			other.swingItem();
			return hurt.toString();
		});
		check(result.equals("0.0 0.00 0.00 0.00; 3.0 0.00 0.00 0.00; "), "only if players may fight, one should be hurt, and the server should leave the push to them, not " + result);
		context.waitFor("the other's arm", client -> ((EntityPlayer) client.theWorld.getEntityByID(id)).isSwingInProgress);
		int ticks = context.computeOnClient(client -> (int) Internals.call(Internals.method(EntityLivingBase.class, "getArmSwingAnimationEnd"),
				client.theWorld.getEntityByID(id)));
		context.waitTicks(15);
		boolean isStill = context.computeOnClient(client -> ((EntityPlayer) client.theWorld.getEntityByID(id)).isSwingInProgress);
		context.waitTicks(12);
		boolean isOver = context.computeOnClient(client -> !((EntityPlayer) client.theWorld.getEntityByID(id)).isSwingInProgress);
		check(ticks == 23 && isStill && isOver, "the other's stab should take 23 ticks, not " + ticks + " " + isStill + " " + isOver);
		SecondPlayer.leave(context, id);
		TestWorld.waitForAnswer(context, 5);
	}

	private static void checkLooks(final ClientGameTestContext context) {
		context.runOnClient(VersionExtraSpearGameTest::checkModels);
		give(context, spear(SpearKind.IRON));
		context.runOnClient(client -> {
			new FrameTime().onFrame(new TickEvent.RenderTickEvent(TickEvent.Phase.START, 1.0F));
			AbstractClientPlayer player = client.thePlayer;
			player.swingItem();
			for (float[] stab : OWN_STABS) {
				swing(player, stab[0]);
				compare("in first person at " + stab[0] + " of a stab", HeldPlaces.firstPerson(client), stab, 1);
			}
			for (float[] stab : STABS) {
				swing(player, stab[0]);
				compare("in third person at " + stab[0] + " of a stab", HeldPlaces.thirdPerson(client, player), stab, 1);
			}
			checkArmStabs(player);
			swing(player, 0.0F);
			player.isSwingInProgress = false;
			for (float[] use : OWN_USES) {
				use(player, (int) use[0]);
				compare("in first person after " + use[0] + " ticks", HeldPlaces.firstPerson(client), use, 1);
			}
			for (float[] use : USES) {
				// Seen from outside, the current tick counts.
				use(player, (int) use[0] - 1);
				compare("in third person after " + use[0] + " ticks", HeldPlaces.thirdPerson(client, player), use, 1);
			}
			checkArmUses(player);
			checkJolt(client, player);
			player.clearItemInUse();
			checkSwap(client);
		});
		for (int view = 0; view < 3; view++) {
			int shown = view;
			context.runOnClient(client -> client.gameSettings.thirdPersonView = shown);
			context.waitTicks(3);
			context.takeScreenshot("version-extra-spear-" + view);
			context.runOnClient(client -> KeyBinding.onTick(client.gameSettings.keyBindAttack.getKeyCode()));
			context.waitTicks(4);
			context.takeScreenshot("version-extra-spear-stab-" + view);
			context.waitTicks(20);
			context.holdKey(settings -> settings.keyBindUseItem);
			context.waitTicks(20);
			context.takeScreenshot("version-extra-spear-use-" + view);
			context.releaseKey(settings -> settings.keyBindUseItem);
			context.waitTicks(3);
		}
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
	}

	/** Lets {@code player} hold the spear out for {@code ticks}. */
	private static void use(final EntityPlayer player, final int ticks) {
		player.clearItemInUse();
		player.setItemInUse(player.getHeldItem(), ALL_TICKS - ticks);
	}

	private static void swing(final EntityPlayer player, final float progress) {
		player.swingProgress = progress;
		player.prevSwingProgress = progress;
	}

	/** Compares where the {@link #POINTS} are with what {@code expected} has from {@code start} on. */
	private static void compare(final String what, final Matrix4f place, final float[] expected, final int start) {
		for (int point = 0; point < POINTS.length; point++) {
			Vec3 drawn = ModelView.transform(place, POINTS[point][0], POINTS[point][1], POINTS[point][2]);
			int first = start + point * 3;
			Vec3 wanted = new Vec3(expected[first], expected[first + 1], expected[first + 2]);
			check(drawn.distanceTo(wanted) < PRECISION, "the point " + point + " of a spear " + what + " should be at " + wanted + ", not " + drawn);
		}
	}

	/** Every kind has a picture of its own, and is another one in hands. */
	private static void checkModels(final Minecraft client) {
		TreeSet<String> names = new TreeSet<>();
		for (SpearKind kind : SpearKind.values()) {
			for (String end : new String[] {"", "_in_hand"}) {
				IBakedModel model = client.getRenderItem().getItemModelMesher().getModelManager()
						.getModel(new ModelResourceLocation("version-extra:" + kind.item() + end, "inventory"));
				names.add(model.getParticleTexture().getIconName() + " " + model.getParticleTexture().getIconWidth());
			}
			check(client.getRenderItem().getItemModelMesher().getItemModel(spear(kind)).getParticleTexture().getIconName().equals("version-extra:items/" + kind.item())
					|| client.getRenderItem().getItemModelMesher().getItemModel(spear(kind)).getParticleTexture().getIconName().equals("version-extra:item/" + kind.item()),
					"in a slot, it should look like its own picture");
		}
		check(names.size() == SpearKind.values().length * 2 && names.stream().allMatch(name -> name.matches("version-extra:item/[a-z]+_spear( 16|_in_hand 32)")),
				"the spears should not look like " + names);
	}

	/** The angles of the right arm and of the left one while the head looks to the side and down. */
	private static float[] arms(final AbstractClientPlayer player, final float swing, final float yaw, final float pitch) {
		ModelBiped model = new ModelBiped();
		model.heldItemRight = 1;
		model.swingProgress = swing;
		int ticks = player.ticksExisted;
		player.ticksExisted = 0;
		model.setRotationAngles(0.0F, 0.0F, 0.0F, (float) Math.toDegrees(yaw), (float) Math.toDegrees(pitch), SCALE, player);
		player.ticksExisted = ticks;
		return new float[] {model.bipedRightArm.rotateAngleX, model.bipedRightArm.rotateAngleY, model.bipedRightArm.rotateAngleZ,
				model.bipedLeftArm.rotateAngleX, model.bipedLeftArm.rotateAngleY, model.bipedLeftArm.rotateAngleZ};
	}

	/** The other arm hangs. */
	private static void compareArms(final String what, final float[] arms, final float... right) {
		float[] expected = {right[0], right[1], right[2], 0.0F, 0.0F, -0.1F};
		for (int index = 0; index < arms.length; index++) {
			check(Math.abs(arms[index] - expected[index]) < PRECISION, "the arms " + what + " should be at " + Arrays.toString(expected) + ", not " + Arrays.toString(arms));
		}
	}

	private static void checkArmStabs(final AbstractClientPlayer player) {
		for (float[] stab : ARM_STABS) {
			compareArms("at " + stab[0] + " of a stab", arms(player, stab[0], 0.5F, 0.25F), stab[1], stab[2], stab[3]);
		}
	}

	private static void checkArmUses(final AbstractClientPlayer player) {
		for (float[] use : ARM_USES) {
			use(player, (int) use[0]);
			compareArms("after " + use[0] + " ticks", arms(player, 0.0F, 0.5F, 0.25F), use[1], use[2], use[3]);
		}
		player.clearItemInUse();
		compareArms("of someone who looks far up and back", arms(player, 0.0F, -1.5F, -1.4F), -2.0944F, -1.0472F, 0.1000F);
		((EntityAccessor) player).versionextra$setFlag(7, true);
		// The head then always looks up by 45 degrees, so that the arm is as high as it gets.
		compareArms("of someone who glides", arms(player, 0.0F, 0.5F, 0.25F), -2.0944F, 0.4000F, 0.1000F);
		((EntityAccessor) player).versionextra$setFlag(7, false);
	}

	/** 3 ticks after the spear hit something, and a whole part of the next one. */
	private static void checkJolt(final Minecraft client, final AbstractClientPlayer player) {
		@SuppressWarnings("unchecked")
		Map<Entity, Long> starts = (Map<Entity, Long>) Internals.get(null, SpearJolts.class, "STARTS");
		starts.put(player, client.theWorld.getTotalWorldTime() - 3);
		use(player, 30);
		compare("in first person that hit something", HeldPlaces.firstPerson(client), OWN_JOLT, 0);
		use(player, 29);
		compare("in third person that hit something", HeldPlaces.thirdPerson(client, player), JOLT, 0);
		starts.remove(player);
	}

	/** While the player takes it, it is almost twice as low as other items, but never while it is in use. */
	private static void checkSwap(final Minecraft client) {
		for (String name : new String[] {"equippedProgress", "prevEquippedProgress"}) {
			Internals.set(client.getItemRenderer(), ItemRenderer.class, name, 0.5F);
		}
		float[] low = OWN_STABS[0].clone();
		for (int point = 0; point < POINTS.length; point++) {
			low[2 + point * 3] -= 0.6F * 1.95F * 0.5F;
		}
		compare("that the player just takes", HeldPlaces.firstPerson(client), low, 1);
		use(client.thePlayer, 12);
		compare("that the player holds out at once", HeldPlaces.firstPerson(client), OWN_USES[2], 1);
		client.thePlayer.clearItemInUse();
	}
}
