package com.urntt.versionextra.trim;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** The trim of a piece of armor, stored in its data as the newer game did before it had components. */
public final class ArmorTrim {
	private static final String TRIM = "Trim";
	private static final String MATERIAL = "material";
	private static final String PATTERN = "pattern";
	private static final String NAMESPACE = "minecraft:";
	private static final int COMPOUND = 10;

	private final TrimMaterial material;
	private final TrimPattern pattern;

	public ArmorTrim(final TrimMaterial material, final TrimPattern pattern) {
		this.material = material;
		this.pattern = pattern;
	}

	public TrimMaterial material() {
		return this.material;
	}

	public TrimPattern pattern() {
		return this.pattern;
	}

	/** The trim on {@code stack}, or {@code null} if there is none that the mod knows. */
	public static ArmorTrim of(final ItemStack stack) {
		if (stack == null || !stack.hasTagCompound() || !stack.getTagCompound().hasKey(TRIM, COMPOUND)) {
			return null;
		}
		NBTTagCompound data = stack.getTagCompound().getCompoundTag(TRIM);
		TrimMaterial material = TrimMaterial.of(name(data, MATERIAL));
		TrimPattern pattern = TrimPattern.of(name(data, PATTERN));
		return material == null || pattern == null ? null : new ArmorTrim(material, pattern);
	}

	private static String name(final NBTTagCompound data, final String key) {
		String name = data.getString(key);
		return name.startsWith(NAMESPACE) ? name.substring(NAMESPACE.length()) : name;
	}

	/** Puts the trim on {@code stack}, in place of another one. */
	public void putOn(final ItemStack stack) {
		NBTTagCompound data = new NBTTagCompound();
		data.setString(MATERIAL, NAMESPACE + this.material.id());
		data.setString(PATTERN, NAMESPACE + this.pattern.id());
		stack.setTagInfo(TRIM, data);
	}

	@Override
	public boolean equals(final Object other) {
		return other instanceof ArmorTrim && ((ArmorTrim) other).material == this.material && ((ArmorTrim) other).pattern == this.pattern;
	}

	@Override
	public int hashCode() {
		return this.material.ordinal() * TrimPattern.values().length + this.pattern.ordinal();
	}
}
