package com.urntt.versionextra.height;

/** How far down and up the blocks of a world go. */
public final class HeightRange {
	/** What 1.8.9 has everywhere. */
	public static final HeightRange OLD = new HeightRange(0, 256);
	/** What the newer game's overworld has. */
	public static final HeightRange NEWER = new HeightRange(-64, 320);

	private final int bottom;
	private final int top;

	/**
	 * Both are multiples of 16. The range always covers the old one, as much of the game counts on it.
	 *
	 * @param bottom the lowest height
	 * @param top the height above the highest one
	 */
	public HeightRange(final int bottom, final int top) {
		this.bottom = Math.min(bottom, 0);
		this.top = Math.max(top, 256);
	}

	public int bottom() {
		return this.bottom;
	}

	public int top() {
		return this.top;
	}

	@Override
	public boolean equals(final Object other) {
		return other instanceof HeightRange && ((HeightRange) other).bottom == this.bottom && ((HeightRange) other).top == this.top;
	}

	@Override
	public int hashCode() {
		return this.bottom * 31 + this.top;
	}

	@Override
	public String toString() {
		return this.bottom + " to " + (this.top - 1);
	}
}
