package com.fireclient.mod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;

public final class HoldKey {
	private static Method isKeyDown;
	private static boolean resolved;

	private HoldKey() {
	}

	public static int code(KeyMapping mapping, int fallback) {
		try {
			Object key = InputConstants.class.getMethod("getKey", String.class).invoke(null, mapping.saveString());
			return (int) key.getClass().getMethod("getValue").invoke(key);
		} catch (Throwable t) {
			return fallback;
		}
	}

	public static Boolean down(int code) {
		try {
			if (!resolved) {
				resolved = true;
				for (Method m : InputConstants.class.getMethods()) {
					if (m.getName().equals("isKeyDown") && m.getParameterCount() == 2 && m.getParameterTypes()[1] == int.class) {
						isKeyDown = m;
						break;
					}
				}
			}
			if (isKeyDown == null) {
				return null;
			}
			Object window = Minecraft.getInstance().getWindow();
			Object first = window;
			if (isKeyDown.getParameterTypes()[0] == long.class) {
				first = window.getClass().getMethod("handle").invoke(window);
			}
			return (Boolean) isKeyDown.invoke(null, first, code);
		} catch (Throwable t) {
			return null;
		}
	}
}
