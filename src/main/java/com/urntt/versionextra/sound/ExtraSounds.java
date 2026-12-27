package com.urntt.versionextra.sound;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlockSounds;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** The sound events of the mod's content, by the names the newer game gives them. Everyone on the server knows them. */
public final class ExtraSounds {
	public static final String ELYTRA_EQUIP = VersionExtraMod.MOD_ID + ":item.armor.equip_elytra";
	/** These are only heard with urntt/version-forge, which has the sounds of armor. */
	public static final String COPPER_EQUIP = VersionExtraMod.MOD_ID + ":item.armor.equip_copper";
	public static final String NETHERITE_EQUIP = VersionExtraMod.MOD_ID + ":item.armor.equip_netherite";
	public static final String TURTLE_EQUIP = VersionExtraMod.MOD_ID + ":item.armor.equip_turtle";
	public static final String ELYTRA_FLYING = VersionExtraMod.MOD_ID + ":item.elytra.flying";
	public static final String SHIELD_BLOCK = VersionExtraMod.MOD_ID + ":item.shield.block";
	public static final String SHIELD_BREAK = VersionExtraMod.MOD_ID + ":item.shield.break";
	public static final String GRINDSTONE_USE = VersionExtraMod.MOD_ID + ":block.grindstone.use";
	public static final String SMITHING_TABLE_USE = VersionExtraMod.MOD_ID + ":block.smithing_table.use";
	public static final ExtraBlockSounds ANCIENT_DEBRIS_BLOCK = ExtraBlockSounds.of(VersionExtraMod.MOD_ID + ":block.ancient_debris");
	public static final ExtraBlockSounds NETHERITE_BLOCK = ExtraBlockSounds.of(VersionExtraMod.MOD_ID + ":block.netherite_block");
	public static final ExtraBlockSounds AMETHYST_BLOCK = ExtraBlockSounds.withPlacing(VersionExtraMod.MOD_ID + ":block.amethyst_block");
	public static final ExtraBlockSounds AMETHYST_CLUSTER = ExtraBlockSounds.withPlacing(VersionExtraMod.MOD_ID + ":block.amethyst_cluster");
	public static final ExtraBlockSounds SMALL_AMETHYST_BUD = ExtraBlockSounds.withPlacing(VersionExtraMod.MOD_ID + ":block.small_amethyst_bud")
			.steppedOnLike(AMETHYST_CLUSTER);
	public static final ExtraBlockSounds MEDIUM_AMETHYST_BUD = ExtraBlockSounds.withPlacing(VersionExtraMod.MOD_ID + ":block.medium_amethyst_bud")
			.steppedOnLike(AMETHYST_CLUSTER);
	public static final ExtraBlockSounds LARGE_AMETHYST_BUD = ExtraBlockSounds.withPlacing(VersionExtraMod.MOD_ID + ":block.large_amethyst_bud")
			.steppedOnLike(AMETHYST_CLUSTER);
	public static final String AMETHYST_CHIME = VersionExtraMod.MOD_ID + ":block.amethyst_block.chime";
	public static final String BARREL_CLOSE = VersionExtraMod.MOD_ID + ":block.barrel.close";
	public static final String BARREL_OPEN = VersionExtraMod.MOD_ID + ":block.barrel.open";
	public static final String BLAST_FURNACE_CRACKLE = VersionExtraMod.MOD_ID + ":block.blastfurnace.fire_crackle";
	public static final String SMOKER_SMOKE = VersionExtraMod.MOD_ID + ":block.smoker.smoke";
	public static final String CAMPFIRE_CRACKLE = VersionExtraMod.MOD_ID + ":block.campfire.crackle";
	public static final String STONECUTTER_SELECT = VersionExtraMod.MOD_ID + ":ui.stonecutter.select_recipe";
	public static final String STONECUTTER_TAKE = VersionExtraMod.MOD_ID + ":ui.stonecutter.take_result";
	public static final String SHULKER_BOX_CLOSE = VersionExtraMod.MOD_ID + ":block.shulker_box.close";
	public static final String SHULKER_BOX_OPEN = VersionExtraMod.MOD_ID + ":block.shulker_box.open";
	public static final String BUNDLE_DROP = VersionExtraMod.MOD_ID + ":item.bundle.drop_contents";
	public static final String BUNDLE_INSERT = VersionExtraMod.MOD_ID + ":item.bundle.insert";
	public static final String BUNDLE_REFUSE = VersionExtraMod.MOD_ID + ":item.bundle.insert_fail";
	public static final String BUNDLE_REMOVE = VersionExtraMod.MOD_ID + ":item.bundle.remove_one";
	public static final String SPYGLASS_USE = VersionExtraMod.MOD_ID + ":item.spyglass.use";
	public static final String SPYGLASS_STOP = VersionExtraMod.MOD_ID + ":item.spyglass.stop_using";
	public static final String WIND_CHARGE_THROW = VersionExtraMod.MOD_ID + ":entity.wind_charge.throw";
	public static final String WIND_CHARGE_BURST = VersionExtraMod.MOD_ID + ":entity.wind_charge.wind_burst";
	/** Of someone who dies wind charged. */
	public static final String WIND_BURST = VersionExtraMod.MOD_ID + ":entity.breeze.wind_burst";
	public static final ExtraBlockSounds HEAVY_CORE = ExtraBlockSounds.withPlacing(VersionExtraMod.MOD_ID + ":block.heavy_core");
	public static final String MACE_SMASH_AIR = VersionExtraMod.MOD_ID + ":item.mace.smash_air";
	public static final String MACE_SMASH_GROUND = VersionExtraMod.MOD_ID + ":item.mace.smash_ground";
	public static final String MACE_SMASH_GROUND_HEAVY = VersionExtraMod.MOD_ID + ":item.mace.smash_ground_heavy";
	public static final String CROSSBOW_HIT = VersionExtraMod.MOD_ID + ":item.crossbow.hit";
	public static final String CROSSBOW_LOADING_START = VersionExtraMod.MOD_ID + ":item.crossbow.loading_start";
	public static final String CROSSBOW_LOADING_MIDDLE = VersionExtraMod.MOD_ID + ":item.crossbow.loading_middle";
	public static final String CROSSBOW_LOADING_END = VersionExtraMod.MOD_ID + ":item.crossbow.loading_end";
	public static final String CROSSBOW_QUICK_CHARGE_1 = VersionExtraMod.MOD_ID + ":item.crossbow.quick_charge_1";
	public static final String CROSSBOW_QUICK_CHARGE_2 = VersionExtraMod.MOD_ID + ":item.crossbow.quick_charge_2";
	public static final String CROSSBOW_QUICK_CHARGE_3 = VersionExtraMod.MOD_ID + ":item.crossbow.quick_charge_3";
	public static final String CROSSBOW_SHOOT = VersionExtraMod.MOD_ID + ":item.crossbow.shoot";
	public static final String TRIDENT_HIT = VersionExtraMod.MOD_ID + ":item.trident.hit";
	public static final String TRIDENT_HIT_GROUND = VersionExtraMod.MOD_ID + ":item.trident.hit_ground";
	public static final String TRIDENT_RETURN = VersionExtraMod.MOD_ID + ":item.trident.return";
	public static final String TRIDENT_RIPTIDE_1 = VersionExtraMod.MOD_ID + ":item.trident.riptide_1";
	public static final String TRIDENT_RIPTIDE_2 = VersionExtraMod.MOD_ID + ":item.trident.riptide_2";
	public static final String TRIDENT_RIPTIDE_3 = VersionExtraMod.MOD_ID + ":item.trident.riptide_3";
	public static final String TRIDENT_THROW = VersionExtraMod.MOD_ID + ":item.trident.throw";
	public static final String TRIDENT_THUNDER = VersionExtraMod.MOD_ID + ":item.trident.thunder";
	public static final String SPEAR_ATTACK = VersionExtraMod.MOD_ID + ":item.spear.attack";
	public static final String SPEAR_HIT = VersionExtraMod.MOD_ID + ":item.spear.hit";
	public static final String SPEAR_LUNGE_1 = VersionExtraMod.MOD_ID + ":item.spear.lunge_1";
	public static final String SPEAR_LUNGE_2 = VersionExtraMod.MOD_ID + ":item.spear.lunge_2";
	public static final String SPEAR_LUNGE_3 = VersionExtraMod.MOD_ID + ":item.spear.lunge_3";
	public static final String SPEAR_USE = VersionExtraMod.MOD_ID + ":item.spear.use";
	public static final String WOODEN_SPEAR_ATTACK = VersionExtraMod.MOD_ID + ":item.spear_wood.attack";
	public static final String WOODEN_SPEAR_HIT = VersionExtraMod.MOD_ID + ":item.spear_wood.hit";
	public static final String WOODEN_SPEAR_USE = VersionExtraMod.MOD_ID + ":item.spear_wood.use";
	public static final String COBWEB_PLACE = VersionExtraMod.MOD_ID + ":block.cobweb.place";
	public static final String TOTEM_USE = VersionExtraMod.MOD_ID + ":item.totem.use";
	private static final float LOWEST_PITCH = 0.8F;
	private static final float PITCHES = 0.4F;
	private static final float LOWEST_BLOCK_PITCH = 0.9F;
	private static final float BLOCK_PITCHES = 0.1F;

	private ExtraSounds() {
	}

	/** Plays the sound event {@code name} where {@code entity} is, for everyone near on a server. */
	public static void play(final Entity entity, final String name, final float volume, final float pitch) {
		entity.worldObj.playSoundEffect(entity.posX, entity.posY, entity.posZ, name, volume, pitch);
	}

	/** Plays the sound event {@code name} of a block that is used at {@code pos}. */
	public static void playUse(final World world, final BlockPos pos, final String name) {
		world.playSoundEffect(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, name, 1.0F,
				LOWEST_BLOCK_PITCH + world.rand.nextFloat() * BLOCK_PITCHES);
	}

	/** The pitch of blocked hits, broken shields, and bundles, which is another one each time. */
	public static float anyPitch(final Entity entity) {
		return LOWEST_PITCH + entity.worldObj.rand.nextFloat() * PITCHES;
	}
}
