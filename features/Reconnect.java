package com.fireclient.mod.client.features;

import com.fireclient.mod.FireClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

import java.lang.reflect.Method;

public final class Reconnect {
	private static ServerData last;

	private Reconnect() {
	}

	public static void remember(Minecraft mc) {
		ServerData data = mc.getCurrentServer();
		if (data != null) {
			last = data;
		}
	}

	public static boolean available() {
		return last != null;
	}

	public static void connect(Minecraft mc, Screen parent) {
		if (last == null) {
			return;
		}
		try {
			ServerAddress address = ServerAddress.parseString(last.ip);
			Class<?> connectScreen = Class.forName("net.minecraft.client.gui.screens.ConnectScreen");
			Method best = null;
			for (Method m : connectScreen.getDeclaredMethods()) {
				if (m.getName().equals("startConnecting") && java.lang.reflect.Modifier.isStatic(m.getModifiers())
						&& (best == null || m.getParameterCount() > best.getParameterCount())) {
					best = m;
				}
			}
			if (best == null) {
				throw new NoSuchMethodException("ConnectScreen.startConnecting");
			}
			Class<?>[] types = best.getParameterTypes();
			Object[] args = new Object[types.length];
			for (int i = 0; i < types.length; i++) {
				Class<?> t = types[i];
				if (t.isAssignableFrom(parent.getClass()) && Screen.class.isAssignableFrom(t)) {
					args[i] = parent;
				} else if (t.isAssignableFrom(Minecraft.class)) {
					args[i] = mc;
				} else if (t.isAssignableFrom(ServerAddress.class)) {
					args[i] = address;
				} else if (t.isAssignableFrom(ServerData.class)) {
					args[i] = last;
				} else if (t == boolean.class) {
					args[i] = Boolean.FALSE;
				} else {
					args[i] = null;
				}
			}
			best.setAccessible(true);
			best.invoke(null, args);
		} catch (ReflectiveOperationException | RuntimeException e) {
			FireClientMod.LOGGER.warn("Reconnect failed", e);
		}
	}
}
