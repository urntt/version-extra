package com.urntt.versionextra.spear;

import com.urntt.versionextra.copper.Copper;
import com.urntt.versionextra.netherite.Netherite;
import com.urntt.versionextra.sound.ExtraSounds;
import java.util.function.Supplier;
import net.minecraft.item.Item;

/**
 * What spears of each material can do ({@code Items} and {@code Item.Properties.spear}): how long a stab takes, and for how long and
 * from which speed on a held spear unseats, pushes, and hurts whom it touches. Speeds are in blocks per second.
 */
public enum SpearKind {
	WOODEN("wooden", () -> Item.ToolMaterial.WOOD, 0.65F, 0.7F, 0.75F, 5.0F, 14.0F, 10.0F, 15.0F),
	STONE("stone", () -> Item.ToolMaterial.STONE, 0.75F, 0.82F, 0.7F, 4.5F, 13.0F, 9.0F, 13.75F),
	COPPER("copper", () -> Copper.TOOLS, 0.85F, 0.82F, 0.65F, 4.0F, 12.0F, 8.25F, 12.5F),
	IRON("iron", () -> Item.ToolMaterial.IRON, 0.95F, 0.95F, 0.6F, 2.5F, 11.0F, 6.75F, 11.25F),
	GOLDEN("golden", () -> Item.ToolMaterial.GOLD, 0.95F, 0.7F, 0.7F, 3.5F, 13.0F, 8.5F, 13.75F),
	DIAMOND("diamond", () -> Item.ToolMaterial.EMERALD, 1.05F, 1.075F, 0.5F, 3.0F, 10.0F, 6.5F, 10.0F),
	NETHERITE("netherite", () -> Netherite.TOOLS, 1.15F, 1.2F, 0.4F, 2.5F, 9.0F, 5.5F, 8.75F);

	/** From which speed on every spear pushes. */
	static final double PUSHING_SPEED = 5.1F;
	/** How much faster than its victim whoever holds the spear has to be to hurt them. */
	static final double HURTING_SPEED = 4.6F;
	private static final float TICKS_PER_SECOND = 20.0F;
	private static final String ITEM = "_spear";

	private final String name;
	private final Supplier<Item.ToolMaterial> material;
	private final float stabSeconds;
	private final float damagePerSpeed;
	private final int delay;
	private final int unseating;
	private final double unseatingSpeed;
	private final int pushing;
	private final int hurting;

	SpearKind(final String name, final Supplier<Item.ToolMaterial> material, final float stabSeconds, final float damagePerSpeed,
			final float delay, final float unseating, final float unseatingSpeed, final float pushing, final float hurting) {
		this.name = name;
		this.material = material;
		this.stabSeconds = stabSeconds;
		this.damagePerSpeed = damagePerSpeed;
		this.delay = ticks(delay);
		this.unseating = ticks(unseating);
		this.unseatingSpeed = unseatingSpeed;
		this.pushing = ticks(pushing);
		this.hurting = ticks(hurting);
	}

	private static int ticks(final float seconds) {
		return (int) (seconds * TICKS_PER_SECOND);
	}

	/** The name of the item. */
	public String item() {
		return this.name + ITEM;
	}

	public Item.ToolMaterial material() {
		return this.material.get();
	}

	/** How long a stab takes, and until the next one is possible. */
	float stabSeconds() {
		return this.stabSeconds;
	}

	/** For how many ticks the arm of a stab moves. */
	public int swingTicks() {
		return ticks(this.stabSeconds);
	}

	/** By how many attacks a second it is slower than an empty hand. */
	public double slower() {
		return 4.0 - 1.0F / this.stabSeconds;
	}

	/** What a held spear adds to its damage for each block per second. */
	float damagePerSpeed() {
		return this.damagePerSpeed;
	}

	/** How many ticks it takes until a held spear does anything. All others count from there on. */
	public int delay() {
		return this.delay;
	}

	/** For how many ticks a held spear throws riders off. */
	public int unseating() {
		return this.unseating;
	}

	double unseatingSpeed() {
		return this.unseatingSpeed;
	}

	/** For how many ticks a held spear pushes. */
	public int pushing() {
		return this.pushing;
	}

	/** For how many ticks a held spear hurts. */
	public int hurting() {
		return this.hurting;
	}

	/** The sound of holding it out. */
	String useSound() {
		return this == WOODEN ? ExtraSounds.WOODEN_SPEAR_USE : ExtraSounds.SPEAR_USE;
	}

	/** The sound of a stab. */
	String stabSound() {
		return this == WOODEN ? ExtraSounds.WOODEN_SPEAR_ATTACK : ExtraSounds.SPEAR_ATTACK;
	}

	/** The sound of a stab, or of a held spear, that hits someone. */
	public String hitSound() {
		return this == WOODEN ? ExtraSounds.WOODEN_SPEAR_HIT : ExtraSounds.SPEAR_HIT;
	}
}
