package com.urntt.versionextra.gametest;

import static com.urntt.versionextra.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.versionextra.gametest.ClientGameTestContext.check;
import static com.urntt.versionextra.gametest.Crafting.checkMade;
import static com.urntt.versionextra.gametest.Crafting.craft;
import static com.urntt.versionextra.gametest.TestWorld.GROUND;
import static com.urntt.versionextra.gametest.TestWorld.player;
import static com.urntt.versionextra.gametest.TestWorld.world;

import com.urntt.versionextra.client.assets.DiscMusic;
import com.urntt.versionextra.client.assets.NewerAssetsAccess;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.record.MusicDisc;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.StringJoiner;
import java.util.stream.Collectors;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.oredict.OreDictionary;

/** Checks the newer music discs: how players get them, what jukeboxes do with them, and where the music comes from. */
final class VersionExtraDiscsGameTest implements ClientGameTest {
	private static final BlockPos JUKEBOX = new BlockPos(3, GROUND, 3);
	private static final BlockPos SECOND_JUKEBOX = new BlockPos(5, GROUND, 3);
	/** A disc of 1.8.9 whose music the game has, to stand in for that of a newer one. */
	private static final String OLD_MUSIC_SHA1 = "f86c466225dad2f32c90981485c1965671b3e8e6";
	private static final int OLD_MUSIC_SIZE = 591997;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		TestWorld.moveToOrigin(context);
		context.runOnServer(VersionExtraDiscsGameTest::checkItems);
		context.runOnServer(VersionExtraDiscsGameTest::checkSignals);
		context.runOnServer(VersionExtraDiscsGameTest::checkDrops);
		checkTooltips(context);
		context.runOnClient(VersionExtraDiscsGameTest::checkEvents);
		checkDeclined(context);
		checkMusic(context);
		context.leaveWorld();
	}

	private static void checkItems(final MinecraftServer server) {
		ItemStack part = new ItemStack(ExtraItems.DISC_FRAGMENT);
		checkMade(craft(server, part, part, part, part, part, part, part, part, part), ExtraItems.musicDisc(MusicDisc.FIVE), 1);
		check(craft(server, part, part, part, part, part, part, part, part, null) == null, "eight fragments should make nothing");
		StringJoiner rarities = new StringJoiner(" ");
		List<Integer> records = Arrays.stream(OreDictionary.getOreIDs(new ItemStack(Items.record_13))).boxed().collect(Collectors.toList());
		for (MusicDisc disc : MusicDisc.values()) {
			ItemStack stack = new ItemStack(ExtraItems.musicDisc(disc));
			rarities.add(disc.song() + "=" + stack.getRarity().rarityName);
			check(stack.getMaxStackSize() == 1, "discs should not stack");
			check(Arrays.stream(OreDictionary.getOreIDs(stack)).anyMatch(records::contains), "other mods should find " + disc + " among the discs");
		}
		LOGGER.info("How rare the discs are: {}", rarities);
		check(rarities.toString().equals("pigstep=Rare otherside=Rare 5=Uncommon relic=Uncommon creator=Rare creator_music_box=Uncommon "
				+ "precipice=Uncommon tears=Uncommon lava_chicken=Rare bounce=Uncommon flurry=Uncommon"), "the discs are " + rarities);
	}

	/** A comparator tells the discs apart, also 1.8.9's own. */
	private static void checkSignals(final MinecraftServer server) {
		WorldServer world = world(server);
		StringJoiner signals = new StringJoiner(" ");
		signals.add("empty=" + signal(world, null));
		for (MusicDisc disc : MusicDisc.values()) {
			signals.add(disc.song() + "=" + signal(world, ExtraItems.musicDisc(disc)));
		}
		signals.add("13=" + signal(world, Items.record_13)).add("wait=" + signal(world, Items.record_wait));
		LOGGER.info("What comparators read from a jukebox: {}", signals);
		check(signals.toString().equals("empty=0 pigstep=13 otherside=14 5=15 relic=14 creator=12 creator_music_box=11 precipice=13 tears=10 "
				+ "lava_chicken=9 bounce=8 flurry=7 13=1 wait=12"), "comparators read " + signals);
	}

	private static int signal(final WorldServer world, final Item disc) {
		world.setBlockState(JUKEBOX, Blocks.jukebox.getDefaultState());
		if (disc != null) {
			((BlockJukebox) Blocks.jukebox).insertRecord(world, JUKEBOX, world.getBlockState(JUKEBOX), new ItemStack(disc));
		}
		int signal = Blocks.jukebox.getComparatorInputOverride(world, JUKEBOX);
		world.setBlockToAir(JUKEBOX);
		takeDiscs(world);
		return signal;
	}

	private static void checkDrops(final MinecraftServer server) {
		WorldServer world = world(server);
		EntityPlayerMP player = player(server);
		DamageSource arrow = DamageSource.causePlayerDamage(player);
		StringJoiner drops = new StringJoiner(" ");
		EntityLargeFireball fireball = new EntityLargeFireball(world);
		drops.add("own_fireball=" + dropped(world, new EntityGhast(world), DamageSource.causeFireballDamage(fireball, player), null));
		drops.add("hit=" + dropped(world, new EntityGhast(world), arrow, null));
		drops.add("ghast_fireball=" + dropped(world, new EntityGhast(world), DamageSource.causeFireballDamage(fireball, null), null));
		drops.add("fireball_on_zombie=" + dropped(world, zombie(world, true), DamageSource.causeFireballDamage(fireball, player), null));
		drops.add("jockey=" + dropped(world, zombie(world, true), arrow, new EntityChicken(world)));
		drops.add("jockey_alone=" + dropped(world, zombie(world, true), DamageSource.cactus, new EntityChicken(world)));
		drops.add("adult=" + dropped(world, zombie(world, false), arrow, new EntityChicken(world)));
		EntityZombie villager = zombie(world, true);
		villager.setVillager(true);
		drops.add("villager=" + dropped(world, villager, arrow, new EntityChicken(world)));
		EntityPigZombie pigman = new EntityPigZombie(world);
		pigman.setChild(true);
		drops.add("pigman=" + dropped(world, pigman, arrow, new EntityChicken(world)));
		world.getGameRules().setOrCreateGameRule("doMobLoot", "false");
		drops.add("no_loot=" + dropped(world, zombie(world, true), arrow, new EntityChicken(world)));
		world.getGameRules().setOrCreateGameRule("doMobLoot", "true");
		LOGGER.info("Which discs mobs drop: {}", drops);
		check(drops.toString().equals("own_fireball=[tears] hit=[] ghast_fireball=[] fireball_on_zombie=[] jockey=[lava_chicken] jockey_alone=[] "
				+ "adult=[] villager=[] pigman=[] no_loot=[]"), "mobs dropped " + drops);
	}

	private static EntityZombie zombie(final WorldServer world, final boolean isChild) {
		EntityZombie zombie = new EntityZombie(world);
		zombie.setChild(isChild);
		return zombie;
	}

	/** Kills {@code mob}, on {@code mount} if there is one, and says which discs it leaves. */
	private static List<String> dropped(final WorldServer world, final EntityLiving mob, final DamageSource source, final EntityChicken mount) {
		mob.setPosition(4.5, GROUND + 1.0, 4.5);
		world.spawnEntityInWorld(mob);
		if (mount != null) {
			mount.setPosition(4.5, GROUND, 4.5);
			world.spawnEntityInWorld(mount);
			mob.mountEntity(mount);
		}
		mob.attackEntityFrom(source, 1000.0F);
		check(mob.getHealth() <= 0.0F, "the mob should be dead");
		mob.setDead();
		if (mount != null) {
			mount.setDead();
		}
		return takeDiscs(world);
	}

	private static List<String> takeDiscs(final WorldServer world) {
		List<String> discs = new ArrayList<>();
		for (EntityItem item : world.getEntities(EntityItem.class, item -> item.isEntityAlive())) {
			for (MusicDisc disc : MusicDisc.values()) {
				if (item.getEntityItem().getItem() == ExtraItems.musicDisc(disc)) {
					discs.add(disc.song());
				}
			}
			item.setDead();
		}
		return discs;
	}

	private static void checkTooltips(final ClientGameTestContext context) {
		for (String[] expected : new String[][] {{"en_US", "Music Disc, Lena Raine - Pigstep", "Disc Fragment, Music Disc - 5"},
				{"zh_CN", "音乐唱片, Lena Raine - Pigstep", "唱片残片, 音乐唱片 - 5"}}) {
			context.switchLanguage(expected[0]);
			String[] tooltips = context.computeOnClient(client -> new String[] {tooltip(client, ExtraItems.musicDisc(MusicDisc.PIGSTEP)),
					tooltip(client, ExtraItems.DISC_FRAGMENT)});
			LOGGER.info("What a disc and a fragment say in {}: {}", expected[0], Arrays.toString(tooltips));
			check(tooltips[0].equals(expected[1]) && tooltips[1].equals(expected[2]), "the tooltips are " + Arrays.toString(tooltips));
		}
		context.switchLanguage("en_US");
	}

	private static String tooltip(final Minecraft client, final Item item) {
		return EnumChatFormatting.getTextWithoutFormattingCodes(String.join(", ", new ItemStack(item).getTooltip(client.thePlayer, false)));
	}

	/** The game knows the music of all discs from the start, although the files are missing. */
	private static void checkEvents(final Minecraft client) {
		for (MusicDisc disc : MusicDisc.values()) {
			SoundEventAccessorComposite event = client.getSoundHandler().getSound(new ResourceLocation("version-extra", disc.sound()));
			check(event != null && event.getSoundCategory() == SoundCategory.RECORDS && event.cloneEntry().isStreamingSound()
					&& event.cloneEntry().getSoundPoolEntryLocation().toString().equals("version-extra:sounds/records/" + disc.song() + ".ogg"),
					"the game should know the music of " + disc);
			// What OptiFine asks for, where Forge asks the disc.
			String name = "records." + ((ItemRecord) ExtraItems.musicDisc(disc)).recordName;
			check(DiscMusic.soundOf(new ResourceLocation(name)).toString().equals("version-extra:" + disc.sound()),
					"the sound of " + disc + " should be found by the name " + name);
		}
		ResourceLocation older = new ResourceLocation("records.cat");
		check(DiscMusic.soundOf(older).equals(older), "the discs of 1.8.9 should keep their sounds");
	}

	/** The other tests declined all downloads. */
	private static void checkDeclined(final ClientGameTestContext context) {
		context.runOnClient(client -> NewerAssetsAccess.replaceMusic("otherside", "0000000000000000000000000000000000000000", 1));
		PlayedSounds.take(context);
		context.runOnServer(server -> putIn(server, JUKEBOX, MusicDisc.OTHERSIDE));
		context.waitFor("a word about the music", client -> message(client).startsWith("No music"));
		String message = context.computeOnClient(VersionExtraDiscsGameTest::message);
		LOGGER.info("What a jukebox says without music: {}", message);
		check(message.endsWith("(Lena Raine - otherside)"), "the message should name the disc, but is " + message);
		check(PlayedSounds.takeNames(context, "").isEmpty(), "nothing should play");
		context.runOnServer(server -> takeOut(server, JUKEBOX));
		TestWorld.waitForAnswer(context, 3);
	}

	private static void checkMusic(final ClientGameTestContext context) {
		context.runOnClient(client -> NewerAssetsAccess.replaceMusic("pigstep", OLD_MUSIC_SHA1, OLD_MUSIC_SIZE));
		// Two jukeboxes wait for it, one whose disc is out again before the music comes, and one in a world that the player left since.
		context.runOnClient(client -> {
			WorldClient world = client.theWorld;
			client.theWorld = null;
			client.renderGlobal.playRecord("records.version-extra.pigstep", JUKEBOX.south());
			client.theWorld = world;
			for (BlockPos pos : new BlockPos[] {JUKEBOX, SECOND_JUKEBOX, SECOND_JUKEBOX.east()}) {
				client.renderGlobal.playRecord("records.version-extra.pigstep", pos);
			}
			client.renderGlobal.playRecord(null, SECOND_JUKEBOX.east());
			check(message(client).equals("Getting the music: Lena Raine - Pigstep"), "the jukebox should say what it waits for, not " + message(client));
		});
		check(PlayedSounds.takeNames(context, "").isEmpty(), "nothing should play before the music is there");
		context.waitFor("the music", client -> NewerAssetsAccess.hasMusic("pigstep"));
		context.waitTicks(2);
		checkPlayed(context, 2);
		check(context.computeOnClient(VersionExtraDiscsGameTest::message).equals("Now playing: Lena Raine - Pigstep"),
				"the jukebox should say what it plays");

		// From now on, it plays at once, also for a player who puts the disc in.
		context.runOnServer(server -> putIn(server, JUKEBOX, MusicDisc.PIGSTEP));
		TestWorld.waitForAnswer(context, 3);
		checkPlayed(context, 1);
		check(context.computeOnClient(client -> NewerAssetsAccess.sizeOfMusic("pigstep")) == OLD_MUSIC_SIZE, "the game should read the music");
		context.runOnServer(server -> takeOut(server, JUKEBOX));
		TestWorld.waitForAnswer(context, 3);
		context.runOnClient(client -> NewerAssetsAccess.restoreMusic());
	}

	private static void checkPlayed(final ClientGameTestContext context, final int count) {
		List<ISound> played = PlayedSounds.take(context);
		check(played.size() == count, count + " jukeboxes should play, not " + played.size());
		for (ISound sound : played) {
			check(sound.getSoundLocation().getResourcePath().equals("music_disc.pigstep") && sound.getVolume() == 4.0F, "a jukebox should play its disc");
		}
	}

	private static String message(final Minecraft client) {
		return (String) Internals.get(client.ingameGUI, GuiIngame.class, "recordPlaying");
	}

	private static void putIn(final MinecraftServer server, final BlockPos pos, final MusicDisc disc) {
		EntityPlayerMP player = player(server);
		WorldServer world = world(server);
		world.setBlockState(pos, Blocks.jukebox.getDefaultState());
		ItemStack stack = new ItemStack(ExtraItems.musicDisc(disc));
		player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
		check(player.theItemInWorldManager.activateBlockOrUseItem(player, world, stack, pos, EnumFacing.UP, 0.5F, 1.0F, 0.5F) && stack.stackSize == 0,
				"the disc should go into the jukebox");
		player.inventory.clear();
	}

	private static void takeOut(final MinecraftServer server, final BlockPos pos) {
		WorldServer world = world(server);
		IBlockState state = world.getBlockState(pos);
		check(Blocks.jukebox.onBlockActivated(world, pos, state, player(server), EnumFacing.UP, 0.5F, 1.0F, 0.5F), "the disc should come out");
		check(takeDiscs(world).size() == 1, "the disc should lie on the ground");
		world.setBlockToAir(pos);
	}
}
