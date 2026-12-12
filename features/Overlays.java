package com.fireclient.mod.client.features;

import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Overlays {
	private record Popup(String text, long at, int dx) {
	}

	private static final List<Popup> POPUPS = new ArrayList<>();

	private static LivingEntity target;
	private static float targetHealth;
	private static long targetUntil;

	private static int tickCount;
	private static int lastHurt;
	private static int hitTick = -100;
	private static int jumpTick = -100;
	private static String jumpResult = "";
	private static long jumpResultAt;

	private static String notice = "";
	private static long noticeUntil;

	private Overlays() {
	}

	public static void notice(String text) {
		notice = text;
		noticeUntil = System.currentTimeMillis() + 1500L;
	}

	public static void onAttack(Entity entity) {
		if (entity instanceof LivingEntity le && Modules.flag("damageindicator", false)) {
			target = le;
			targetHealth = le.getHealth() + le.getAbsorptionAmount();
			targetUntil = System.currentTimeMillis() + 2500L;
		}
	}

	public static void tick(Minecraft mc) {
		tickCount++;
		if (mc.player == null) {
			return;
		}
		if (target != null) {
			if (System.currentTimeMillis() > targetUntil || target.isRemoved()) {
				target = null;
			} else {
				float now = target.getHealth() + target.getAbsorptionAmount();
				if (now < targetHealth - 0.01F) {
					POPUPS.add(new Popup(String.format(Locale.ROOT, "-%.1f", targetHealth - now), System.currentTimeMillis(),
							(POPUPS.size() % 3 - 1) * 14));
				}
				targetHealth = now;
			}
		}

		int hurt = mc.player.hurtTime;
		if (hurt > 0 && lastHurt == 0) {
			hitTick = tickCount;
			jumpTick = -100;
		}
		lastHurt = hurt;
		if (Modules.flag("jumpreset", false)) {
			int since = tickCount - hitTick;
			if (since >= 0 && since <= 10 && jumpTick < 0 && mc.options.keyJump.isDown()) {
				jumpTick = tickCount;
				int delay = jumpTick - hitTick;
				jumpResult = (delay <= 2 ? "Jump reset: GOOD (" : "Jump reset: LATE (") + delay + "t)";
				jumpResultAt = System.currentTimeMillis();
			} else if (since == 11 && jumpTick < 0) {
				jumpResult = "Jump reset: MISSED";
				jumpResultAt = System.currentTimeMillis();
			}
		}
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		Font font = mc.font;
		long now = System.currentTimeMillis();

		if (Modules.flag("hitindicator", false) && mc.player.hurtTime > 0) {
			float t = Math.min(1.0F, mc.player.hurtTime / 10.0F);
			int a = Math.round(0x70 * t);
			int color = (a << 24) | 0xFF2020;
			int edge = Math.max(8, h / 14);
			g.fill(0, 0, w, edge, color);
			g.fill(0, h - edge, w, h, color);
			g.fill(0, edge, edge, h - edge, color);
			g.fill(w - edge, edge, w, h - edge, color);
		}

		for (int i = POPUPS.size() - 1; i >= 0; i--) {
			Popup p = POPUPS.get(i);
			float age = (now - p.at()) / 900.0F;
			if (age >= 1.0F) {
				POPUPS.remove(i);
				continue;
			}
			int a = Math.max(8, Math.round(255 * (1.0F - age)));
			int x = w / 2 + 12 + p.dx();
			int y = h / 2 - 8 - Math.round(age * 22.0F);
			g.text(font, p.text(), x, y, (a << 24) | 0xFF5555, true);
		}

		if (Modules.flag("jumpreset", false) && now - jumpResultAt < 1500L && !jumpResult.isEmpty()) {
			int a = Math.max(8, Math.round(255 * (1.0F - (now - jumpResultAt) / 1500.0F)));
			int color = jumpResult.contains("GOOD") ? 0x55FF55 : 0xFF5555;
			g.text(font, jumpResult, (w - font.width(jumpResult)) / 2, h / 2 + 16, (a << 24) | color, true);
		}

		if (now < noticeUntil && !notice.isEmpty()) {
			g.text(font, notice, (w - font.width(notice)) / 2, h - 62, FireUi.ACCENT_SOFT | 0xFF000000, true);
		}
	}
}
