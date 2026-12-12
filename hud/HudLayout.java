package com.fireclient.mod.client.hud;

import com.fireclient.mod.client.config.HudElementType;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.ui.FireUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HudLayout {
	private static final CpsTracker CPS = new CpsTracker();
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final String[] DIRECTIONS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	private static final int COMPASS_W = 150;
	private static final int COMPASS_H = 18;
	private static final int PAD = 3;
	private static final int ARMOR_ROW = 18;
	private static final int KEY = 22;
	private static final int KEY_GAP = 2;
	private static final int MOUSE_H = 16;
	private static final int SPACE_H = 12;

	private static int frames;
	private static int fps;
	private static long lastFpsNanos = System.nanoTime();

	private HudLayout() {
	}

	public record Size(int w, int h) {
	}

	public record Rect(int x, int y, int w, int h) {
		public boolean contains(double px, double py) {
			return px >= x && px < x + w && py >= y && py < y + h;
		}
	}

	private record Line(String tag, String value) {
	}

	public static void update(Minecraft mc) {
		frames++;
		long now = System.nanoTime();
		if (now - lastFpsNanos >= 1_000_000_000L) {
			fps = frames;
			frames = 0;
			lastFpsNanos = now;
		}
		if (mc.player != null) {
			CPS.poll(mc);
		}
		Stats.frame(mc);
	}

	public static List<HudElementType> active(ModConfig cfg) {
		List<HudElementType> list = new ArrayList<>();
		boolean anyInfo = false;
		for (HudElementType type : HudElementType.values()) {
			if (type.infoLine && cfg.el(type).enabled) {
				anyInfo = true;
				if (!cfg.combineInfo) {
					list.add(type);
				}
			}
		}
		if (cfg.combineInfo && anyInfo) {
			list.add(HudElementType.INFO);
		}
		for (HudElementType type : HudElementType.values()) {
			if (!type.infoLine && type != HudElementType.INFO && cfg.el(type).enabled) {
				list.add(type);
			}
		}
		return list;
	}

	public static Size size(HudElementType type, Minecraft mc) {
		return switch (type) {
			case ARMOR -> armorSize(mc);
			case COMPASS -> new Size(COMPASS_W, COMPASS_H);
			case KEYSTROKES -> new Size(KEY * 3 + KEY_GAP * 2, KEY + KEY_GAP + KEY + KEY_GAP + MOUSE_H + KEY_GAP + SPACE_H);
			case MOUSE -> new Size(KEY * 3 + KEY_GAP * 2, MOUSE_H + 8);
			case POTIONS -> PotionIcons.size(mc);
			case INVENTORY -> InventoryHud.size();
			case SPOTIFY -> com.fireclient.mod.client.spotify.SpotifyHud.size();
			case LYRICS -> com.fireclient.mod.client.spotify.LyricsHud.size();
			default -> lineSize(mc.font, lines(type, mc));
		};
	}

	public static Rect bounds(HudElementType type, Minecraft mc, ModConfig cfg) {
		Size s = size(type, mc);
		ModConfig.ElementCfg e = cfg.el(type);
		int gw = mc.getWindow().getGuiScaledWidth();
		int gh = mc.getWindow().getGuiScaledHeight();
		int w = Math.round(s.w() * e.scale);
		int h = Math.round(s.h() * e.scale);
		int x = Mth.clamp(Math.round(e.x * gw), 0, Math.max(0, gw - w));
		int y = Mth.clamp(Math.round(e.y * gh), 0, Math.max(0, gh - h));
		return new Rect(x, y, w, h);
	}

	public static void draw(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg, HudElementType type, boolean editing) {
		if (type == HudElementType.ARMOR && !editing && armorStacks(mc).isEmpty()) {
			return;
		}
		if (type == HudElementType.SPOTIFY && !com.fireclient.mod.client.spotify.SpotifyHud.shows(editing)) {
			return;
		}
		if (type == HudElementType.LYRICS && !com.fireclient.mod.client.spotify.LyricsHud.shows(editing)) {
			return;
		}
		Rect r = bounds(type, mc, cfg);
		float scale = cfg.el(type).scale;

		g.pose().pushMatrix();
		g.pose().translate((float) r.x(), (float) r.y());
		g.pose().scale(scale, scale);
		switch (type) {
			case ARMOR -> drawArmor(g, mc, cfg);
			case COMPASS -> drawCompass(g, mc, cfg);
			case KEYSTROKES -> drawKeystrokes(g, mc);
			case MOUSE -> drawMouse(g, mc);
			case POTIONS -> PotionIcons.draw(g, mc, cfg);
			case INVENTORY -> InventoryHud.draw(g, mc, cfg);
			case SPOTIFY -> com.fireclient.mod.client.spotify.SpotifyHud.draw(g, mc, cfg, editing);
			case LYRICS -> com.fireclient.mod.client.spotify.LyricsHud.draw(g, mc, cfg, editing);
			default -> drawLines(g, mc, cfg, lines(type, mc));
		}
		g.pose().popMatrix();
	}

	private static List<Line> lines(HudElementType type, Minecraft mc) {
		ModConfig cfg = ModConfig.get();
		List<Line> list = new ArrayList<>();
		if (type == HudElementType.INFO) {
			for (HudElementType t : HudElementType.values()) {
				if (t.infoLine && cfg.el(t).enabled) {
					list.add(new Line(t.tag, value(t, mc)));
				}
			}
		} else if (type == HudElementType.DEBUG) {
			for (String[] row : Extras.debug(mc, fps)) {
				list.add(new Line(row[0], row[1]));
			}
		} else {
			list.add(new Line(type.tag, value(type, mc)));
		}
		return list;
	}

	private static String value(HudElementType type, Minecraft mc) {
		return switch (type) {
			case FPS -> String.valueOf(fps);
			case CPS -> CPS.left() + " | " + CPS.right();
			case PING -> pingText(mc);
			case COORDS -> mc.player == null ? "0, 0, 0" : String.format(Locale.ROOT, "%d, %d, %d",
					Mth.floor(mc.player.getX()), Mth.floor(mc.player.getY()), Mth.floor(mc.player.getZ()));
			case DIRECTION -> mc.player == null ? "N" : direction(mc.player.getYRot());
			case CLOCK -> LocalTime.now().format(CLOCK);
			case MEMORY -> {
				Runtime rt = Runtime.getRuntime();
				long usedMb = (rt.totalMemory() - rt.freeMemory()) / 1_048_576L;
				long maxMb = rt.maxMemory() / 1_048_576L;
				yield usedMb + " / " + maxMb + " MB";
			}
			case COMBO -> String.valueOf(Stats.combo());
			case SPEED -> String.format(Locale.ROOT, "%.1f m/s", Stats.speed());
			case PLAYTIME -> Stats.playtime();
			case SATURATION -> mc.player == null ? "0" : String.format(Locale.ROOT, "%.1f", mc.player.getFoodData().getSaturationLevel());
			case HEARTS -> mc.player == null ? "20" : String.format(Locale.ROOT, "%.1f", mc.player.getHealth());
			case REACH -> Stats.reach();
			case ITEMS -> Stats.heldCount(mc);
			case TPS -> String.format(Locale.ROOT, "%.1f", Stats.tps());
			case MOBS -> Extras.mobs(mc);
			case UHC -> Extras.uhc(mc);
			case ITEMINFO -> Extras.itemInfo(mc);
			case ELYTRA -> Extras.elytra(mc);
			case MOUNT -> Extras.mount(mc);
			case PACKS -> Extras.packs(mc);
			case STOPWATCH -> Stats.stopwatch();
			case SERVER -> mc.getCurrentServer() != null ? mc.getCurrentServer().ip : mc.level != null ? "Singleplayer" : "-";
			default -> "";
		};
	}

	private static Size lineSize(Font font, List<Line> lines) {
		if (lines.isEmpty()) {
			return new Size(24, 15);
		}
		int tagW = 0;
		int valW = 0;
		for (Line line : lines) {
			tagW = Math.max(tagW, font.width(line.tag()));
			valW = Math.max(valW, font.width(line.value()));
		}
		int lh = font.lineHeight + 2;
		return new Size(PAD * 2 + 2 + tagW + 4 + valW, lines.size() * lh - 2 + PAD * 2);
	}

	private static void drawLines(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg, List<Line> lines) {
		Font font = mc.font;
		Size s = lineSize(font, lines);
		if (cfg.hudBackground) {
			g.fill(0, 0, s.w(), s.h(), FireUi.PANEL);
			g.fill(0, 0, 2, s.h(), FireUi.ACCENT);
		}
		int tagW = 0;
		for (Line line : lines) {
			tagW = Math.max(tagW, font.width(line.tag()));
		}
		int lh = font.lineHeight + 2;
		int y = PAD;
		for (Line line : lines) {
			g.text(font, line.tag(), PAD + 2, y, FireUi.ACCENT_SOFT, cfg.hudShadow);
			g.text(font, line.value(), PAD + 2 + tagW + 4, y, FireUi.TEXT, cfg.hudShadow);
			y += lh;
		}
	}

	private static String pingText(Minecraft mc) {
		if (mc.getConnection() == null || mc.player == null) {
			return "--";
		}
		PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		if (info == null) {
			return "--";
		}
		return info.getLatency() + " ms";
	}

	private static String direction(float yaw) {
		int index = Mth.floor((Mth.wrapDegrees(yaw) + 180.0F) / 45.0F + 0.5F) & 7;
		return DIRECTIONS[index];
	}

	private static List<ItemStack> armorStacks(Minecraft mc) {
		List<ItemStack> stacks = new ArrayList<>();
		if (mc.player == null) {
			return stacks;
		}
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (EquipmentSlot slot : slots) {
			ItemStack stack = mc.player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				stacks.add(stack);
			}
		}
		ItemStack hand = mc.player.getMainHandItem();
		if (!hand.isEmpty() && hand.isDamageableItem()) {
			stacks.add(hand);
		}
		return stacks;
	}

	private static Size armorSize(Minecraft mc) {
		List<ItemStack> stacks = armorStacks(mc);
		if (stacks.isEmpty()) {
			return new Size(64, 22);
		}
		int textW = 0;
		for (ItemStack stack : stacks) {
			if (stack.isDamageableItem()) {
				textW = Math.max(textW, mc.font.width(String.valueOf(stack.getMaxDamage() - stack.getDamageValue())));
			}
		}
		return new Size(PAD + 2 + 20 + textW + 4, stacks.size() * ARMOR_ROW + 4);
	}

	private static void drawArmor(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg) {
		Font font = mc.font;
		List<ItemStack> stacks = armorStacks(mc);
		Size s = armorSize(mc);
		if (cfg.hudBackground) {
			g.fill(0, 0, s.w(), s.h(), FireUi.PANEL);
			g.fill(0, 0, 2, s.h(), FireUi.ACCENT);
		}
		if (stacks.isEmpty()) {
			g.text(font, "Armor", PAD + 4, (s.h() - font.lineHeight) / 2 + 1, FireUi.ACCENT_SOFT, cfg.hudShadow);
			return;
		}
		int x = PAD + 2;
		for (int i = 0; i < stacks.size(); i++) {
			ItemStack stack = stacks.get(i);
			int rowY = 2 + i * ARMOR_ROW;
			g.item(stack, x, rowY);
			g.itemDecorations(font, stack, x, rowY);
			if (stack.isDamageableItem()) {
				int max = stack.getMaxDamage();
				int left = max - stack.getDamageValue();
				float ratio = max <= 0 ? 1.0F : (float) left / (float) max;
				int color = ratio > 0.6F ? 0xFF55FF55 : ratio > 0.3F ? 0xFFFFFF55 : 0xFFFF5555;
				g.text(font, String.valueOf(left), x + 20, rowY + (16 - font.lineHeight) / 2 + 1, color, cfg.hudShadow);
			}
		}
	}

	private static void drawCompass(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg) {
		Font font = mc.font;
		if (cfg.hudBackground) {
			g.fill(0, 0, COMPASS_W, COMPASS_H, FireUi.PANEL);
			g.fill(0, COMPASS_H - 1, COMPASS_W, COMPASS_H, FireUi.ACCENT);
		}

		float heading = mc.player == null ? 0.0F : Mth.wrapDegrees(mc.player.getYRot() + 180.0F);
		float perDegree = COMPASS_W / 120.0F;
		int base = Math.round(heading / 5.0F) * 5;
		for (int k = -14; k <= 14; k++) {
			int d = base + k * 5;
			float px = COMPASS_W / 2.0F + (d - heading) * perDegree;
			if (px < 3 || px > COMPASS_W - 3) {
				continue;
			}
			int a = ((d % 360) + 360) % 360;
			if (a % 45 == 0) {
				String label = a % 90 == 0 ? new String[] {"N", "E", "S", "W"}[a / 90] : DIRECTIONS[a / 45];
				g.text(font, label, Math.round(px) - font.width(label) / 2, 3, a % 90 == 0 ? FireUi.ACCENT_SOFT : FireUi.TEXT, cfg.hudShadow);
			} else if (a % 15 == 0) {
				g.fill(Math.round(px), 10, Math.round(px) + 1, 14, 0xB0FFFFFF);
			} else {
				g.fill(Math.round(px), 12, Math.round(px) + 1, 14, 0x60FFFFFF);
			}
		}
		g.fill(COMPASS_W / 2, COMPASS_H - 5, COMPASS_W / 2 + 1, COMPASS_H - 1, FireUi.ACCENT);
	}

	private static void drawKeystrokes(GuiGraphicsExtractor g, Minecraft mc) {
		Font font = mc.font;
		int totalW = KEY * 3 + KEY_GAP * 2;
		var o = mc.options;

		drawKey(g, font, KEY + KEY_GAP, 0, KEY, KEY, "W", o.keyUp.isDown());

		int row2 = KEY + KEY_GAP;
		drawKey(g, font, 0, row2, KEY, KEY, "A", o.keyLeft.isDown());
		drawKey(g, font, KEY + KEY_GAP, row2, KEY, KEY, "S", o.keyDown.isDown());
		drawKey(g, font, (KEY + KEY_GAP) * 2, row2, KEY, KEY, "D", o.keyRight.isDown());

		int row3 = row2 + KEY + KEY_GAP;
		int mouseW = (totalW - KEY_GAP) / 2;
		drawKey(g, font, 0, row3, mouseW, MOUSE_H, "LMB", o.keyAttack.isDown());
		drawKey(g, font, mouseW + KEY_GAP, row3, totalW - mouseW - KEY_GAP, MOUSE_H, "RMB", o.keyUse.isDown());

		int row4 = row3 + MOUSE_H + KEY_GAP;
		drawKey(g, font, 0, row4, totalW, SPACE_H, "SPACE", o.keyJump.isDown());
	}

	private static void drawMouse(GuiGraphicsExtractor g, Minecraft mc) {
		Font font = mc.font;
		int totalW = KEY * 3 + KEY_GAP * 2;
		var o = mc.options;
		int w = (totalW - KEY_GAP) / 2;
		drawKey(g, font, 0, 0, w, MOUSE_H, "LMB", o.keyAttack.isDown());
		drawKey(g, font, w + KEY_GAP, 0, totalW - w - KEY_GAP, MOUSE_H, "RMB", o.keyUse.isDown());
		String cps = CPS.left() + " | " + CPS.right() + " CPS";
		g.text(font, cps, (totalW - font.width(cps)) / 2, MOUSE_H + 2, FireUi.TEXT, true);
	}

	private static void drawKey(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean down) {
		g.fill(x, y, x + w, y + h, down ? 0xD0FF6A1A : FireUi.PANEL);
		g.outline(x, y, w, h, down ? 0xFFFFC857 : 0x60FFFFFF);
		int tx = x + (w - font.width(label)) / 2;
		int ty = y + (h - font.lineHeight + 1) / 2;
		g.text(font, label, tx, ty, FireUi.TEXT, false);
	}
}
