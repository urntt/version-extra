package com.urntt.versionextra.gametest;

import com.viaversion.viaforge.common.ViaForgeCommon;
import com.viaversion.viaversion.api.connection.StorableObject;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.Set;
import net.minecraft.client.network.NetHandlerPlayClient;

/** Uses ViaForge's own classes; only loaded while ViaForge is installed. */
final class ViaForgeConnections {
	private ViaForgeConnections() {
	}

	/** Chooses the version of the servers the player joins, by the name ViaForge lists it with, as on its screen. */
	static void chooseVersion(final String name) {
		ProtocolVersion version = ProtocolVersion.getClosest(name);
		ClientGameTestContext.check(version != null, "ViaForge should know the version " + name);
		ViaForgeCommon.getManager().setTargetVersion(version);
	}

	/** How many chunks the mod believes to have sent with what lies outside 1.8.9's heights. */
	static int farChunks(final NetHandlerPlayClient connection) {
		UserConnection user = connection.getNetworkManager().channel().attr(ViaForgeCommon.VF_VIA_USER).get();
		for (StorableObject stored : user.getStoredObjects().values()) {
			if (stored.getClass().getSimpleName().equals("FarLight")) {
				return ((Set<?>) Internals.get(stored, stored.getClass(), "sent")).size();
			}
		}
		return 0;
	}
}
