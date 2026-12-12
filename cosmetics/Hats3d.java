package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.client.cosmetics.geo.GeoAnim;
import com.fireclient.mod.client.cosmetics.geo.GeoModel;
import com.fireclient.mod.client.cosmetics.geo.Molang;
import com.fireclient.mod.client.module.Modules;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Hats3d {
	public static final String PREFIX = "hat3d_";

	private static final class Loaded {
		JsonObject geo;
		GeoAnim anim;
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

	private Hats3d() {
	}

	public static List<CosmeticAssets.Entry> list() {
		return CosmeticAssets.list("hats3d");
	}

	public static String hatFor(UUID uuid, boolean self) {
		if (!Modules.flag("hats", true)) {
			return null;
		}
		String id = Cosmetics.hatId(uuid);
		return id != null && id.startsWith(PREFIX) ? id.substring(PREFIX.length()) : null;
	}

	private static Loaded load(String id) {
		Loaded l = LOADED.get(id);
		if (l != null) {
			return l;
		}
		l = new Loaded();
		LOADED.put(id, l);
		String base = "hats3d/" + id + "/";
		l.geo = CosmeticAssets.json(base + "model.geo.json");
		JsonObject anim = CosmeticAssets.json(base + "animation.json");
		if (anim != null) {
			Map<String, GeoAnim> all = GeoAnim.parseAll(anim);
			if (!all.isEmpty()) {
				l.anim = all.values().iterator().next();
			}
		}
		l.tex = CosmeticAssets.texture(base + "texture.png", "hat3d_" + id);
		l.ok = l.geo != null && l.tex != null;
		return l;
	}

	public static void reload() {
		LOADED.clear();
		INSTANCES.clear();
	}

	public static void render(FxData fx, float bodyYaw, float headYaw, float headPitch, int light, PoseStack ps, SubmitNodeCollector collector) {
		if (fx == null || fx.hat == null || fx.invisible) {
			return;
		}
		Loaded l = load(fx.hat);
		if (!l.ok) {
			return;
		}
		long now = System.currentTimeMillis();
		Instance inst = INSTANCES.get(fx.uuid);
		if (inst == null || !inst.id.equals(fx.hat)) {
			GeoModel m = GeoModel.parse(l.geo);
			if (m == null) {
				l.ok = false;
				return;
			}
			inst = new Instance();
			inst.id = fx.hat;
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
		if (l.anim != null) {
			inst.model.apply(l.anim, seconds, CTX);
		}
		ModelPart head = inst.model.bones.get("head");
		if (head != null) {
			float rad = (float) (Math.PI / 180.0);
			head.yRot += headYaw * rad;
			head.xRot += headPitch * rad;
		}

		ps.pushPose();
		ps.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
		ps.scale(0.9375F, 0.9375F, 0.9375F);
		ps.scale(-1.0F, -1.0F, 1.0F);
		ps.translate(0.0F, -1.501F + 0.5F / 16.0F, 0.0F);
		if (fx.crouching) {
			ps.translate(0.0F, 4.2F / 16.0F, 0.0F);
		}
		collector.submitModelPart(inst.model.root, ps, RenderTypes.entityCutout(l.tex), light, OverlayTexture.NO_OVERLAY,
				null, false, false, -1, null, 0);
		ps.popPose();
	}
}
