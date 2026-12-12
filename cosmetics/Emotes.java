package com.fireclient.mod.client.cosmetics;

import com.fireclient.mod.client.cosmetics.geo.GeoAnim;
import com.fireclient.mod.client.cosmetics.geo.GeoModel;
import com.fireclient.mod.client.cosmetics.geo.Molang;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.net.FireNet;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Emotes {
	private record Play(String id, long at, long startMs) {
	}

	private static final Map<String, GeoAnim> ANIMS = new HashMap<>();
	private static final Map<UUID, Play> PLAYING = new ConcurrentHashMap<>();
	private static final Molang.Ctx CTX = new Molang.Ctx();

	private Emotes() {
	}

	public static List<CosmeticAssets.Entry> list() {
		return CosmeticAssets.list("emotes");
	}

	public static boolean owned(String id) {
		return FireNet.owned.contains("emote_" + id);
	}

	public static List<CosmeticAssets.Entry> ownedList() {
		List<CosmeticAssets.Entry> out = new java.util.ArrayList<>();
		for (CosmeticAssets.Entry e : list()) {
			if (owned(e.id())) {
				out.add(e);
			}
		}
		return out;
	}

	private static GeoAnim anim(String id) {
		if (ANIMS.containsKey(id)) {
			return ANIMS.get(id);
		}
		GeoAnim found = null;
		JsonObject file = CosmeticAssets.json("emotes/" + id + ".animation.json");
		if (file != null) {
			Map<String, GeoAnim> all = GeoAnim.parseAll(file);
			if (!all.isEmpty()) {
				found = all.values().iterator().next();
			}
		}
		ANIMS.put(id, found);
		return found;
	}

	public static void reload() {
		ANIMS.clear();
	}

	private static UUID self() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null ? null : mc.player.getUUID();
	}

	public static void play(String id) {
		UUID me = self();
		if (me == null || id == null || anim(id) == null) {
			return;
		}
		PLAYING.put(me, new Play(id, 0L, System.currentTimeMillis()));
		FireNet.pushEmote(id);
	}

	public static void stop() {
		UUID me = self();
		if (me != null && PLAYING.remove(me) != null) {
			FireNet.pushEmote(null);
		}
	}

	public static void observe(UUID uuid, String id, long at) {
		if (id == null || id.isBlank()) {
			PLAYING.remove(uuid);
			return;
		}
		Play cur = PLAYING.get(uuid);
		if (cur == null || !cur.id().equals(id) || cur.at() != at) {
			PLAYING.put(uuid, new Play(id, at, System.currentTimeMillis()));
		}
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		Play p = PLAYING.get(mc.player.getUUID());
		if (p == null) {
			return;
		}
		Vec3 v = mc.player.getDeltaMovement();
		boolean moved = v.x * v.x + v.z * v.z > 0.0036 || !mc.player.onGround() || mc.player.isShiftKeyDown();
		if (moved && System.currentTimeMillis() - p.startMs() > 300L) {
			stop();
		}
	}

	public static void fill(FxData fx) {
		if (!Modules.flag("emotes", true)) {
			return;
		}
		Play p = PLAYING.get(fx.uuid);
		if (p == null) {
			return;
		}
		GeoAnim a = anim(p.id());
		if (a == null) {
			PLAYING.remove(fx.uuid);
			return;
		}
		double seconds = (System.currentTimeMillis() - p.startMs()) / 1000.0;
		if (!a.loop && a.duration() > 0.0 && seconds > a.duration() + 0.25) {
			PLAYING.remove(fx.uuid);
			if (fx.self) {
				FireNet.pushEmote(null);
			}
			return;
		}
		fx.emote = a;
		fx.emoteSeconds = seconds;
	}

	public static String current(UUID uuid) {
		Play p = PLAYING.get(uuid);
		return p == null ? null : p.id();
	}

	public static float[] previewSample(String id, String bone) {
		GeoAnim a = anim(id);
		if (a == null) {
			return null;
		}
		double d = a.duration() > 0.05 ? a.duration() : 2.0;
		double t = (System.currentTimeMillis() % 1000000L) / 1000.0 % (d + 0.6);
		if (t > d) {
			t = d;
		}
		for (String b : a.boneNames()) {
			if (normalize(b).equals(normalize(bone))) {
				return a.sample(b, t, CTX);
			}
		}
		return null;
	}

	private static String normalize(String bone) {
		return bone.toLowerCase(java.util.Locale.ROOT).replace("_", "");
	}

	private static ModelPart part(PlayerModel m, String bone) {
		return switch (normalize(bone)) {
			case "head" -> m.head;
			case "body", "torso" -> m.body;
			case "rightarm" -> m.rightArm;
			case "leftarm" -> m.leftArm;
			case "rightleg" -> m.rightLeg;
			case "leftleg" -> m.leftLeg;
			default -> null;
		};
	}

	public static void apply(PlayerModel model, FxData fx) {
		if (fx == null || fx.emote == null) {
			return;
		}
		float rad = (float) (Math.PI / 180.0);
		for (String bone : fx.emote.boneNames()) {
			ModelPart p = part(model, bone);
			if (p == null) {
				continue;
			}
			float[] s = fx.emote.sample(bone, fx.emoteSeconds, CTX);
			if (s == null) {
				continue;
			}

			if (p != model.head) {
				p.resetPose();
			}
			p.xRot += s[0] * GeoModel.ROT_X * rad;
			p.yRot += s[1] * GeoModel.ROT_Y * rad;
			p.zRot += s[2] * GeoModel.ROT_Z * rad;
			p.x += s[3] * GeoModel.POS_X;
			p.y += s[4] * GeoModel.POS_Y;
			p.z += s[5] * GeoModel.POS_Z;
		}
	}
}
