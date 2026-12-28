package com.urntt.versionextra.potion;

import com.urntt.versionextra.VersionExtraMod;
import com.urntt.versionextra.effect.ExtraEffect;
import com.urntt.versionextra.item.ExtraItems;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.StatCollector;

/**
 * The potions that 1.8.9 lacks ({@code Potions}). They are the game's own potion item, so everything that knows potions
 * knows these too. Which one it is stands in three bits of the metadata that 1.8.9 neither reads nor changes.
 */
public enum ExtraPotion {
	/** Slows down a lot, and protects well. */
	TURTLE_MASTER(1, stack -> stack.getItem() == ExtraItems.TURTLE_HELMET, kind -> {
		int ticks = kind == Kind.LONG ? 800 : 400;
		return Arrays.asList(new PotionEffect(Potion.moveSlowdown.id, ticks, kind == Kind.STRONG ? 5 : 3),
				new PotionEffect(Potion.resistance.id, ticks, kind == Kind.STRONG ? 3 : 2));
	}),
	/** Lets wind burst where someone dies. */
	WIND_CHARGED(2, stack -> stack.getItem() == ExtraItems.BREEZE_ROD, ExtraEffect.WIND_CHARGED),
	/** Leaves cobwebs where someone dies. */
	WEAVING(3, stack -> isBlock(stack, Blocks.web), ExtraEffect.WEAVING),
	/** Leaves slimes where someone dies. */
	OOZING(4, stack -> isBlock(stack, Blocks.slime_block), ExtraEffect.OOZING),
	/** Lets silverfish out when someone is hurt. */
	INFESTED(5, stack -> isBlock(stack, Blocks.stone) && stack.getMetadata() == 0, ExtraEffect.INFESTED);

	private static final int ONLY_TICKS = 3600;
	private static final int NUMBER_SHIFT = 8;
	private static final int NUMBERS = 7;
	/** The bits that 1.8.9 gives its own potions. */
	private static final int AWKWARD = 16;
	private static final int STRONG = 32;
	private static final int LONG = 64;
	private static final int DRINKABLE = 8192;
	private static final int SPLASH = 16384;
	private static final String LONG_NAME = "long_";
	private static final String STRONG_NAME = "strong_";

	private final int number;
	private final Predicate<ItemStack> ingredient;
	private final Function<Kind, List<PotionEffect>> effects;

	ExtraPotion(final int number, final Predicate<ItemStack> ingredient, final Function<Kind, List<PotionEffect>> effects) {
		this.number = number;
		this.ingredient = ingredient;
		this.effects = effects;
	}

	/** One that neither redstone nor glowstone changes. */
	ExtraPotion(final int number, final Predicate<ItemStack> ingredient, final Potion effect) {
		this(number, ingredient, kind -> Collections.singletonList(new PotionEffect(effect.id, ONLY_TICKS)));
	}

	private static boolean isBlock(final ItemStack stack, final Block block) {
		return Block.getBlockFromItem(stack.getItem()) == block;
	}

	/** The one that potions with this {@code metadata} are, or {@code null} for those that 1.8.9 has. */
	public static ExtraPotion of(final int metadata) {
		int number = metadata >> NUMBER_SHIFT & NUMBERS;
		return number == 0 ? null : Arrays.stream(values()).filter(potion -> potion.number == number).findFirst().orElse(null);
	}

	/** What an awkward potion becomes with {@code ingredient}, or {@code null}. */
	public static ExtraPotion madeWith(final ItemStack ingredient) {
		return Arrays.stream(values()).filter(potion -> potion.ingredient.test(ingredient)).findFirst().orElse(null);
	}

	/** Whether the potion {@code metadata} is one that these are made of. */
	public static boolean isAwkward(final int metadata) {
		return (metadata & ~(DRINKABLE | SPLASH)) == AWKWARD;
	}

	/** The metadata of this potion, made of the awkward one {@code metadata}. */
	public int brew(final int metadata) {
		return (ItemPotion.isSplash(metadata) ? SPLASH : DRINKABLE) | this.number << NUMBER_SHIFT;
	}

	/** The one that the newer game calls {@code name} without its namespace, in whichever of its kinds, or {@code null}. */
	public static ExtraPotion named(final String name) {
		return Arrays.stream(values()).filter(potion -> name.equals(potion.id()) || name.equals(LONG_NAME + potion.id())
				|| name.equals(STRONG_NAME + potion.id())).findFirst().orElse(null);
	}

	/** The metadata of the kind of this potion that the newer game calls {@code name}. */
	public int metadata(final boolean isSplash, final String name) {
		return (isSplash ? SPLASH : DRINKABLE) | this.number << NUMBER_SHIFT | (name.startsWith(LONG_NAME) ? LONG : 0)
				| (name.startsWith(STRONG_NAME) ? STRONG : 0);
	}

	/** The metadata of all that the creative inventory shows of this potion. */
	public int[] all() {
		int drinkable = DRINKABLE | this.number << NUMBER_SHIFT;
		int splash = SPLASH | this.number << NUMBER_SHIFT;
		return this.effects(drinkable).equals(this.effects(drinkable | LONG)) ? new int[] {drinkable, splash}
				: new int[] {drinkable, drinkable | LONG, drinkable | STRONG, splash, splash | LONG, splash | STRONG};
	}

	/** What the potion {@code metadata}, which is this one, does. Unlike 1.8.9's, it lasts as long when it is thrown. */
	public List<PotionEffect> effects(final int metadata) {
		List<PotionEffect> effects = this.effects.apply((metadata & STRONG) != 0 ? Kind.STRONG : (metadata & LONG) != 0 ? Kind.LONG : Kind.PLAIN);
		if (ItemPotion.isSplash(metadata)) {
			effects.forEach(effect -> effect.setSplashPotion(true));
		}
		return effects;
	}

	/** 1.8.9 names potions after their first effect, which this puts right. */
	public String rename(final String name, final PotionEffect first) {
		return name.replace(StatCollector.translateToLocal(first.getEffectName() + ".postfix").trim(),
				StatCollector.translateToLocal(this.nameKey()));
	}

	/** Under which key the name of the potion is. */
	public String nameKey() {
		return "potion." + VersionExtraMod.MOD_ID + "." + this.id() + ".postfix";
	}

	/** Under which key the name of arrows that are tipped with this potion is; only urntt/version-forge has such arrows. */
	public String arrowKey() {
		return "item." + VersionExtraMod.MOD_ID + ".tipped_arrow." + this.id();
	}

	private String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** The ways to brew a potion. */
	private enum Kind {
		PLAIN, LONG, STRONG
	}
}
