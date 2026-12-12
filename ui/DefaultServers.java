package com.fireclient.mod.client.ui;

import com.fireclient.mod.FireClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;


public final class DefaultServers {
	private static final String IP = "Soon";
	private static final String NAME = "\u00a76\u2605 \u00a7fVortiqPVP coming soon";
	private static boolean done;

	private DefaultServers() {
	}

	public static void ensure(Minecraft mc) {
		if (done) {
			return;
		}
		done = true;
		try {
			ServerList list = new ServerList(mc);
			list.load();
			for (int i = 0; i < list.size(); i++) {
				if (list.get(i).ip.equalsIgnoreCase(IP)) {
					list.get(i).name = NAME;
					list.save();
					return;
				}
			}
			list.add(new ServerData(NAME, IP, ServerData.Type.OTHER), false);
			for (int i = list.size() - 1; i > 0; i--) {
				list.swap(i, i - 1);
			}
			list.save();
		} catch (Throwable t) {
			FireClientMod.LOGGER.warn("Could not add the default server", t);
		}
	}
}
