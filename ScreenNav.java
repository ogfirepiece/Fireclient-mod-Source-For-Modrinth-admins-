package com.fireclient.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Method;

public final class ScreenNav {
	private static Method guiSetScreen;
	private static boolean resolved;

	private ScreenNav() {
	}

	public static void set(Minecraft mc, Screen screen) {
		if (!resolved) {
			resolved = true;
			try {
				Object gui = Minecraft.class.getField("gui").get(mc);
				if (gui != null) {
					for (Method m : gui.getClass().getMethods()) {
						if (m.getName().equals("setScreen") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isAssignableFrom(Screen.class)) {
							guiSetScreen = m;
							break;
						}
					}
				}
			} catch (Throwable ignored) {
			}
		}
		if (guiSetScreen != null) {
			try {
				guiSetScreen.invoke(mc.gui, screen);
				return;
			} catch (Throwable t) {
				guiSetScreen = null;
			}
		}
		try {
			Minecraft.class.getMethod("setScreen", Screen.class).invoke(mc, screen);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot open screen", e);
		}
	}
}
