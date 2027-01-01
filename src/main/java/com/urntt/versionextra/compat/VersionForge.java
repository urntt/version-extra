package com.urntt.versionextra.compat;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.block.ExtraBlocks;
import com.urntt.versionextra.copper.Copper;
import com.urntt.versionextra.crossbow.CrossbowLoad;
import com.urntt.versionextra.effect.ExtraEffect;
import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.horse.HorseArmor;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.mace.ItemMace;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.potion.ExtraPotion;
import com.urntt.versionextra.sound.ExtraSounds;
import com.urntt.versionextra.spear.SpearKind;
import com.urntt.versionextra.trident.ItemTrident;
import com.urntt.versionextra.turtle.ItemTurtleHelmet;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.LogManager;

/**
 * What this mod tells urntt/version-forge, if it is there, and needs of it: that mod knows newer weapon damage, armor
 * toughness, lingering potions, tipped arrows, and glowing, shows status effects in more places, and has commands that
 * reach all heights. Its methods are looked up by name, so that this mod also starts without it.
 */
public final class VersionForge {
	private static final String MOD_ID = "version";
	private static final String EQUIPMENT = "com.urntt.version.combat.OtherEquipment";
	private static final String HEIGHTS = "com.urntt.version.world.WorldHeights";
	private static final String COLUMNS = "com.urntt.version.water.BubbleColumns";
	private static final String EFFECT_PICTURES = "com.urntt.version.client.hud.EffectPictures";
	private static final float NETHERITE_TOUGHNESS = 3.0F;

	/** Makes a splash potion linger; {@code null} without the other mod. */
	private static MethodHandle lingering;
	/** Makes someone glow; {@code null} without the other mod. */
	private static MethodHandle glow;
	/** Gives an arrow the potion of an item; {@code null} without the other mod. */
	private static MethodHandle tip;
	/** Gives someone what the potion of an arrow does; {@code null} without the other mod. */
	private static MethodHandle affect;

	/** Lets a player's attack charge again; {@code null} without the other mod. */
	private static MethodHandle recover;
	/** Whether someone wears boots for hot ground; {@code null} without the other mod. */
	private static MethodHandle standsHeat;

	private VersionForge() {
	}

	/** Called when all items exist. */
	public static void register() {
		if (Loader.isModLoaded(MOD_ID)) {
			addEquipment();
			setBottoms();
			addColumns();
		}
	}

	private static void addEquipment() {
		try {
			MethodHandle addWeapon = find(EQUIPMENT, "addWeapon", void.class, Item.class, double.class);
			MethodHandle addWeaponSpeed = find(EQUIPMENT, "addWeaponSpeed", void.class, Item.class, double.class);
			MethodHandle addArmor = find(EQUIPMENT, "addArmor", void.class, ItemArmor.ArmorMaterial.class, float.class, float.class, String.class);
			MethodHandle addHorseArmor = find(EQUIPMENT, "addHorseArmor", void.class, int.class, float.class);
			MethodHandle addArrowNames = find(EQUIPMENT, "addArrowNames", void.class, IntFunction.class);
			MethodHandle addTwoHanded = find(EQUIPMENT, "addTwoHanded", void.class, Item.class, Predicate.class);
			lingering = find(EQUIPMENT, "lingering", ItemStack.class, ItemStack.class);
			glow = find(EQUIPMENT, "glow", void.class, EntityLivingBase.class, int.class);
			tip = find(EQUIPMENT, "tip", void.class, EntityArrow.class, ItemStack.class);
			affect = find(EQUIPMENT, "affect", void.class, EntityArrow.class, EntityLivingBase.class);
			recover = find(EQUIPMENT, "recover", void.class, EntityPlayer.class);
			standsHeat = find(EQUIPMENT, "standsHeat", boolean.class, EntityLivingBase.class);
			addArrowNames.invokeExact((IntFunction<String>) VersionForge::arrowKey);
			// What 26.4.1's weapons add to the damage of an empty hand.
			addWeapon.invokeExact(ExtraItems.NETHERITE_SWORD, 7.0);
			addWeapon.invokeExact(ExtraItems.NETHERITE_AXE, 9.0);
			addWeapon.invokeExact(ExtraItems.NETHERITE_PICKAXE, 5.0);
			addWeapon.invokeExact(ExtraItems.NETHERITE_SHOVEL, 5.5);
			addWeapon.invokeExact(ExtraItems.COPPER_SWORD, 4.0);
			addWeapon.invokeExact(ExtraItems.COPPER_AXE, 8.0);
			addWeapon.invokeExact(ExtraItems.COPPER_PICKAXE, 2.0);
			addWeapon.invokeExact(ExtraItems.COPPER_SHOVEL, 2.5);
			addWeapon.invokeExact(ExtraItems.MACE, ItemMace.DAMAGE);
			addWeaponSpeed.invokeExact(ExtraItems.MACE, ItemMace.SLOWER);
			addWeapon.invokeExact(ExtraItems.TRIDENT, ItemTrident.DAMAGE);
			addWeaponSpeed.invokeExact(ExtraItems.TRIDENT, ItemTrident.SLOWER);
			for (SpearKind kind : SpearKind.values()) {
				addWeapon.invokeExact(ExtraItems.spear(kind), (double) kind.material().getDamageVsEntity());
				addWeaponSpeed.invokeExact(ExtraItems.spear(kind), kind.slower());
			}
			addTwoHanded.invokeExact(ExtraItems.CROSSBOW, (Predicate<ItemStack>) CrossbowLoad::isLoaded);
			addArmor.invokeExact(Netherite.ARMOR, NETHERITE_TOUGHNESS, (float) Netherite.RESISTANCE, ExtraSounds.NETHERITE_EQUIP);
			addArmor.invokeExact(Copper.ARMOR, 0.0F, 0.0F, ExtraSounds.COPPER_EQUIP);
			addArmor.invokeExact(ItemTurtleHelmet.MATERIAL, 0.0F, 0.0F, ExtraSounds.TURTLE_EQUIP);
			addHorseArmor.invokeExact(HorseArmor.NETHERITE.index(), NETHERITE_TOUGHNESS);
		} catch (ReflectiveOperationException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("This version of urntt/version-forge does not fit, so it treats netherite"
					+ " and copper as another mod's, and neither dragon's breath nor spectral arrows do anything", e);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	private static MethodHandle find(final String owner, final String name, final Class<?> result, final Class<?>... arguments)
			throws ReflectiveOperationException {
		return MethodHandles.publicLookup().findStatic(Class.forName(owner), name, MethodType.methodType(result, arguments));
	}

	private static void setBottoms() {
		try {
			MethodHandle setBottoms = find(HEIGHTS, "setBottoms", void.class, ToIntFunction.class);
			setBottoms.invokeExact((ToIntFunction<World>) Heights::bottom);
		} catch (ReflectiveOperationException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("This version of urntt/version-forge does not fit, so its commands do not"
					+ " reach below 0", e);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	private static void addColumns() {
		try {
			MethodHandle addPulling = find(COLUMNS, "addPulling", void.class, Block.class);
			addPulling.invokeExact(ExtraBlocks.MAGMA_BLOCK);
		} catch (ReflectiveOperationException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("This version of urntt/version-forge does not fit, so there are no bubble"
					+ " columns above magma", e);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	/** Called on clients: that mod shows status effects in more places than the game, and draws their pictures itself. */
	public static void addEffectPictures() {
		if (!Loader.isModLoaded(MOD_ID)) {
			return;
		}
		try {
			MethodHandle add = find(EFFECT_PICTURES, "add", void.class, Potion.class, ResourceLocation.class);
			for (ExtraEffect effect : ExtraEffect.all()) {
				add.invokeExact((Potion) effect, effect.icon());
			}
			ExtraEffect.drawElsewhere();
		} catch (ReflectiveOperationException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("This version of urntt/version-forge does not fit, so it shows status effects"
					+ " without pictures", e);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	/** What {@code splash}, a splash potion, becomes with dragon's breath, or {@code null} if there are no lingering potions. */
	public static ItemStack lingering(final ItemStack splash) {
		if (lingering == null) {
			return null;
		}
		try {
			return (ItemStack) lingering.invokeExact(splash);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	private static String arrowKey(final int potion) {
		ExtraPotion extra = ExtraPotion.of(potion);
		return extra == null ? null : extra.arrowKey();
	}

	/** Makes {@code entity} glow for {@code ticks} on servers with the other mod whose glowing is as in the newer game. */
	public static void glow(final EntityLivingBase entity, final int ticks) {
		if (glow == null) {
			return;
		}
		try {
			glow.invokeExact(entity, ticks);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	/** Lets {@code arrow} carry the potion of {@code ammunition}, if that is a tipped arrow of the other mod. */
	public static void tip(final EntityArrow arrow, final ItemStack ammunition) {
		if (tip == null) {
			return;
		}
		try {
			tip.invokeExact(arrow, ammunition);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	/** Gives {@code victim}, whom {@code arrow} hurt, what the potion of the arrow does, if it has one. */
	public static void affect(final EntityArrow arrow, final EntityLivingBase victim) {
		if (affect == null) {
			return;
		}
		try {
			affect.invokeExact(arrow, victim);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	/** Lets the attack of {@code player}, which that mod knows nothing about, charge again. */
	public static void recover(final EntityPlayer player) {
		if (recover == null) {
			return;
		}
		try {
			recover.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	/** Whether the boots of {@code walker} are enchanted with Frost Walker, which the other mod has, and lets no hot ground hurt them. */
	public static boolean standsHeat(final EntityLivingBase walker) {
		if (standsHeat == null) {
			return false;
		}
		try {
			return (boolean) standsHeat.invokeExact(walker);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	private static RuntimeException failed(final Throwable e) {
		return e instanceof RuntimeException ? (RuntimeException) e : new IllegalStateException(e);
	}
}
