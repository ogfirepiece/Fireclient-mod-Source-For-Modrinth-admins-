package com.fireclient.mod.client.ui;

import com.fireclient.mod.FireClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

public final class PartnerServers {
	public record Partner(String name, String ip, String description) {
	}

	public static final List<Partner> LIST = List.of(
			new Partner("VortiqPVP", "Suomismp.xyz", "FireClient partner servers")
	);

	private PartnerServers() {
	}

	public static boolean join(Screen parent, Partner partner) {
		try {
			Minecraft mc = Minecraft.getInstance();
			Class<?> connectClass = Class.forName("net.minecraft.client.gui.screens.ConnectScreen");
			Class<?> addressClass = Class.forName("net.minecraft.client.multiplayer.resolver.ServerAddress");
			Class<?> dataClass = Class.forName("net.minecraft.client.multiplayer.ServerData");

			Object address = addressClass.getMethod("parseString", String.class).invoke(null, partner.ip());

			Object data = null;
			for (Constructor<?> c : dataClass.getConstructors()) {
				Class<?>[] p = c.getParameterTypes();
				if (p.length == 3 && p[0] == String.class && p[1] == String.class) {
					if (p[2].isEnum()) {
						Object type = null;
						for (Object constant : p[2].getEnumConstants()) {
							if (constant.toString().equals("OTHER")) {
								type = constant;
							}
						}
						data = c.newInstance(partner.name(), partner.ip(), type != null ? type : p[2].getEnumConstants()[0]);
					} else if (p[2] == boolean.class) {
						data = c.newInstance(partner.name(), partner.ip(), false);
					}
					if (data != null) {
						break;
					}
				}
			}
			if (data == null) {
				return false;
			}

			Method start = null;
			for (Method m : connectClass.getMethods()) {
				if (m.getName().equals("startConnecting") && java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
					start = m;
					break;
				}
			}
			if (start == null) {
				return false;
			}
			Class<?>[] types = start.getParameterTypes();
			Object[] args = new Object[types.length];
			for (int i = 0; i < types.length; i++) {
				if (types[i].isAssignableFrom(Screen.class) && types[i] != Object.class) {
					args[i] = parent;
				} else if (types[i] == Minecraft.class) {
					args[i] = mc;
				} else if (types[i] == addressClass) {
					args[i] = address;
				} else if (types[i] == dataClass) {
					args[i] = data;
				} else if (types[i] == boolean.class) {
					args[i] = false;
				}
			}
			start.invoke(null, args);
			return true;
		} catch (Throwable t) {
			FireClientMod.LOGGER.warn("Could not auto-join {}", partner.ip(), t);
			return false;
		}
	}
}
