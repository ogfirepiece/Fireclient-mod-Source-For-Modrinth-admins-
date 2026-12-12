package com.fireclient.mod.client.waypoint;

import com.fireclient.mod.client.config.ModConfig;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Locale;

public final class Waypoints {
	public static final int[] COLORS = {0xFFFF6A1A, 0xFF55FF55, 0xFF55AAFF, 0xFFFF55FF, 0xFFFFFF55, 0xFFFFFFFF};
	private static long lastDeath;

	private Waypoints() {
	}

	public static List<ModConfig.Waypoint> all() {
		ModConfig cfg = ModConfig.get();
		if (cfg.waypoints == null) {
			cfg.waypoints = new java.util.ArrayList<>();
		}
		return cfg.waypoints;
	}

	public static String dimension(Minecraft mc) {
		if (mc.level == null) {
			return "";
		}
		String s = mc.level.dimension().toString();
		int slash = s.lastIndexOf('/');
		int end = s.lastIndexOf(']');
		return slash >= 0 && end > slash ? s.substring(slash + 1, end).trim() : s;
	}

	public static ModConfig.Waypoint add(Minecraft mc, String name, double x, double y, double z, int color) {
		ModConfig.Waypoint w = new ModConfig.Waypoint();
		w.name = name == null || name.isBlank() ? "Waypoint " + (all().size() + 1) : name.trim();
		boolean here = Double.isNaN(x) && Double.isNaN(y) && Double.isNaN(z);
		if (mc.player != null && (here || Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z))) {
			w.x = Double.isNaN(x) ? Math.floor(mc.player.getX()) : x;
			w.y = Double.isNaN(y) ? Math.floor(mc.player.getY()) : y;
			w.z = Double.isNaN(z) ? Math.floor(mc.player.getZ()) : z;
		} else {
			w.x = x;
			w.y = y;
			w.z = z;
		}
		w.dim = dimension(mc);
		w.color = color;
		all().add(w);
		ModConfig.save();
		return w;
	}

	public static void onDeath(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (mc.player == null || now - lastDeath < 5000L) {
			return;
		}
		lastDeath = now;
		ModConfig.Waypoint w = add(mc, "Death", Double.NaN, Double.NaN, Double.NaN, 0xFFFF5555);
		w.name = String.format(Locale.ROOT, "Death (%d, %d, %d)", (int) w.x, (int) w.y, (int) w.z);

		int seen = 0;
		List<ModConfig.Waypoint> list = all();
		for (int i = list.size() - 1; i >= 0; i--) {
			if (list.get(i).name.startsWith("Death (") && ++seen > 5) {
				list.remove(i);
			}
		}
		ModConfig.save();
	}
}
