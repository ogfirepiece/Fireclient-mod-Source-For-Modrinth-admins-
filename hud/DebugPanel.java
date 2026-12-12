package com.fireclient.mod.client.hud;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DebugPanel {
	private static final long ANIM_MS = 260L;
	private static float progress;
	private static long last = System.nanoTime();

	private record Row(String label, String value, int color, boolean glow, float bar) {
	}

	private record Section(String title, int color, List<Row> rows) {
	}

	private DebugPanel() {
	}

	public static boolean active() {
		return ModConfig.get().el(HudElementType.DEBUG).enabled;
	}

	public static boolean hidingHud() {
		return progress > 0.0F && active();
	}

	private static int alpha(int argb, float a) {
		int na = Mth.clamp(Math.round(((argb >>> 24) & 0xFF) * a), 0, 255);
		return (na << 24) | (argb & 0xFFFFFF);
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		long now = System.nanoTime();
		float dt = (now - last) / 1_000_000.0F;
		last = now;
		boolean want = active() && mc.player != null && mc.level != null && mc.debugEntries.isOverlayVisible();
		float step = Math.min(dt, 100.0F) / ANIM_MS;
		progress = Mth.clamp(progress + (want ? step : -step), 0.0F, 1.0F);
		if (progress <= 0.0F || mc.player == null || mc.level == null) {
			return;
		}
		float t = progress * progress * (3.0F - 2.0F * progress);
		List<Section> sections = build(mc);
		Font font = mc.font;

		int lh = font.lineHeight + 3;
		int labelW = 0;
		int valueW = 0;
		for (Section s : sections) {
			for (Row r : s.rows) {
				labelW = Math.max(labelW, font.width(r.label));
				valueW = Math.max(valueW, font.width(r.value));
			}
		}
		int w = Math.max(150, 10 + labelW + 8 + valueW + 8);
		int h = 6;
		for (Section s : sections) {
			h += lh + 4 + s.rows.size() * lh + 4;
		}
		int margin = 6;
		int x = Math.round(Mth.lerp(t, -w - 8, margin));
		int y = margin;
		float fade = t;

		g.fill(x, y, x + w, y + h, alpha(0xE0101218, fade));
		g.fill(x, y, x + w, y + 1, alpha(FireUi.ACCENT, fade));
		g.outline(x, y, w, h, alpha(0xFF2A2F3A, fade));

		float pulse = 0.55F + 0.45F * (float) Math.sin(System.currentTimeMillis() / 380.0);
		int cy = y + 6;
		int index = 0;
		for (Section s : sections) {
			float sf = Mth.clamp(t * (sections.size() + 1.0F) - index * 0.8F, 0.0F, 1.0F);
			index++;
			int col = alpha(s.color, fade * sf);
			g.fill(x + 4, cy + 1, x + 6, cy + lh - 2, col);
			g.text(font, s.title.toUpperCase(Locale.ROOT), x + 10, cy, col, false);
			g.fill(x + 10 + font.width(s.title) + 6, cy + lh / 2 - 1, x + w - 6, cy + lh / 2, alpha((s.color & 0xFFFFFF) | 0x50000000, fade * sf));
			cy += lh + 4;
			for (Row r : s.rows) {
				int lx = x + 10;
				int vx = x + 10 + labelW + 8;
				g.text(font, r.label, lx, cy, alpha(0xFF8A8F99, fade * sf), false);
				int vc = alpha(r.color, fade * sf);
				if (r.glow) {
					int gc = alpha((r.color & 0xFFFFFF) | 0xFF000000, fade * sf * 0.28F * pulse);
					g.text(font, r.value, vx - 1, cy, gc, false);
					g.text(font, r.value, vx + 1, cy, gc, false);
					g.text(font, r.value, vx, cy - 1, gc, false);
					g.text(font, r.value, vx, cy + 1, gc, false);
				}
				g.text(font, r.value, vx, cy, vc, false);
				if (r.bar >= 0.0F) {
					int bx = x + w - 6 - 34;
					g.fill(bx, cy + 3, bx + 34, cy + 7, alpha(0xFF262B35, fade * sf));
					g.fill(bx, cy + 3, bx + Math.round(34 * Mth.clamp(r.bar, 0.0F, 1.0F)), cy + 7, vc);
				}
				cy += lh;
			}
			cy += 4;
		}
	}

	private static int fpsColor(int fps) {
		return fps >= 100 ? 0xFF6BE675 : fps >= 50 ? 0xFFFFD84A : 0xFFFF5555;
	}

	private static String facing(float yaw) {
		String[] d = {"South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"};
		return d[Math.floorMod(Mth.floor(Mth.wrapDegrees(yaw) / 45.0F + 0.5F), 8)];
	}

	private static List<Section> build(Minecraft mc) {
		List<Section> out = new ArrayList<>();
		int fps = mc.getFps();
		int ping = -1;
		if (mc.getConnection() != null) {
			PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info != null) {
				ping = info.getLatency();
			}
		}
		int green = 0xFF6BE675;
		List<Row> perf = new ArrayList<>();
		perf.add(new Row("FPS", String.valueOf(fps), fpsColor(fps), false, -1.0F));
		perf.add(new Row("TPS", String.format(Locale.ROOT, "%.1f", Stats.tps()), green, false, -1.0F));
		perf.add(new Row("Ping", ping < 0 ? "--" : ping + " ms", ping < 0 ? 0xFFB8BEC9 : ping < 80 ? green : ping < 160 ? 0xFFFFD84A : 0xFFFF5555, false, -1.0F));
		out.add(new Section("Performance", green, perf));

		var p = mc.player;
		var bp = p.blockPosition();
		List<Row> pos = new ArrayList<>();
		pos.add(new Row("XYZ", String.format(Locale.ROOT, "%.2f / %.2f / %.2f", p.getX(), p.getY(), p.getZ()), 0xFFFFA14A, true, -1.0F));
		pos.add(new Row("Block", bp.getX() + " " + bp.getY() + " " + bp.getZ(), 0xFFFFD2A8, false, -1.0F));
		pos.add(new Row("Chunk", (bp.getX() >> 4) + " " + (bp.getZ() >> 4), 0xFFFFD2A8, false, -1.0F));
		pos.add(new Row("Facing", facing(p.getYRot()) + " " + String.format(Locale.ROOT, "(%.1f / %.1f)", Mth.wrapDegrees(p.getYRot()), p.getXRot()), 0xFFFFD2A8, false, -1.0F));
		out.add(new Section("Position", FireUi.ACCENT, pos));

		int cyan = 0xFF4FC3F7;
		List<Row> world = new ArrayList<>();
		String biome = mc.level.getBiome(bp).getRegisteredName();
		int colon = biome.indexOf(':');
		if (colon >= 0) {
			biome = biome.substring(colon + 1);
		}
		world.add(new Row("Biome", biome, cyan, false, -1.0F));
		int block = mc.level.getBrightness(LightLayer.BLOCK, bp);
		int sky = mc.level.getBrightness(LightLayer.SKY, bp);
		world.add(new Row("Light", block + " block / " + sky + " sky", 0xFFFFE680, false, Math.max(block, sky) / 15.0F));
		out.add(new Section("World", cyan, world));

		int red = 0xFFFF7A7A;
		int total = 0;
		int players = 0;
		int mobs = 0;
		int items = 0;
		for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
			total++;
			if (e instanceof net.minecraft.world.entity.player.Player) {
				players++;
			} else if (e instanceof net.minecraft.world.entity.Mob) {
				mobs++;
			} else if (e instanceof net.minecraft.world.entity.item.ItemEntity) {
				items++;
			}
		}
		List<Row> ents = new ArrayList<>();
		ents.add(new Row("Total", String.valueOf(total), red, false, -1.0F));
		ents.add(new Row("Players", String.valueOf(players), 0xFFFFC2C2, false, -1.0F));
		ents.add(new Row("Mobs", String.valueOf(mobs), 0xFFFFC2C2, false, -1.0F));
		ents.add(new Row("Items", String.valueOf(items), 0xFFFFC2C2, false, -1.0F));
		ents.add(new Row("Other", String.valueOf(total - players - mobs - items), 0xFFFFC2C2, false, -1.0F));
		net.minecraft.world.entity.Entity target = mc.crosshairPickEntity;
		if (target != null) {
			ents.add(new Row("Looking at", target.getName().getString(), red, true, -1.0F));
		}
		out.add(new Section("Entities", red, ents));

		int purple = 0xFFC792EA;
		Runtime rt = Runtime.getRuntime();
		long used = (rt.totalMemory() - rt.freeMemory()) / 1_048_576L;
		long max = rt.maxMemory() / 1_048_576L;
		List<Row> sys = new ArrayList<>();
		sys.add(new Row("RAM", used + " / " + max + " MB", purple, false, used / (float) Math.max(1, max)));
		sys.add(new Row("Java", System.getProperty("java.version", "?"), 0xFFE0C8F5, false, -1.0F));
		out.add(new Section("System", purple, sys));
		return out;
	}
}
