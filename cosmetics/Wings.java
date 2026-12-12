package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.client.cosmetics.geo.GeoAnim;
import com.fireclient.mod.client.cosmetics.geo.GeoModel;
import com.fireclient.mod.client.cosmetics.geo.Molang;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.net.FireNet;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Wings {
	private static final class Loaded {
		JsonObject geo;
		Map<String, GeoAnim> anims = new HashMap<>();
		Identifier tex;
		boolean ok;
	}

	private static final class Instance {
		String id;
		GeoModel model;
		long lastUse;
	}

	private static final Map<String, Loaded> LOADED = new HashMap<>();
	private static final Map<UUID, Instance> INSTANCES = new HashMap<>();
	private static final Molang.Ctx CTX = new Molang.Ctx();
	private static long lastPrune;

	private Wings() {
	}

	public static List<CosmeticAssets.Entry> list() {
		return CosmeticAssets.list("wings");
	}

	public static String wingFor(UUID uuid, boolean self) {
		if (!Modules.flag("wings", true)) {
			return null;
		}
		String id;
		if (self) {
			String w = FireNet.signedIn ? FireNet.myWings : null;
			id = w != null && w.startsWith("wing_") ? w.substring(5) : w;
		} else {
			FireNet.Fx fx = FireNet.fireFx.get(uuid.toString().replace("-", ""));
			id = fx == null ? null : fx.wing();
		}
		return id == null || id.isBlank() ? null : id;
	}

	private static Loaded load(String id) {
		Loaded l = LOADED.get(id);
		if (l != null) {
			return l;
		}
		l = new Loaded();
		LOADED.put(id, l);
		String base = "wings/" + id + "/";
		l.geo = CosmeticAssets.json(base + "model.geo.json");
		JsonObject anim = CosmeticAssets.json(base + "animation.json");
		if (anim != null) {
			l.anims = GeoAnim.parseAll(anim);
		}
		l.tex = CosmeticAssets.texture(base + "texture.png", "wing_" + id);
		l.ok = l.geo != null && l.tex != null;
		return l;
	}

	public static void reload() {
		LOADED.clear();
		INSTANCES.clear();
	}

	private static GeoAnim pick(Map<String, GeoAnim> anims, boolean moving) {
		if (anims.isEmpty()) {
			return null;
		}
		GeoAnim idle = null;
		GeoAnim move = null;
		for (GeoAnim a : anims.values()) {
			String n = a.name.toLowerCase(java.util.Locale.ROOT);
			if (n.contains("walk") || n.contains("move") || n.contains("run")) {
				move = a;
			} else if (n.contains("idle")) {
				idle = a;
			}
		}
		if (moving && move != null) {
			return move;
		}
		if (idle != null) {
			return idle;
		}
		return anims.values().iterator().next();
	}

	public static void render(FxData fx, float bodyYaw, int light, PoseStack ps, SubmitNodeCollector collector) {
		if (fx == null || fx.wing == null || fx.invisible || fx.fallFlying) {
			return;
		}
		Loaded l = load(fx.wing);
		if (!l.ok) {
			return;
		}
		long now = System.currentTimeMillis();
		Instance inst = INSTANCES.get(fx.uuid);
		if (inst == null || !inst.id.equals(fx.wing)) {
			GeoModel m = GeoModel.parse(l.geo);
			if (m == null) {
				l.ok = false;
				return;
			}
			inst = new Instance();
			inst.id = fx.wing;
			inst.model = m;
			INSTANCES.put(fx.uuid, inst);
		}
		inst.lastUse = now;
		if (now - lastPrune > 10_000L) {
			lastPrune = now;
			INSTANCES.values().removeIf(i -> now - i.lastUse > 15_000L);
		}

		double seconds = (now % 3_600_000L) / 1000.0 + (fx.uuid.hashCode() & 1023) / 1024.0;
		inst.model.reset();
		inst.model.apply(pick(l.anims, fx.moving), seconds, CTX);

		ps.pushPose();
		ps.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
		ps.scale(0.9375F, 0.9375F, 0.9375F);
		ps.scale(-1.0F, -1.0F, 1.0F);
		ps.translate(0.0F, -1.501F, 0.0F);
		if (fx.crouching) {
			ps.translate(0.0F, 3.2F / 16.0F, 0.0F);
			ps.mulPose(Axis.XP.rotation(0.5F));
			ps.translate(0.0F, 0.0F, 1.5F / 16.0F);
		}
		collector.submitModelPart(inst.model.root, ps, RenderTypes.entityCutout(l.tex), light, OverlayTexture.NO_OVERLAY,
				null, false, false, -1, null, 0);
		ps.popPose();
	}
}
