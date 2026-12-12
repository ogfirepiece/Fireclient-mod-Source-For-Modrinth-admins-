package com.fireclient.mod.client.features;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.spotify.SpotifyFx;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public final class GlowFx {
	private GlowFx() {
	}


	private static final Map<Integer, long[]> VISIBLE_CACHE = new HashMap<>();

	private static boolean outline(Entity e, Minecraft mc, ModConfig c) {
		if (!(e instanceof Player) || !Modules.flag("playeroutline", false)) {
			return false;
		}
		if (e == mc.player) {
			return c.outlineSelf == 1;
		}
		return c.outlineOthers == 1 && inRangeAndVisible(e, mc, c);
	}


	private static boolean inRangeAndVisible(Entity e, Minecraft mc, ModConfig c) {
		Entity cam = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
		if (cam == null) {
			return false;
		}
		double range = Math.max(20, Math.min(35, c.outlineRange));
		if (cam.distanceToSqr(e) > range * range) {
			return false;
		}
		long now = System.currentTimeMillis();
		long[] cached = VISIBLE_CACHE.get(e.getId());
		if (cached != null && now - cached[0] < 60L) {
			return cached[1] == 1L;
		}
		boolean vis = lineOfSight(mc, cam, e);
		if (VISIBLE_CACHE.size() > 256) {
			VISIBLE_CACHE.clear();
		}
		VISIBLE_CACHE.put(e.getId(), new long[]{now, vis ? 1L : 0L});
		return vis;
	}

	private static boolean lineOfSight(Minecraft mc, Entity cam, Entity target) {
		Vec3 eye = cam.getEyePosition();
		AABB box = target.getBoundingBox();
		Vec3 c = box.getCenter();
		double[][] pts = {
				{c.x, c.y, c.z},
				{c.x, box.maxY - 0.1, c.z},
				{c.x, box.minY + 0.1, c.z},
				{box.minX, c.y, box.minZ},
				{box.maxX, c.y, box.maxZ},
				{box.minX, c.y, box.maxZ},
				{box.maxX, c.y, box.minZ}
		};
		for (double[] q : pts) {
			Vec3 to = new Vec3(q[0], q[1], q[2]);
			if (mc.level.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, cam)).getType() == HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}

	private static boolean glow(Entity e, Minecraft mc, ModConfig c) {
		if (!Modules.flag("glowtargets", false)) {
			return false;
		}
		if (e == mc.player) {
			return c.glowSelf == 1;
		}
		if (e instanceof Player && c.glowPlayers == 1) {
			return true;
		}
		HitResult hr = mc.hitResult;
		return c.glowTarget == 1 && hr instanceof EntityHitResult ehr && ehr.getEntity() == e;
	}

	public static boolean glows(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || e.level() != mc.level) {
			return false;
		}
		ModConfig c = ModConfig.get();
		return outline(e, mc, c) || glow(e, mc, c);
	}

	public static int color(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		ModConfig c = ModConfig.get();
		if (outline(e, mc, c)) {
			return SpotifyFx.color(c.outlineColor, 0F) & 0xFFFFFF;
		}
		if (glow(e, mc, c)) {
			return SpotifyFx.color(c.glowColor, 0F) & 0xFFFFFF;
		}
		return -1;
	}

	public static boolean hideParticle(Object options) {
		if (!Modules.flag("particlefilter", false)) {
			return false;
		}
		ModConfig c = ModConfig.get();
		net.minecraft.core.particles.ParticleOptions o = (net.minecraft.core.particles.ParticleOptions) options;
		Object t = o.getType();
		if (c.hideExplosions == 1 && (t == net.minecraft.core.particles.ParticleTypes.EXPLOSION || t == net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER)) {
			return true;
		}
		if (c.hideTotem == 1 && t == net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING) {
			return true;
		}
		if (c.hideSmoke == 1 && (t == net.minecraft.core.particles.ParticleTypes.SMOKE || t == net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE)) {
			return true;
		}
		return c.hideHits == 1 && (t == net.minecraft.core.particles.ParticleTypes.CRIT || t == net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT);
	}
}
