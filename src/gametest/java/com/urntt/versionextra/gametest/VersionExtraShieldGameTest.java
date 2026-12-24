package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.cooldown.Cooldowns;
import com.urntt.versionextra.hand.ItemUse;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.shield.Fire;
import com.urntt.versionextra.shield.ShieldBlocking;
import com.urntt.versionextra.shield.ShieldDecoration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/** Checks what the shield does: how it is made, what it blocks, how it wears and breaks, and what an axe does to it. */
final class VersionExtraShieldGameTest implements ClientGameTest {
	private static final int DURABILITY = 336;
	private static final int RAISED_TICKS = 5;
	private static final int DISABLED_TICKS = 100;
	private static final float HIT = 4.0F;
	private static final float PRECISION = 1.0E-3F;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runCommand("gamerule naturalRegeneration false");
		checkRecipes(context);
		checkRaising(context);
		checkAngles(context);
		checkSources(context);
		checkWear(context);
		checkHurt(context);
		checkArrows(context);
		checkExplosions(context);
		checkSkulls(context);
		checkClient(context);
		checkAxe(context);
		checkBreaking(context);
		context.leaveWorld();
	}

	// Crafting

	private static void checkRecipes(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			ItemStack planks = new ItemStack(Blocks.planks, 1, 3);
			ItemStack iron = new ItemStack(Items.iron_ingot);
			ItemStack shield = craft(server, planks, iron, planks, planks, planks, planks, null, planks, null);
			check(shield != null && shield.getItem() == ExtraItems.SHIELD && shield.stackSize == 1 && !shield.hasTagCompound(),
					"planks and iron should make a shield, not " + shield);
			check(shield.getMaxDamage() == DURABILITY && shield.getMaxStackSize() == 1, "a shield should last for " + DURABILITY);
			check(ExtraItems.SHIELD.getIsRepairable(shield, planks) && !ExtraItems.SHIELD.getIsRepairable(shield, iron),
					"planks should repair a shield");

			ItemStack banner = banner(EnumDyeColor.RED, "cs", EnumDyeColor.WHITE);
			shield.setItemDamage(7);
			shield.setStackDisplayName("Mine");
			ItemStack decorated = craft(server, null, banner, null, null, shield, null, null, null, null);
			check(decorated != null && ShieldDecoration.color(decorated) == EnumDyeColor.RED, "the shield should have the banner's color");
			check(ShieldDecoration.patterns(decorated).tagCount() == 1
					&& ShieldDecoration.patterns(decorated).getCompoundTagAt(0).getString("Pattern").equals("cs"), "and its pattern");
			check(decorated.getItemDamage() == 7 && decorated.getDisplayName().equals("Mine"), "and stay as worn and named as it was");
			check(!shield.getTagCompound().hasKey("BlockEntityTag"), "the shield that goes in should stay as it is");
			check(craft(server, banner, decorated) == null, "a shield with patterns should not take another banner");
			check(craft(server, banner, banner, shield) == null, "a shield should not take two banners");
			check(craft(server, banner) == null && craft(server, shield) == null, "one of them should make nothing");

			ItemStack plain = craft(server, new ItemStack(Items.banner, 1, EnumDyeColor.BLUE.getDyeDamage()), new ItemStack(ExtraItems.SHIELD));
			check(ShieldDecoration.color(plain) == EnumDyeColor.BLUE && ShieldDecoration.patterns(plain).hasNoTags(), "blue without a pattern");
			ItemStack again = craft(server, plain, banner);
			check(again != null && ShieldDecoration.color(again) == EnumDyeColor.RED, "a shield with only a color should take a banner");
		});
		String name = context.computeOnClient(client -> decorate(EnumDyeColor.LIGHT_BLUE).getDisplayName());
		check(name.equals("Light Blue Shield"), "the shield should be named after its color, not " + name);
		List<String> tooltip = context.computeOnClient(client -> decorate(EnumDyeColor.RED, "cs", "mr").getTooltip(client.thePlayer, false));
		LOGGER.info("The tooltip of a shield: {}", tooltip);
		check(tooltip.size() == 3 && tooltip.get(1).contains("White Pale") && tooltip.get(2).contains("White Lozenge"),
				"the shield should list its patterns, but says " + tooltip);
	}

	/** What the items make in a crafting table that they fill from the top left, or {@code null}. */
	static ItemStack craft(final MinecraftServer server, final ItemStack... stacks) {
		InventoryCrafting grid = new InventoryCrafting(new Container() {
			@Override
			public boolean canInteractWith(final EntityPlayer player) {
				return true;
			}
		}, 3, 3);
		for (int slot = 0; slot < stacks.length; slot++) {
			grid.setInventorySlotContents(slot, stacks[slot]);
		}
		return CraftingManager.getInstance().findMatchingRecipe(grid, world(server));
	}

	private static ItemStack banner(final EnumDyeColor color, final String pattern, final EnumDyeColor patternColor) {
		NBTTagList patterns = new NBTTagList();
		NBTTagCompound layer = new NBTTagCompound();
		layer.setString("Pattern", pattern);
		layer.setInteger("Color", patternColor.getDyeDamage());
		patterns.appendTag(layer);
		NBTTagCompound tag = new NBTTagCompound();
		tag.setTag("Patterns", patterns);
		ItemStack banner = new ItemStack(Items.banner, 1, color.getDyeDamage());
		banner.setTagInfo("BlockEntityTag", tag);
		check(banner.getItem() instanceof ItemBanner, "a banner");
		return banner;
	}

	/** A shield with white patterns. */
	static ItemStack decorate(final EnumDyeColor color, final String... patterns) {
		NBTTagList layers = new NBTTagList();
		for (String pattern : patterns) {
			NBTTagCompound layer = new NBTTagCompound();
			layer.setString("Pattern", pattern);
			layer.setInteger("Color", EnumDyeColor.WHITE.getDyeDamage());
			layers.appendTag(layer);
		}
		NBTTagCompound tag = new NBTTagCompound();
		tag.setInteger("Base", color.getDyeDamage());
		tag.setTag("Patterns", layers);
		ItemStack shield = new ItemStack(ExtraItems.SHIELD);
		shield.setTagInfo("BlockEntityTag", tag);
		return shield;
	}

	// Blocking, on the server alone

	/** Puts a new shield up, in the hand of a player with full health who looks to the south. */
	private static EntityPlayerMP raise(final MinecraftServer server, final int ticks) {
		EntityPlayerMP player = player(server);
		player.inventory.currentItem = 0;
		player.inventory.setInventorySlotContents(0, new ItemStack(ExtraItems.SHIELD));
		player.setItemInUse(player.getHeldItem(), player.getHeldItem().getMaxItemUseDuration());
		for (int tick = 0; tick < ticks; tick++) {
			player.onUpdateEntity();
		}
		rest(player);
		return player;
	}

	private static void rest(final EntityPlayerMP player) {
		player.setHealth(player.getMaxHealth());
		player.hurtResistantTime = 0;
		player.extinguish();
		player.motionX = 0.0;
		player.motionY = 0.0;
		player.motionZ = 0.0;
		player.rotationYaw = 0.0F;
		player.rotationYawHead = 0.0F;
	}

	/** Hits {@code player} and answers with the health that this takes. */
	private static float hit(final EntityPlayerMP player, final DamageSource source, final float damage) {
		rest(player);
		player.attackEntityFrom(source, damage);
		return player.getMaxHealth() - player.getHealth();
	}

	/** A zombie that stands around {@code player}, in degrees from the south to the west, which the world does not know. */
	private static EntityZombie zombie(final EntityPlayer player, final double angle) {
		EntityZombie zombie = new EntityZombie(player.worldObj);
		zombie.setPosition(player.posX - 3.0 * Math.sin(Math.toRadians(angle)), player.posY, player.posZ + 3.0 * Math.cos(Math.toRadians(angle)));
		return zombie;
	}

	private static void checkRaising(final ClientGameTestContext context) {
		List<Integer> blocked = context.computeOnServer(server -> {
			List<Integer> ticks = new ArrayList<>();
			for (int tick = 0; tick <= RAISED_TICKS + 2; tick++) {
				EntityPlayerMP player = raise(server, tick);
				if (hit(player, DamageSource.causeMobDamage(zombie(player, 0.0)), HIT) == 0.0F) {
					ticks.add(tick);
				}
				check(!player.isBlocking(), "a shield should not halve damage as a sword does");
			}
			player(server).stopUsingItem();
			EntityPlayerMP player = player(server);
			check(hit(player, DamageSource.causeMobDamage(zombie(player, 0.0)), HIT) == HIT, "a shield that is down should not block");
			return ticks;
		});
		LOGGER.info("The shield blocks after {} ticks", blocked);
		check(blocked.toString().equals("[5, 6, 7]"), "the shield should block after 5 ticks, not after " + blocked);
	}

	private static void checkAngles(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = raise(server, RAISED_TICKS);
			for (int angle = -180; angle <= 180; angle += 5) {
				float hurt = hit(player, DamageSource.causeMobDamage(zombie(player, angle + 1.0)), HIT);
				boolean isInFront = Math.abs(angle + 1.0) < 90.0;
				check(hurt == (isInFront ? 0.0F : HIT), "a hit from " + (angle + 1) + " degrees should "
						+ (isInFront ? "be blocked" : "hurt") + ", but took " + hurt);
			}
			// The head counts, neither the body nor how far it looks up.
			EntityZombie behind = zombie(player, 180.0);
			rest(player);
			player.rotationYawHead = 180.0F;
			player.rotationPitch = -80.0F;
			player.attackEntityFrom(DamageSource.causeMobDamage(behind), HIT);
			check(player.getHealth() == player.getMaxHealth(), "the shield should be where the head looks, but the player has "
					+ player.getHealth() + " health left, the head at " + player.rotationYawHead + " and " + ItemUse.stack(player) + " for "
					+ ItemUse.remainingTicks(player));
			player.rotationPitch = 0.0F;
			EntityZombie above = zombie(player, 0.0);
			above.posY += 20.0;
			check(hit(player, DamageSource.causeMobDamage(above), HIT) == 0.0F, "the height should not count");
			player.stopUsingItem();
		});
	}

	private static void checkSources(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = raise(server, RAISED_TICKS);
			EntityZombie zombie = zombie(player, 0.0);
			expectHurt(player, "magic", DamageSource.causeIndirectMagicDamage(zombie, zombie), true);
			expectHurt(player, "starving", DamageSource.starve, true);
			expectHurt(player, "burning", DamageSource.onFire, true);
			for (DamageSource source : new DamageSource[] {DamageSource.cactus, DamageSource.inFire, DamageSource.lava, DamageSource.lightningBolt,
					DamageSource.anvil}) {
				expectHurt(player, source.damageType, source, true);
				// Even if someone in front of the player is behind it.
				expectHurt(player, source.damageType + " by someone", new EntityDamageSource(source.damageType, zombie), true);
			}
			expectHurt(player, "thorns", DamageSource.causeThornsDamage(zombie), false);
			expectHurt(player, "an arrow", DamageSource.causeArrowDamage(new EntityArrow(player.worldObj, zombie, 1.0F), zombie), false);
			expectHurt(player, "a player", DamageSource.causePlayerDamage(player), false);
			player.stopUsingItem();
		});
	}

	private static void expectHurt(final EntityPlayerMP player, final String what, final DamageSource source, final boolean expected) {
		check(hit(player, source, HIT) > 0.0F == expected, what + (expected ? " should hurt behind a shield" : " should be blocked"));
	}

	// Wear

	private static void checkWear(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			expectWear(server, 0.5F, 0);
			expectWear(server, 2.99F, 0);
			expectWear(server, 3.0F, 4);
			expectWear(server, 7.5F, 8);
			EntityPlayerMP player = raise(server, RAISED_TICKS);
			DamageSource source = DamageSource.causeMobDamage(zombie(player, 0.0));
			hit(player, source, HIT);
			// This hit is too soon after the last one to hurt, but the shield still takes it.
			player.attackEntityFrom(source, HIT);
			check(player.getHeldItem().getItemDamage() == 10, "two hits should wear the shield by 10, not " + player.getHeldItem().getItemDamage());
			player.capabilities.isCreativeMode = true;
			player.capabilities.disableDamage = false;
			hit(player, source, HIT);
			check(player.getHeldItem().getItemDamage() == 10, "a creative player's shield should not wear");
			player.capabilities.isCreativeMode = false;
			player.stopUsingItem();
		});
	}

	private static void expectWear(final MinecraftServer server, final float damage, final int expected) {
		EntityPlayerMP player = raise(server, RAISED_TICKS);
		check(hit(player, DamageSource.causeMobDamage(zombie(player, 0.0)), damage) == 0.0F, "the shield should block " + damage);
		int wear = player.getHeldItem().getItemDamage();
		check(wear == expected, damage + " damage should wear the shield by " + expected + ", not by " + wear);
	}

	/** A blocked hit does not push, but it keeps the next ones away for a while. */
	private static void checkHurt(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP player = raise(server, RAISED_TICKS);
			EntityZombie zombie = zombie(player, 0.0);
			player.velocityChanged = false;
			hit(player, DamageSource.causeMobDamage(zombie), HIT);
			check(player.motionX == 0.0 && player.motionZ == 0.0 && !player.velocityChanged, "a blocked hit should not push the player");
			check(player.hurtResistantTime == player.maxHurtResistantTime, "a blocked hit should keep others away");
			check(player.getAITarget() == zombie, "the player should know who hit them");
			player.stopUsingItem();
			player.attackEntityFrom(DamageSource.causeMobDamage(zombie(player, 180.0)), HIT);
			check(player.getHealth() == player.getMaxHealth() - HIT, "the next hit should hurt as the last one did no damage");
		});
	}

	// Projectiles and explosions

	private static void checkArrows(final ClientGameTestContext context) {
		float[] fromFront = shoot(context, 4.0);
		float[] fromBehind = shoot(context, -4.0);
		LOGGER.info("Burning arrows from the front hurt by {} for {} ticks of fire, from behind by {} for {}", fromFront[0], fromFront[1],
				fromBehind[0], fromBehind[1]);
		check(fromFront[0] == 0.0F && fromFront[1] <= 0.0F, "a burning arrow should do nothing to a shield");
		check(fromBehind[0] > 0.0F && fromBehind[1] > 0.0F, "a burning arrow from behind should hurt");
	}

	/** What a burning arrow does that flies towards the player from {@code south}. */
	private static float[] shoot(final ClientGameTestContext context, final double south) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = raise(server, RAISED_TICKS);
			World world = player.worldObj;
			EntityArrow arrow = new EntityArrow(world, player.posX, player.posY + 1.0, player.posZ + south);
			arrow.setThrowableHeading(0.0, 0.0, -south, 1.5F, 0.0F);
			arrow.setFire(100);
			world.spawnEntityInWorld(arrow);
			for (int tick = 0; tick < 5 && !arrow.isDead; tick++) {
				world.updateEntityWithOptionalForce(arrow, true);
			}
			boolean bounced = !arrow.isDead && Math.signum(arrow.motionZ) == Math.signum(south);
			check(bounced == south > 0.0, "an arrow should only bounce off the shield, but moves by " + arrow.motionZ);
			arrow.setDead();
			player.stopUsingItem();
			return new float[] {player.getMaxHealth() - player.getHealth(), Fire.ticks(player)};
		});
	}

	private static void checkExplosions(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			for (int side = -1; side <= 1; side += 2) {
				EntityPlayerMP player = raise(server, RAISED_TICKS);
				// Nobody causes it, so 1.8.9 does not tell where it is.
				player.worldObj.newExplosion(null, player.posX, player.posY + 0.5, player.posZ + side * 3.0, 2.0F, false, false);
				float hurt = player.getMaxHealth() - player.getHealth();
				LOGGER.info("An explosion {} the player hurts by {}", side > 0 ? "in front of" : "behind", hurt);
				check(hurt > 0.0F == side < 0, "a shield should only block explosions in front of it, but this one hurts by " + hurt);
				check((player.getHeldItem().getItemDamage() > 0) == side > 0, "and wear by them");
				check(Math.signum(player.motionZ) == -side, "an explosion should push the player anyway");
				player.stopUsingItem();
			}
		});
	}

	private static void checkSkulls(final ClientGameTestContext context) {
		context.runCommand("difficulty normal");
		context.runOnServer(server -> {
			for (int side = -1; side <= 1; side += 2) {
				EntityPlayerMP player = raise(server, RAISED_TICKS);
				EntityWither wither = new EntityWither(player.worldObj);
				// The wither is on the other side than its skull.
				wither.setPosition(player.posX, player.posY, player.posZ - side * 10.0);
				Skull skull = new Skull(player.worldObj, wither);
				skull.setPosition(player.posX, player.posY + 1.0, player.posZ + side);
				skull.hit(player);
				boolean withers = player.isPotionActive(Potion.wither);
				LOGGER.info("A skull {} the player hurts by {}, wither: {}", side > 0 ? "in front of" : "behind",
						player.getMaxHealth() - player.getHealth(), withers);
				check(withers == side < 0, "a skull should only wither from behind the shield");
				check(player.getHealth() < player.getMaxHealth() == side < 0, "and only hurt from there");
				player.clearActivePotions();
				player.stopUsingItem();
			}
		});
	}

	/** Lets the test say what a skull hits. */
	private static final class Skull extends EntityWitherSkull {
		private Skull(final World world, final EntityLivingBase shooter) {
			super(world, shooter, 0.0, 0.0, 1.0);
		}

		private void hit(final Entity victim) {
			this.onImpact(new MovingObjectPosition(victim));
		}
	}

	// With the player's client

	/** Holds the shield up until it blocks. */
	private static void holdUp(final ClientGameTestContext context, final ItemStack shield) {
		context.releaseKey(settings -> settings.keyBindUseItem);
		TestWorld.waitForAnswer(context, 3);
		context.runOnServer(server -> {
			player(server).inventory.setInventorySlotContents(0, shield);
			rest(player(server));
		});
		context.waitFor("the shield in the player's hand", client -> ShieldBlocking.isShield(client.thePlayer.getHeldItem()));
		TestWorld.waitForAnswer(context, 2);
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitFor("the shield to be up", client -> client.thePlayer.isUsingItem());
		// On the server, too, time only passes for what a player uses when their client moves them.
		context.waitTicks(RAISED_TICKS + 2);
		TestWorld.waitForAnswer(context, 2);
	}

	private static float hitFromFront(final ClientGameTestContext context, final Consumer<EntityZombie> prepare, final float damage) {
		float hurt = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.hurtResistantTime = 0;
			EntityZombie zombie = zombie(player, 0.0);
			prepare.accept(zombie);
			player.attackEntityFrom(DamageSource.causeMobDamage(zombie), damage);
			return player.getMaxHealth() - player.getHealth();
		});
		TestWorld.waitForAnswer(context, 3);
		return hurt;
	}

	private static void checkClient(final ClientGameTestContext context) {
		holdUp(context, new ItemStack(ExtraItems.SHIELD));
		PlayedSounds.take(context);
		check(hitFromFront(context, zombie -> { }, 9.0F) == 0.0F, "the shield should block");
		String sounds = PlayedSounds.takeNames(context, "item.shield.");
		check(sounds.equals("block"), "the client should hear the block, not \"" + sounds + "\"");
		context.waitFor("the worn shield", client -> client.thePlayer.getHeldItem().getItemDamage() == 10);
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.thePlayer.isUsingItem() && ItemUse.stack(client.thePlayer) == client.thePlayer.getHeldItem()),
				"the player should go on holding the shield up while it wears");
		check(context.computeOnServer(server -> ShieldBlocking.isShield(ItemUse.stack(player(server)))), "on the server too");
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitFor("the shield to be down", client -> !client.thePlayer.isUsingItem());
		TestWorld.waitForAnswer(context, 2);
		check(hitFromFront(context, zombie -> { }, HIT) == HIT, "the shield should not block once it is down");
	}

	/** An axe keeps the shield down for five seconds. */
	private static void checkAxe(final ClientGameTestContext context) {
		holdUp(context, new ItemStack(ExtraItems.SHIELD));
		PlayedSounds.take(context);
		int start = context.computeOnServer(server -> server.getTickCounter());
		check(hitFromFront(context, zombie -> zombie.setCurrentItemOrArmor(0, new ItemStack(Items.stone_axe)), HIT) == 0.0F,
				"the shield should still block the axe");
		String sounds = PlayedSounds.takeNames(context, "item.shield.");
		LOGGER.info("The sounds of an axe on a shield: {}", sounds);
		check(sounds.equals("break block"), "the axe should be heard, not \"" + sounds + "\"");
		check(context.computeOnClient(client -> !client.thePlayer.isUsingItem() && Cooldowns.isActive(client.thePlayer, ExtraItems.SHIELD)),
				"the client should lower the shield");
		check(context.computeOnServer(server -> ItemUse.stack(player(server)) == null && Cooldowns.isActive(player(server), ExtraItems.SHIELD)),
				"the server should lower the shield");
		float remaining = context.computeOnClient(client -> Cooldowns.remaining(client.thePlayer, ExtraItems.SHIELD, 0.0F));
		check(remaining > 0.8F && remaining < 1.0F, "most of the cooldown should be left, not " + remaining);
		TestWorld.waitForServer(context, 30);
		context.takeScreenshot("version-extra-shield-cooldown");
		check(context.computeOnClient(client -> !client.thePlayer.isUsingItem()), "holding the key should not raise it yet");
		context.waitFor("the end of the cooldown", client -> client.thePlayer.isUsingItem());
		int ticks = context.computeOnServer(server -> server.getTickCounter()) - start;
		LOGGER.info("The client keeps the shield down for about {} ticks", ticks);
		// The client and the server need not tick together.
		check(Math.abs(ticks - DISABLED_TICKS) < 40, "the client should keep the shield down for " + DISABLED_TICKS + " ticks, not " + ticks);
		int exact = context.computeOnServer(server -> {
			EntityPlayerMP player = raise(server, RAISED_TICKS);
			EntityZombie zombie = zombie(player, 0.0);
			zombie.setCurrentItemOrArmor(0, new ItemStack(Items.stone_axe));
			hit(player, DamageSource.causeMobDamage(zombie), HIT);
			int count = 0;
			while (Cooldowns.isActive(player, ExtraItems.SHIELD) && count < 2 * DISABLED_TICKS) {
				player.onUpdateEntity();
				count++;
			}
			return count;
		});
		check(exact == DISABLED_TICKS, "an axe should disable the shield for " + DISABLED_TICKS + " ticks, not " + exact);
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitTicks(3);
	}

	/** The last hit is still blocked, and everyone sees the pieces. */
	private static void checkBreaking(final ClientGameTestContext context) {
		holdUp(context, new ItemStack(ExtraItems.SHIELD, 1, DURABILITY - 3));
		PlayedSounds.take(context);
		check(hitFromFront(context, zombie -> { }, HIT) == 0.0F, "the shield should block the hit that breaks it");
		String sounds = PlayedSounds.takeNames(context, "item.shield.");
		LOGGER.info("The sounds of a shield that breaks: {}", sounds);
		check(sounds.equals("break"), "the shield should be heard breaking, not \"" + sounds + "\"");
		check(context.computeOnServer(server -> player(server).getHeldItem() == null && ItemUse.stack(player(server)) == null),
				"the shield should be gone");
		context.waitFor("the empty hand", client -> client.thePlayer.getHeldItem() == null && !client.thePlayer.isUsingItem());
		context.releaseKey(settings -> settings.keyBindUseItem);
	}
}
