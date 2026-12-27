package com.urntt.versionextra.hand;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The hands that urntt/version-forge gives players. This mod is built without it, so its methods are looked up by name;
 * the game test with both mods fails if one of them is gone.
 */
final class VersionForgeHands extends Hands {
	private static final String OFFHAND = "com.urntt.version.hand.Offhand";
	private static final String TWO_HANDED_PLAYER = "com.urntt.version.hand.TwoHandedPlayer";
	private static final String CLIENT_HANDS = "com.urntt.version.client.hand.Hands";
	private static final String DRAWN_HAND = "com.urntt.version.client.hand.DrawnHand";
	private static final MethodType ASKS_PLAYER = MethodType.methodType(boolean.class, EntityPlayer.class);
	private static final MethodType STACK_OF_PLAYER = MethodType.methodType(ItemStack.class, EntityPlayer.class);

	private final MethodHandle applies;
	private final MethodHandle get;
	private final MethodHandle set;
	private final MethodHandle inUse;
	private final MethodHandle usesOffhand;
	private final MethodHandle swingsOffhand;
	private final MethodHandle swung;
	/** Without a client, nobody asks. */
	private final MethodHandle isLeftHanded;
	private final MethodHandle isLeft;
	private final MethodHandle useCount;
	private final MethodHandle swing;

	/** @throws ReflectiveOperationException if the other mod is an unknown version of it */
	VersionForgeHands() throws ReflectiveOperationException {
		this.applies = find(OFFHAND, "applies", ASKS_PLAYER);
		this.get = find(OFFHAND, "get", STACK_OF_PLAYER);
		this.set = find(OFFHAND, "set", MethodType.methodType(void.class, EntityPlayer.class, ItemStack.class));
		this.inUse = find(OFFHAND, "inUse", STACK_OF_PLAYER);
		// A mixin of the other mod adds this one to players.
		this.usesOffhand = MethodHandles.publicLookup().findVirtual(Class.forName(TWO_HANDED_PLAYER), "version$usesOffhand",
				MethodType.methodType(boolean.class)).asType(ASKS_PLAYER);
		this.swingsOffhand = MethodHandles.publicLookup().findVirtual(Class.forName(TWO_HANDED_PLAYER), "version$swingsOffhand",
				MethodType.methodType(boolean.class)).asType(ASKS_PLAYER);
		this.swung = find(OFFHAND, "swung", STACK_OF_PLAYER);
		boolean isClient = FMLCommonHandler.instance().getSide().isClient();
		this.isLeftHanded = isClient ? find(CLIENT_HANDS, "isLeftHanded", MethodType.methodType(boolean.class, EntityLivingBase.class))
				.asType(ASKS_PLAYER) : null;
		this.isLeft = isClient ? find(DRAWN_HAND, "isLeft", MethodType.methodType(boolean.class)) : null;
		this.useCount = isClient ? find(DRAWN_HAND, "useCount", MethodType.methodType(int.class, EntityPlayer.class)) : null;
		this.swing = isClient ? find(DRAWN_HAND, "swing", MethodType.methodType(float.class, EntityPlayer.class, float.class)) : null;
	}

	private static MethodHandle find(final String owner, final String name, final MethodType type) throws ReflectiveOperationException {
		return MethodHandles.publicLookup().findStatic(Class.forName(owner), name, type);
	}

	@Override
	public boolean hasOffhand(final EntityPlayer player) {
		try {
			return (boolean) this.applies.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public ItemStack offhand(final EntityPlayer player) {
		try {
			return (ItemStack) this.get.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public void setOffhand(final EntityPlayer player, final ItemStack stack) {
		try {
			this.set.invokeExact(player, stack);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public boolean usesOffhand(final EntityPlayer player) {
		try {
			return (boolean) this.usesOffhand.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public boolean swingsOffhand(final EntityPlayer player) {
		try {
			return (boolean) this.swingsOffhand.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public ItemStack swung(final EntityPlayer player) {
		try {
			return (ItemStack) this.swung.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public ItemStack used(final EntityPlayer player) {
		try {
			return (ItemStack) this.inUse.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public boolean isLeftHanded(final EntityPlayer player) {
		try {
			return (boolean) this.isLeftHanded.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public boolean drawsLeft() {
		try {
			return (boolean) this.isLeft.invokeExact();
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	public int drawnUseCount(final EntityPlayer player) {
		try {
			return (int) this.useCount.invokeExact(player);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	@Override
	@SideOnly(Side.CLIENT)
	public float drawnSwing(final EntityPlayer player, final float partialTicks) {
		try {
			return (float) this.swing.invokeExact(player, partialTicks);
		} catch (Throwable e) {
			throw failed(e);
		}
	}

	private static RuntimeException failed(final Throwable e) {
		return e instanceof RuntimeException ? (RuntimeException) e : new IllegalStateException(e);
	}
}
