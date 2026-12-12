package com.fireclient.mod.client.features;

import com.fireclient.mod.FireClientMod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class Refl {
	public static final Object FAIL = new Object();
	private static final Set<String> WARNED = new HashSet<>();

	private Refl() {
	}

	private static boolean accepts(Class<?> param, Object arg) {
		if (arg == null) {
			return !param.isPrimitive();
		}
		if (param.isInstance(arg)) {
			return true;
		}
		return (param == int.class && arg instanceof Integer)
				|| (param == long.class && arg instanceof Long)
				|| (param == boolean.class && arg instanceof Boolean)
				|| (param == float.class && arg instanceof Float)
				|| (param == double.class && arg instanceof Double);
	}

	private static Method find(Class<?> type, String name, Object[] args) {
		for (Class<?> c = type; c != null; c = c.getSuperclass()) {
			for (Method m : c.getDeclaredMethods()) {
				if (!m.getName().equals(name) || m.getParameterCount() != args.length) {
					continue;
				}
				Class<?>[] p = m.getParameterTypes();
				boolean ok = true;
				for (int i = 0; i < p.length; i++) {
					if (!accepts(p[i], args[i])) {
						ok = false;
						break;
					}
				}
				if (ok) {
					return m;
				}
			}
		}
		return null;
	}

	public static Object call(Object target, String name, Object... args) {
		if (target == null) {
			return FAIL;
		}
		try {
			Method m = find(target.getClass(), name, args);
			if (m == null) {
				return FAIL;
			}
			m.setAccessible(true);
			Object r = m.invoke(target, args);
			return r == null ? Boolean.TRUE : r;
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce(target.getClass().getSimpleName() + "#" + name, e);
			return FAIL;
		}
	}

	public static Object callStatic(Class<?> type, String name, Object... args) {
		try {
			Method m = find(type, name, args);
			if (m == null) {
				return FAIL;
			}
			m.setAccessible(true);
			Object r = m.invoke(null, args);
			return r == null ? Boolean.TRUE : r;
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce(type.getSimpleName() + "#" + name, e);
			return FAIL;
		}
	}

	public static boolean setBoolField(Object target, boolean value, String... names) {
		for (String name : names) {
			for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
				try {
					Field f = c.getDeclaredField(name);
					if (f.getType() == boolean.class) {
						f.setAccessible(true);
						f.setBoolean(target, value);
						return true;
					}
				} catch (ReflectiveOperationException | RuntimeException ignored) {
				}
			}
		}
		return false;
	}

	public static <T> List<T> items(Object contents, Class<T> type, String... accessors) {
		List<T> out = new ArrayList<>();
		for (String accessor : accessors) {
			Object r = call(contents, accessor);
			if (r == FAIL) {
				continue;
			}
			Iterable<?> it = null;
			if (r instanceof Iterable<?> i) {
				it = i;
			} else if (r instanceof Stream<?> s) {
				it = s.toList();
			}
			if (it != null) {
				for (Object o : it) {
					if (type.isInstance(o)) {
						out.add(type.cast(o));
					}
				}
				return out;
			}
		}
		return out;
	}

	private static void warnOnce(String key, Throwable t) {
		if (WARNED.add(key)) {
			FireClientMod.LOGGER.warn("Reflection call {} failed", key, t);
		}
	}
}
