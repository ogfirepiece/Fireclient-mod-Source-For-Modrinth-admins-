package com.fireclient.mod.client.cosmetics.geo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GeoAnim {
	private static final class Key {
		double time;
		Molang.Expr[] pre;
		Molang.Expr[] post;
		boolean smooth;
	}

	private static final class Track {
		final List<Key> keys = new ArrayList<>();
	}

	private static final class Channels {
		Track rot;
		Track pos;
	}

	public final String name;
	public final double length;

	public final boolean loop;
	private final Map<String, Channels> bones = new LinkedHashMap<>();

	private GeoAnim(String name, double length, boolean loop) {
		this.name = name;
		this.length = length;
		this.loop = loop;
	}

	public boolean hasBone(String bone) {
		return bones.containsKey(bone);
	}

	public java.util.Set<String> boneNames() {
		return bones.keySet();
	}

	public static Map<String, GeoAnim> parseAll(JsonObject root) {
		Map<String, GeoAnim> out = new LinkedHashMap<>();
		if (root == null || !root.has("animations") || !root.get("animations").isJsonObject()) {
			return out;
		}
		for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("animations").entrySet()) {
			try {
				out.put(e.getKey(), parse(e.getKey(), e.getValue().getAsJsonObject()));
			} catch (RuntimeException ex) {
			}
		}
		return out;
	}

	private static GeoAnim parse(String name, JsonObject o) {
		double length = o.has("animation_length") ? o.get("animation_length").getAsDouble() : 0.0;
		boolean loop = false;
		if (o.has("loop")) {
			JsonElement l = o.get("loop");
			loop = l.isJsonPrimitive() && l.getAsJsonPrimitive().isBoolean() && l.getAsBoolean();
		}
		GeoAnim a = new GeoAnim(name, length, loop);
		if (o.has("bones") && o.get("bones").isJsonObject()) {
			for (Map.Entry<String, JsonElement> b : o.getAsJsonObject("bones").entrySet()) {
				JsonObject bo = b.getValue().getAsJsonObject();
				Channels ch = new Channels();
				ch.rot = track(bo.get("rotation"));
				ch.pos = track(bo.get("position"));
				a.bones.put(b.getKey(), ch);
				if (length <= 0.0) {
					for (Track t : new Track[] {ch.rot, ch.pos}) {
						if (t != null && !t.keys.isEmpty()) {
							double last = t.keys.get(t.keys.size() - 1).time;
							if (last > a.maxSeen) {
								a.maxSeen = last;
							}
						}
					}
				}
			}
		}
		return a;
	}

	private double maxSeen;

	public double duration() {
		return length > 0.0 ? length : maxSeen;
	}

	private static Track track(JsonElement e) {
		if (e == null || e.isJsonNull()) {
			return null;
		}
		Track t = new Track();
		if (e.isJsonArray() || e.isJsonPrimitive()) {
			Key k = new Key();
			k.time = 0.0;
			k.pre = k.post = vec(e);
			t.keys.add(k);
			return t;
		}
		for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) {
			Key k = new Key();
			try {
				k.time = Double.parseDouble(en.getKey());
			} catch (NumberFormatException ex) {
				continue;
			}
			JsonElement v = en.getValue();
			if (v.isJsonObject()) {
				JsonObject vo = v.getAsJsonObject();
				k.smooth = vo.has("lerp_mode") && "catmullrom".equals(vo.get("lerp_mode").getAsString());
				Molang.Expr[] post = vo.has("post") ? vec(vo.get("post")) : (vo.has("pre") ? vec(vo.get("pre")) : null);
				Molang.Expr[] pre = vo.has("pre") ? vec(vo.get("pre")) : post;
				if (post == null) {
					continue;
				}
				k.pre = pre;
				k.post = post;
			} else {
				k.pre = k.post = vec(v);
			}
			t.keys.add(k);
		}
		t.keys.sort(Comparator.comparingDouble(k -> k.time));
		return t.keys.isEmpty() ? null : t;
	}

	private static Molang.Expr[] vec(JsonElement e) {
		Molang.Expr[] v = new Molang.Expr[3];
		if (e.isJsonArray()) {
			JsonArray arr = e.getAsJsonArray();
			for (int i = 0; i < 3; i++) {
				v[i] = i < arr.size() ? Molang.compile(arr.get(i).getAsString()) : Molang.compile("0");
			}
		} else {
			Molang.Expr one = Molang.compile(e.getAsString());
			v[0] = v[1] = v[2] = one;
		}
		return v;
	}

	public float[] sample(String bone, double seconds, Molang.Ctx ctx) {
		Channels ch = bones.get(bone);
		if (ch == null) {
			return null;
		}
		double len = duration();
		double t = seconds;
		if (len > 0.0) {
			t = loop ? seconds % len : Math.min(seconds, len);
		}
		ctx.animTime = t;
		float[] out = new float[6];
		eval(ch.rot, t, ctx, out, 0);
		eval(ch.pos, t, ctx, out, 3);
		return out;
	}

	private static void eval(Track tr, double t, Molang.Ctx ctx, float[] out, int off) {
		if (tr == null) {
			return;
		}
		List<Key> ks = tr.keys;
		int n = ks.size();
		if (n == 1 || t <= ks.get(0).time) {
			fill(ks.get(0).post, ctx, out, off);
			return;
		}
		if (t >= ks.get(n - 1).time) {
			fill(ks.get(n - 1).post, ctx, out, off);
			return;
		}
		int i = 0;
		while (i < n - 2 && t >= ks.get(i + 1).time) {
			i++;
		}
		Key a = ks.get(i);
		Key b = ks.get(i + 1);
		double span = b.time - a.time;
		double f = span <= 0.0 ? 0.0 : (t - a.time) / span;
		boolean smooth = a.smooth || b.smooth;
		Key p0 = ks.get(Math.max(0, i - 1));
		Key p3 = ks.get(Math.min(n - 1, i + 2));
		for (int k = 0; k < 3; k++) {
			double y1 = a.post[k].eval(ctx);
			double y2 = b.pre[k].eval(ctx);
			double v;
			if (smooth) {
				double y0 = p0.post[k].eval(ctx);
				double y3 = p3.pre[k].eval(ctx);
				v = 0.5 * ((2 * y1) + (-y0 + y2) * f + (2 * y0 - 5 * y1 + 4 * y2 - y3) * f * f + (-y0 + 3 * y1 - 3 * y2 + y3) * f * f * f);
			} else {
				v = y1 + (y2 - y1) * f;
			}
			out[off + k] = (float) v;
		}
	}

	private static void fill(Molang.Expr[] v, Molang.Ctx ctx, float[] out, int off) {
		for (int k = 0; k < 3; k++) {
			out[off + k] = (float) v[k].eval(ctx);
		}
	}
}
