package com.fireclient.mod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import java.lang.reflect.Constructor;

public final class Keys {
	private Keys() {
	}

	public static int code(String name, int fallback) {
		try {
			return InputConstants.class.getField(name).getInt(null);
		} catch (Throwable t) {
			return fallback;
		}
	}

	public static int enter() {
		return code("KEY_RETURN", 257);
	}

	public static int numpadEnter() {
		return code("KEY_NUMPADENTER", 335);
	}

	public static int leftShift() {
		return code("KEY_LSHIFT", 340);
	}

	public static int mouseLeft() {
		return code("MOUSE_BUTTON_LEFT", 0);
	}

	public static int mouseMiddle() {
		return code("MOUSE_BUTTON_MIDDLE", 2);
	}

	public static KeyMapping mapping(String translationKey, String keyConstant, int fallback, KeyMapping.Category category) {
		int key = code(keyConstant, fallback);
		try {
			Class<?> typeClass = Class.forName("com.mojang.blaze3d.platform.InputConstants$Type");
			Object type = null;
			for (String wanted : new String[] {"KEYSYM", "KEYCODE", "KEY"}) {
				for (Object c : typeClass.getEnumConstants()) {
					if (c.toString().equals(wanted)) {
						type = c;
					}
				}
				if (type != null) {
					break;
				}
			}
			if (type == null) {
				for (Object c : typeClass.getEnumConstants()) {
					String n = c.toString().toUpperCase(java.util.Locale.ROOT);
					if (!n.contains("MOUSE") && !n.contains("SCAN")) {
						type = c;
						break;
					}
				}
			}
			for (Constructor<?> ctor : KeyMapping.class.getConstructors()) {
				Class<?>[] p = ctor.getParameterTypes();
				if (p.length == 4 && p[0] == String.class && p[1] == typeClass && p[2] == int.class && p[3] == KeyMapping.Category.class) {
					return (KeyMapping) ctor.newInstance(translationKey, type, key, category);
				}
			}
			throw new IllegalStateException("No matching KeyMapping constructor; found " + java.util.Arrays.toString(KeyMapping.class.getConstructors())
					+ ", key types " + java.util.Arrays.toString(typeClass.getEnumConstants()));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot create key mapping " + translationKey, e);
		}
	}
}
