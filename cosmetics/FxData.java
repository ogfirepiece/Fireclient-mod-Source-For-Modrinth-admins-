package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.client.cosmetics.geo.GeoAnim;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FxData {
	public UUID uuid;
	public boolean self;
	public boolean crouching;
	public boolean fallFlying;
	public boolean invisible;
	public boolean moving;
	public String wing;
	public String hat;

	public GeoAnim emote;
	public double emoteSeconds;

	public static float readFloat(Object o, String field, float fallback) {
		try {
			return o.getClass().getField(field).getFloat(o);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return fallback;
		}
	}

	public static int readInt(Object o, String field, int fallback) {
		try {
			return o.getClass().getField(field).getInt(o);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return fallback;
		}
	}

	public static Object readObject(Object o, String field) {
		try {
			return o.getClass().getField(field).get(o);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	public static void writeObject(Object o, String field, Object value) {
		try {
			o.getClass().getField(field).set(o, value);
		} catch (ReflectiveOperationException | RuntimeException ignored) {
		}
	}

	private static final Map<UUID, double[]> LAST = new HashMap<>();

	public static FxData of(Avatar avatar) {
		FxData d = new FxData();
		d.uuid = avatar.getUUID();
		Minecraft mc = Minecraft.getInstance();
		d.self = mc.player != null && d.uuid.equals(mc.player.getUUID());
		d.crouching = avatar.isCrouching();
		d.fallFlying = avatar.isFallFlying();
		d.invisible = avatar.isInvisible();

		long now = System.currentTimeMillis();
		double x = avatar.getX();
		double z = avatar.getZ();
		double[] last = LAST.get(d.uuid);
		if (last == null) {
			last = new double[] {x, z, 0};
			LAST.put(d.uuid, last);
		}
		double dist = Math.sqrt((x - last[0]) * (x - last[0]) + (z - last[1]) * (z - last[1]));
		if (dist > 0.004) {
			last[0] = x;
			last[1] = z;
			if (dist > 0.03) {
				last[2] = now;
			}
		}
		d.moving = now - (long) last[2] < 350L;
		if (LAST.size() > 400) {
			LAST.clear();
		}

		d.wing = Wings.wingFor(d.uuid, d.self);
		d.hat = Hats3d.hatFor(d.uuid, d.self);
		Emotes.fill(d);
		return d;
	}
}
