package com.fireclient.mod.client.spotify;

import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.hud.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class LyricsHud {
	public static final int W = 260;
	public static final int H = 36;
	private static final Lyrics DEMO = Lyrics.parse("[00:00.00] Lyrics appear here\n[00:03.00] Move me anywhere on the screen\n", 6000L, "demo");

	private static int lastIdx = -2;
	private static Lyrics.Line prev;
	private static Lyrics.Line cur;
	private static long changedAt;
	private static String lastTrack = "";

	private LyricsHud() {
	}

	public static HudLayout.Size size() {
		return new HudLayout.Size(W, H);
	}

	public static boolean shows(boolean editing) {
		return editing || Spotify.visible() && !Spotify.lyrics.isEmpty();
	}

	public static void draw(GuiGraphicsExtractor g, Minecraft mc, ModConfig cfg, boolean editing) {
		long now = System.currentTimeMillis();
		boolean demo = editing && Spotify.lyrics.isEmpty();
		Lyrics ly = demo ? DEMO : Spotify.lyrics;
		long pos = demo ? now % 6000L : Spotify.lyricsPos();
		if (!Spotify.trackId.equals(lastTrack) && !demo) {
			lastTrack = Spotify.trackId;
			lastIdx = -2;
			prev = null;
			cur = null;
		}
		int idx = ly.indexAt(pos);
		if (idx != lastIdx) {
			if (cur != null && !cur.blank()) {
				prev = cur;
			}
			cur = idx >= 0 ? ly.lines.get(idx) : null;
			lastIdx = idx;
			changedAt = now;
		}
		float t = SpotifyFx.ease((now - changedAt) / 320F);
		int base = SpotifyFx.color(cfg.lyricsHudColor, 0F);

		if (prev != null && t < 1F) {
			drawLine(g, mc, prev, pos, base, 1F - t, -8F * t, 1F, 8, cfg.lyricsKaraoke);
		}
		if (cur != null && !cur.blank()) {
			drawLine(g, mc, cur, pos, base, t, 8F * (1F - t), 1F, 6, cfg.lyricsKaraoke);
		}
		Lyrics.Line next = ly.nextText(idx);
		if (next != null && cur != null && !cur.blank()) {
			drawLine(g, mc, next, pos, 0xFFB8BEC9, 0.55F, 0F, 0.75F, H - 11, false);
		}
	}

	private static void drawLine(GuiGraphicsExtractor g, Minecraft mc, Lyrics.Line line, long pos, int base, float alpha, float dy,
								 float scale, int y, boolean karaoke) {
		Font font = mc.font;
		int space = font.width(" ");
		int total = 0;
		for (Lyrics.Word w : line.words()) {
			total += font.width(w.text()) + space;
		}
		total = Math.max(1, total - space);
		float sc = Math.max(0.55F, Math.min(scale, (W - 8) / (float) total));
		float x0 = (W - total * sc) / 2F;
		float[] kb = new float[1];
		g.pose().pushMatrix();
		g.pose().translate(x0, y + dy);
		g.pose().scale(sc, sc);
		int cursor = 0;
		for (Lyrics.Word w : line.words()) {
			int col = SpotifyFx.karaoke(base, w, pos, karaoke, kb);
			float f = w.fill(pos);
			int bounce = karaoke && f > 0F && f < 1F ? -Math.round((float) Math.sin(f * Math.PI) * 2F) : 0;
			g.text(font, w.text(), cursor, bounce, SpotifyFx.alpha(col, alpha * kb[0]), true);
			cursor += font.width(w.text()) + space;
		}
		g.pose().popMatrix();
	}
}
