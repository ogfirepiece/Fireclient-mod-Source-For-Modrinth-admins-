package com.fireclient.mod.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Optional;

public final class Stats {
	private static int combo;
	private static long lastHitMs;
	private static int lastHurtTime;
	private static double reach = -1;
	private static long reachAt;

	private static double speed;
	private static Vec3 lastPos;
	private static long lastPosNanos;

	private static long joinedAt = System.currentTimeMillis();
	private static long watchStart = System.currentTimeMillis();

	private static long lastGameTime = -1;
	private static long lastTimeNanos;
	private static double tps = 20.0;

	private Stats() {
	}

	public static void resetSession() {
		joinedAt = System.currentTimeMillis();
		lastGameTime = -1;
		combo = 0;
	}

	public static void restartStopwatch() {
		watchStart = System.currentTimeMillis();
	}

	public static void onAttack(Minecraft mc, Entity target) {
		long now = System.currentTimeMillis();
		if (now - lastHitMs > 3000L) {
			combo = 0;
		}
		combo++;
		lastHitMs = now;
		if (mc.player != null) {
			Vec3 eye = mc.player.getEyePosition();
			Vec3 end = eye.add(mc.player.getLookAngle().scale(8.0));
			Optional<Vec3> hit = target.getBoundingBox().clip(eye, end);
			reach = hit.map(eye::distanceTo).orElse(eye.distanceTo(target.position()));
			reachAt = now;
		}
	}

	public static void frame(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		long nowNanos = System.nanoTime();
		Vec3 pos = mc.player.position();
		if (lastPos == null) {
			lastPos = pos;
			lastPosNanos = nowNanos;
		} else if (nowNanos - lastPosNanos >= 250_000_000L) {
			double dt = (nowNanos - lastPosNanos) / 1.0e9;
			speed = Math.sqrt(Math.pow(pos.x - lastPos.x, 2) + Math.pow(pos.z - lastPos.z, 2)) / dt;
			lastPos = pos;
			lastPosNanos = nowNanos;
		}
		int hurt = mc.player.hurtTime;
		if (hurt > 0 && lastHurtTime == 0) {
			combo = 0;
		}
		lastHurtTime = hurt;

		if (mc.level != null) {
			long gt = mc.level.getGameTime();
			if (lastGameTime < 0) {
				lastGameTime = gt;
				lastTimeNanos = nowNanos;
			} else if (nowNanos - lastTimeNanos >= 2_000_000_000L) {
				double seconds = (nowNanos - lastTimeNanos) / 1.0e9;
				tps = Math.max(0.0, Math.min(20.0, (gt - lastGameTime) / seconds));
				lastGameTime = gt;
				lastTimeNanos = nowNanos;
			}
		}
	}

	public static int combo() {
		return System.currentTimeMillis() - lastHitMs > 3000L ? 0 : combo;
	}

	public static double speed() {
		return speed;
	}

	public static double tps() {
		return tps;
	}

	public static String reach() {
		if (reach < 0 || System.currentTimeMillis() - reachAt > 5000L) {
			return "-";
		}
		return String.format(Locale.ROOT, "%.2f", reach);
	}

	public static String playtime() {
		return clock((System.currentTimeMillis() - joinedAt) / 1000L);
	}

	public static String stopwatch() {
		return clock((System.currentTimeMillis() - watchStart) / 1000L);
	}

	private static String clock(long s) {
		return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
	}

	public static String heldCount(Minecraft mc) {
		if (mc.player == null) {
			return "0";
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held.isEmpty()) {
			return "0";
		}
		int total = 0;
		var inv = mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (ItemStack.isSameItem(s, held)) {
				total += s.getCount();
			}
		}
		return String.valueOf(total);
	}

	public static String potions(Minecraft mc) {
		if (mc.player == null || mc.player.getActiveEffects().isEmpty()) {
			return "none";
		}
		StringBuilder sb = new StringBuilder();
		int n = 0;
		for (MobEffectInstance e : mc.player.getActiveEffects()) {
			if (n++ == 3) {
				sb.append(" +");
				break;
			}
			if (sb.length() > 0) {
				sb.append(" | ");
			}
			int sec = e.getDuration() / 20;
			sb.append(e.getEffect().value().getDisplayName().getString()).append(' ').append(e.getAmplifier() + 1)
					.append(' ').append(sec / 60).append(':').append(String.format(Locale.ROOT, "%02d", sec % 60));
		}
		return sb.toString();
	}
}
