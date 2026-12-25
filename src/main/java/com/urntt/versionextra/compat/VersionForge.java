package com.urntt.versionextra.compat;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.height.Heights;
import com.urntt.versionextra.item.ExtraItems;
import com.urntt.versionextra.netherite.ItemNetheriteHorseArmor;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.sound.ExtraSounds;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.ToIntFunction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.LogManager;

/**
 * What this mod tells urntt/version-forge, if it is there, and needs of it: that mod knows newer weapon damage, armor
 * toughness, and lingering potions, and has commands that reach all heights. Its methods are looked up by name, so that
 * this mod also starts without it.
 */
public final class VersionForge {
	private static final String MOD_ID = "version";
	private static final String EQUIPMENT = "com.urntt.version.combat.OtherEquipment";
	private static final String HEIGHTS = "com.urntt.version.world.WorldHeights";
	/** What 26.4.1's netherite weapons add to the damage of an empty hand. */
	private static final double SWORD = 7.0;
	private static final double AXE = 9.0;
	private static final double PICKAXE = 5.0;
	private static final double SHOVEL = 5.5;
	private static final float TOUGHNESS = 3.0F;

	/** Makes a splash potion linger; {@code null} without the other mod. */
	private static MethodHandle lingering;

	private VersionForge() {
	}

	/** Called when all items exist. */
	public static void register() {
		if (Loader.isModLoaded(MOD_ID)) {
			addEquipment();
			setBottoms();
		}
	}

	private static void addEquipment() {
		try {
			MethodHandle addWeapon = find(EQUIPMENT, "addWeapon", void.class, Item.class, double.class);
			MethodHandle addArmor = find(EQUIPMENT, "addArmor", void.class, ItemArmor.ArmorMaterial.class, float.class, float.class, String.class);
			MethodHandle addHorseArmor = find(EQUIPMENT, "addHorseArmor", void.class, int.class, float.class);
			lingering = find(EQUIPMENT, "lingering", ItemStack.class, ItemStack.class);
			addWeapon.invokeExact(ExtraItems.NETHERITE_SWORD, SWORD);
			addWeapon.invokeExact(ExtraItems.NETHERITE_AXE, AXE);
			addWeapon.invokeExact(ExtraItems.NETHERITE_PICKAXE, PICKAXE);
			addWeapon.invokeExact(ExtraItems.NETHERITE_SHOVEL, SHOVEL);
			addArmor.invokeExact(Netherite.ARMOR, TOUGHNESS, (float) Netherite.RESISTANCE, ExtraSounds.NETHERITE_EQUIP);
			addHorseArmor.invokeExact(ItemNetheriteHorseArmor.INDEX, TOUGHNESS);
		} catch (ReflectiveOperationException e) {
			LogManager.getLogger(VersionExtraMod.MOD_ID).error("This version of urntt/version-forge does not fit, so it treats netherite"
					+ " as another mod's and dragon's breath does nothing", e);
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

	private static RuntimeException failed(final Throwable e) {
		return e instanceof RuntimeException ? (RuntimeException) e : new IllegalStateException(e);
	}
}
