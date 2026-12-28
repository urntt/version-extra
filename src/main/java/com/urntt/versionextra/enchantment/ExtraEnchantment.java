package com.urntt.versionextra.enchantment;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.crossbow.ItemCrossbow;
import com.urntt.versionextra.mace.ItemMace;
import com.urntt.versionextra.spear.ItemSpear;
import com.urntt.versionextra.trident.Impaling;
import com.urntt.versionextra.trident.ItemTrident;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentDamage;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** The enchantments of the mod's weapons, with the numbers of the newer release's files. */
public final class ExtraEnchantment extends Enchantment {
	private static final List<ExtraEnchantment> ALL = new ArrayList<>();
	private static final Predicate<Item> MACES = item -> item instanceof ItemMace;
	private static final Predicate<Item> CROSSBOWS = item -> item instanceof ItemCrossbow;
	private static final Predicate<Item> TRIDENTS = item -> item instanceof ItemTrident;
	private static final Predicate<Item> SPEARS = item -> item instanceof ItemSpear;

	/** More damage for each block that the holder of a mace fell. */
	public static final ExtraEnchantment DENSITY = new ExtraEnchantment(75, "density", MACES, 5, 5).costs(5, 25, 8).harms();
	/** Armor helps less against a mace. */
	public static final ExtraEnchantment BREACH = new ExtraEnchantment(76, "breach", MACES, 2, 4).costs(15, 65, 9).harms();
	/** Throws the holder of a mace up again. */
	public static final ExtraEnchantment WIND_BURST = new ExtraEnchantment(77, "wind_burst", MACES, 2, 3).costs(15, 65, 9).onlyGiven();

	/** A crossbow shoots two more. */
	public static final ExtraEnchantment MULTISHOT = new ExtraEnchantment(72, "multishot", CROSSBOWS, 2, 1).costs(20, 50, 0);
	/** Loads a crossbow faster. */
	public static final ExtraEnchantment QUICK_CHARGE = new ExtraEnchantment(73, "quick_charge", CROSSBOWS, 5, 3).costs(12, 50, 20).cappedAt(50);
	/** Lets the arrows of a crossbow go through entities. */
	public static final ExtraEnchantment PIERCING = new ExtraEnchantment(74, "piercing", CROSSBOWS, 10, 4).costs(1, 50, 10).cappedAt(50)
			.excludes(MULTISHOT);
	/** Lets a thrown trident come back. */
	public static final ExtraEnchantment LOYALTY = new ExtraEnchantment(65, "loyalty", TRIDENTS, 5, 3).costs(12, 50, 7).cappedAt(50);
	/** More damage to what lives in water. */
	public static final ExtraEnchantment IMPALING = new ExtraEnchantment(66, "impaling", TRIDENTS, 2, 5).costs(1, 21, 8).harms();
	/** Throws the holder of a trident instead of the trident. */
	public static final ExtraEnchantment RIPTIDE = new ExtraEnchantment(67, "riptide", TRIDENTS, 2, 3).costs(17, 50, 7).cappedAt(50)
			.excludes(LOYALTY);
	/** Calls lightning to whom a trident hits. */
	public static final ExtraEnchantment CHANNELING = new ExtraEnchantment(68, "channeling", TRIDENTS, 1, 1).costs(25, 50, 0).excludes(RIPTIDE);

	/** Throws whoever stabs with a spear ahead. */
	public static final ExtraEnchantment LUNGE = new ExtraEnchantment(78, "lunge", SPEARS, 5, 3).costs(5, 25, 8);

	private final String id;
	private final Predicate<Item> items;
	private final int maxLevel;
	private int leastCost;
	private int mostCost;
	private int costPerLevel;
	private int cap = Integer.MAX_VALUE;
	private boolean isHarming;
	private boolean isOnlyGiven;
	/** What an item cannot have besides this one. */
	private final List<Enchantment> excluded = new ArrayList<>();

	private ExtraEnchantment(final int id, final String name, final Predicate<Item> items, final int weight, final int maxLevel) {
		super(free(id), new ResourceLocation(name), weight, EnumEnchantmentType.WEAPON);
		this.setName(VersionExtraMod.MOD_ID + "." + name);
		this.id = name;
		this.items = items;
		this.maxLevel = maxLevel;
		ALL.add(this);
	}

	/** Another mod may already have the number. */
	private static int free(final int wanted) {
		int id = wanted;
		while (getEnchantmentById(id) != null) {
			id++;
		}
		return id;
	}

	/** What an enchanting table asks at least and at most for the first level, and how much more for each further one. */
	private ExtraEnchantment costs(final int least, final int most, final int perLevel) {
		this.leastCost = least;
		this.mostCost = most;
		this.costPerLevel = perLevel;
		return this;
	}

	/** What enchanting tables ask at most is the same for each level. */
	private ExtraEnchantment cappedAt(final int most) {
		this.cap = most;
		return this;
	}

	/** No item can have both. */
	private ExtraEnchantment excludes(final ExtraEnchantment other) {
		this.excluded.add(other);
		other.excluded.add(this);
		return this;
	}

	/** An item can only have one of those that raise its damage. */
	private ExtraEnchantment harms() {
		this.isHarming = true;
		return this;
	}

	/** Neither enchanting tables nor villagers have it. */
	private ExtraEnchantment onlyGiven() {
		this.isOnlyGiven = true;
		return this;
	}

	/** Loads this class and so registers the enchantments. */
	public static void register() {
	}

	public static List<ExtraEnchantment> all() {
		return Collections.unmodifiableList(ALL);
	}

	/** What the newer game calls it, without its namespace. */
	public String id() {
		return this.id;
	}

	/** The level that {@code stack} has, or 0. */
	public int level(final ItemStack stack) {
		return stack == null ? 0 : EnchantmentHelper.getEnchantmentLevel(this.effectId, stack);
	}

	/** Those that librarians sell. */
	public static List<ExtraEnchantment> traded() {
		return ALL.stream().filter(enchantment -> !enchantment.isOnlyGiven).collect(Collectors.toList());
	}

	/** Adds to {@code found}, which is {@code null} for nothing, what {@code stack} can also get for {@code cost} at a table. */
	public static Map<Integer, EnchantmentData> addTo(final Map<Integer, EnchantmentData> found, final int cost, final ItemStack stack) {
		Map<Integer, EnchantmentData> all = found;
		for (ExtraEnchantment enchantment : traded()) {
			for (int level = 1; level <= enchantment.maxLevel; level++) {
				if (cost >= enchantment.getMinEnchantability(level) && cost <= enchantment.getMaxEnchantability(level)
						&& (enchantment.canApplyAtEnchantingTable(stack) || stack.getItem() == Items.book)) {
					all = all == null ? new HashMap<>() : all;
					all.put(enchantment.effectId, new EnchantmentData(enchantment, level));
				}
			}
		}
		return all;
	}

	/** Adds the books of what {@code item} takes to {@code stacks}: those of the greatest levels, or {@code areAll} of them. */
	public static void addBooks(final Item item, final List<ItemStack> stacks, final boolean areAll) {
		for (ExtraEnchantment enchantment : ALL) {
			for (int level = areAll ? 1 : enchantment.maxLevel; enchantment.items.test(item) && level <= enchantment.maxLevel; level++) {
				stacks.add(Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(enchantment, level)));
			}
		}
	}

	@Override
	public int getMaxLevel() {
		return this.maxLevel;
	}

	@Override
	public int getMinEnchantability(final int level) {
		return this.leastCost + this.costPerLevel * (level - 1);
	}

	@Override
	public int getMaxEnchantability(final int level) {
		return Math.min(this.mostCost + this.costPerLevel * (level - 1), this.cap);
	}

	/** The game asks for it when a player hits something. */
	@Override
	public float calcDamageByCreature(final int level, final EnumCreatureAttribute creature) {
		return this == IMPALING ? Impaling.bonus(level) : 0.0F;
	}

	@Override
	public boolean canApplyAtEnchantingTable(final ItemStack stack) {
		return this.items.test(stack.getItem());
	}

	@Override
	public boolean canApplyTogether(final Enchantment other) {
		return this != other && !this.excluded.contains(other) && !(this.isHarming && (other instanceof EnchantmentDamage
				|| other instanceof ExtraEnchantment && ((ExtraEnchantment) other).isHarming));
	}
}
